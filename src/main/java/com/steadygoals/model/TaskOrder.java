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
import java.util.Map;

/**
 * Orders tasks in the side panel.
 * <p>
 * Groups, top to bottom: favourites, daily tasks, goals that are behind, other goals by soonest
 * due date, and finally everything done for today or completed. The up/down arrows only move a
 * task within its group; that manual order is kept for the current day only.
 */
public final class TaskOrder
{
	public enum Group
	{
		FAVOURITE,
		DAILY,
		BEHIND,
		UPCOMING,
		DONE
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
		if (goal.kind == GoalKind.DAILY)
		{
			return Group.DAILY;
		}
		if (plan.isOverdue() || plan.getSchedule() == DailyPlan.Schedule.BEHIND)
		{
			return Group.BEHIND;
		}
		return Group.UPCOMING;
	}

	/**
	 * @param goals    goals in their saved (creation) order
	 * @param plans    today's plan for each goal, same order
	 * @param dayOrder today's manual order (goal ids), possibly empty
	 */
	public static List<Entry> sort(List<Goal> goals, List<DailyPlan> plans, List<String> dayOrder)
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

		Comparator<Entry> byGroup = Comparator.comparing(e -> e.group);
		Comparator<Entry> byManual = (a, b) ->
		{
			Integer ma = manual.get(a.goal.id);
			Integer mb = manual.get(b.goal.id);
			if (ma != null && mb != null)
			{
				return Integer.compare(ma, mb);
			}
			if (ma != null)
			{
				return -1;
			}
			if (mb != null)
			{
				return 1;
			}
			return 0;
		};
		Comparator<Entry> byDefault = (a, b) ->
		{
			if (a.group == Group.BEHIND || a.group == Group.UPCOMING)
			{
				int due = Long.compare(a.goal.endEpochDay, b.goal.endEpochDay);
				if (due != 0)
				{
					return due;
				}
			}
			return Integer.compare(created.get(a.goal.id), created.get(b.goal.id));
		};
		entries.sort(byGroup.thenComparing(byManual).thenComparing(byDefault));
		return entries;
	}

	/**
	 * Move one task up (-1) or down (+1) within its group.
	 *
	 * @return the new order of all ids, or null if the task can't move that way
	 */
	public static List<String> move(List<Entry> ordered, String id, int delta)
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
		if (from < 0 || to < 0 || to >= ordered.size() || ordered.get(to).group != ordered.get(from).group)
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
