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
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Orders tasks in the side panel.
 * <ul>
 *   <li>By group view: Favourites, Daily, Custom, Completed today. Arrows move a task within its group.</li>
 *   <li>Unlocked view: one list. Arrows move tasks anywhere, except done tasks, which stay at the bottom.</li>
 * </ul>
 * Each day starts from the chosen {@link SortMode}; arrow moves are kept for that day only.
 */
public final class TaskOrder
{
	public enum Group
	{
		FAVOURITE("Favourites"),
		DAILY("Daily"),
		CUSTOM("Custom"),
		DONE("Completed today");

		private final String label;

		Group(String label)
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
		public final Group group;

		Entry(Goal goal, DailyPlan plan)
		{
			this.goal = goal;
			this.plan = plan;
			this.group = groupOf(goal, plan);
		}

		public boolean isDone()
		{
			return group == Group.DONE;
		}
	}

	private TaskOrder()
	{
	}

	public static Group groupOf(Goal goal, DailyPlan plan)
	{
		if (plan.isDoneToday() || plan.isComplete())
		{
			return Group.DONE;
		}
		if (goal.favourite)
		{
			return Group.FAVOURITE;
		}
		return goal.kind == GoalKind.DAILY ? Group.DAILY : Group.CUSTOM;
	}

	/**
	 * @param goals    active goals in their saved (creation) order
	 * @param plans    today's plan for each goal, same order
	 * @param dayOrder today's manual order (goal ids), possibly empty
	 * @param today    today's epoch day, for "due soonest"
	 */
	public static List<Entry> sort(List<Goal> goals, List<DailyPlan> plans, List<String> dayOrder,
		ViewMode view, SortMode mode, long today)
	{
		Map<String, Integer> created = new HashMap<>();
		Map<String, Integer> manual = new HashMap<>();
		List<Entry> entries = new ArrayList<>();
		for (int i = 0; i < goals.size(); i++)
		{
			created.put(goals.get(i).id, i);
			entries.add(new Entry(goals.get(i), plans.get(i)));
		}
		for (int i = 0; i < dayOrder.size(); i++)
		{
			manual.putIfAbsent(dayOrder.get(i), i);
		}

		Comparator<Entry> first = view == ViewMode.BY_GROUP
			? Comparator.comparing(e -> e.group)
			: Comparator.comparing(Entry::isDone);

		Comparator<Entry> byManual = (a, b) ->
		{
			Integer ma = manual.get(a.goal.id);
			Integer mb = manual.get(b.goal.id);
			if (ma != null && mb != null)
			{
				return Integer.compare(ma, mb);
			}
			return ma != null ? -1 : mb != null ? 1 : 0;
		};

		Comparator<Entry> byCreated = Comparator.comparing(e -> created.get(e.goal.id));
		entries.sort(first.thenComparing(byManual).thenComparing(byMode(mode, today, byCreated)));
		return entries;
	}

	private static Comparator<Entry> byMode(SortMode mode, long today, Comparator<Entry> byCreated)
	{
		switch (mode)
		{
			case DUE_SOONEST:
				return Comparator.<Entry>comparingLong(e -> dueDay(e, today)).thenComparing(byCreated);
			case NAME:
				return Comparator.<Entry, String>comparing(e -> e.goal.name.toLowerCase(Locale.ROOT)).thenComparing(byCreated);
			case NEWEST:
				return byCreated.reversed();
			case OLDEST:
				return byCreated;
			case RECOMMENDED:
			default:
				return Comparator.<Entry>comparingInt(TaskOrder::recommendedRank)
					.thenComparingLong(e -> dueDay(e, today))
					.thenComparing(byCreated);
		}
	}

	/**
	 * Favourites, then dailies, then goals that are behind, then everything else.
	 */
	private static int recommendedRank(Entry e)
	{
		if (e.goal.favourite)
		{
			return 0;
		}
		if (e.goal.kind == GoalKind.DAILY)
		{
			return 1;
		}
		if (e.plan.isOverdue() || e.plan.getSchedule() == DailyPlan.Schedule.BEHIND)
		{
			return 2;
		}
		return 3;
	}

	private static long dueDay(Entry e, long today)
	{
		return e.goal.kind == GoalKind.DAILY ? today : e.goal.endEpochDay;
	}

	/**
	 * Move one task up (-1) or down (+1).
	 *
	 * @return the new order of all ids, or null if the task can't move that way
	 */
	public static List<String> move(List<Entry> ordered, String id, int delta, ViewMode view)
	{
		int from = -1;
		for (int i = 0; i < ordered.size(); i++)
		{
			if (ordered.get(i).goal.id.equals(id))
			{
				from = i;
				break;
			}
		}
		int to = from + delta;
		if (from < 0 || to < 0 || to >= ordered.size())
		{
			return null;
		}
		Entry a = ordered.get(from);
		Entry b = ordered.get(to);
		boolean allowed = view == ViewMode.BY_GROUP ? a.group == b.group : a.isDone() == b.isDone();
		if (!allowed)
		{
			return null;
		}
		List<String> ids = new ArrayList<>();
		for (Entry e : ordered)
		{
			ids.add(e.goal.id);
		}
		Collections.swap(ids, from, to);
		return ids;
	}
}
