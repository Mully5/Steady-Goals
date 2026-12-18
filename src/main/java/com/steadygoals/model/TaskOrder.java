/*
 * Copyright (c) 2026, Mully
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.steadygoals.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Order of the tasks on Home: the player's own order (kept day over day), with collapsible Future, Locked and
 * Completed today sections at the bottom. Brand-new tasks go to the bottom.
 */
public final class TaskOrder
{
	/**
	 * Where a task sits on Home, top to bottom.
	 */
	public enum Section
	{
		ACTIVE(""),
		FUTURE("Future"),
		LOCKED("Locked"),
		DONE("Completed today");

		private final String label;

		Section(String label)
		{
			this.label = label;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	public static final class Entry
	{
		public final Goal goal;
		public final DailyPlan plan;
		public final Section section;

		Entry(Goal goal, DailyPlan plan, Section section)
		{
			this.goal = goal;
			this.plan = plan;
			this.section = section;
		}

		public boolean isDone()
		{
			return section == Section.DONE;
		}
	}

	private TaskOrder()
	{
	}

	/**
	 * Done for today or complete goes to Completed today, then Locked, then Future (no due date).
	 */
	public static Section sectionOf(Goal goal, DailyPlan plan)
	{
		if (plan.isDoneToday() || plan.isComplete())
		{
			return Section.DONE;
		}
		return sectionIgnoringDone(goal);
	}

	private static Section sectionIgnoringDone(Goal goal)
	{
		if (goal.locked)
		{
			return Section.LOCKED;
		}
		if (goal.isUndated())
		{
			return Section.FUTURE;
		}
		return Section.ACTIVE;
	}

	/**
	 * Sort into sections, each in the saved order; tasks not in the saved order follow in the order they were added.
	 * Farming runs that are ready to do come first in their section.
	 *
	 * @param holdBack ids of tasks that are done but haven't been shown moving to Completed today yet
	 *                 (they stay where they were until the side panel is open)
	 */
	public static List<Entry> order(List<Goal> goals, List<DailyPlan> plans, List<String> savedOrder, Set<String> holdBack)
	{
		Map<String, Integer> created = new HashMap<>();
		Map<String, Integer> saved = new HashMap<>();
		List<Entry> entries = new ArrayList<>();
		for (int i = 0; i < goals.size(); i++)
		{
			Goal g = goals.get(i);
			DailyPlan p = plans.get(i);
			created.put(g.id, i);
			Section section = holdBack != null && holdBack.contains(g.id) ? sectionIgnoringDone(g) : sectionOf(g, p);
			entries.add(new Entry(g, p, section));
		}
		for (int i = 0; i < savedOrder.size(); i++)
		{
			saved.putIfAbsent(savedOrder.get(i), i);
		}
		int last = savedOrder.size();
		long now = System.currentTimeMillis();
		// A farming run that's ready to do goes to the top (1.5.1), and back to its place once it's started.
		entries.sort(Comparator.<Entry, Section>comparing(e -> e.section)
			.thenComparing(e -> !(e.section == Section.ACTIVE && e.goal.runReady(now)))
			.thenComparingInt(e -> saved.getOrDefault(e.goal.id, last))
			.thenComparingInt(e -> created.get(e.goal.id)));
		return entries;
	}

	/**
	 * The new saved order after moving {@code id} just before {@code beforeId} (null = to the end).
	 */
	public static List<String> moveBefore(List<Entry> ordered, String id, String beforeId)
	{
		List<String> ids = new ArrayList<>();
		for (Entry e : ordered)
		{
			if (!e.goal.id.equals(id))
			{
				ids.add(e.goal.id);
			}
		}
		int at = beforeId == null ? -1 : ids.indexOf(beforeId);
		if (at < 0)
		{
			ids.add(id);
		}
		else
		{
			ids.add(at, id);
		}
		return ids;
	}

	/**
	 * The new saved order after moving {@code id} to the top or bottom of its section, counting only the tasks
	 * on screen ({@code shown}, e.g. after a filter) so hidden tasks keep their places. Null if nothing would change.
	 */
	public static List<String> moveToEdge(List<Entry> all, List<Entry> shown, String id, boolean top)
	{
		Section section = null;
		for (Entry e : all)
		{
			if (e.goal.id.equals(id))
			{
				section = e.section;
			}
		}
		List<String> others = new ArrayList<>();
		for (Entry e : shown)
		{
			if (e.section == section && !e.goal.id.equals(id))
			{
				others.add(e.goal.id);
			}
		}
		if (others.isEmpty())
		{
			return null;
		}
		String before = top ? others.get(0) : idAfter(all, others.get(others.size() - 1));
		return unlessUnchanged(all, moveBefore(all, id, before));
	}

	/**
	 * The id that follows {@code id} in the order, or null if it's last.
	 */
	public static String idAfter(List<Entry> ordered, String id)
	{
		for (int i = 0; i < ordered.size() - 1; i++)
		{
			if (ordered.get(i).goal.id.equals(id))
			{
				return ordered.get(i + 1).goal.id;
			}
		}
		return null;
	}

	private static List<String> unlessUnchanged(List<Entry> ordered, List<String> ids)
	{
		for (int i = 0; i < ordered.size(); i++)
		{
			if (!ordered.get(i).goal.id.equals(ids.get(i)))
			{
				return ids;
			}
		}
		return null;
	}
}
