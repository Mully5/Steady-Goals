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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class TaskOrderTest
{
	private static final long TODAY = 1000;

	private static Goal deadline(String id, long end, long dayStart)
	{
		Goal g = new Goal();
		g.id = id;
		g.name = id;
		g.kind = GoalKind.DEADLINE;
		g.target = 100;
		g.startEpochDay = TODAY;
		g.endEpochDay = end;
		g.dayEpochDay = TODAY;
		g.dayStartValue = dayStart;
		g.currentValue = dayStart;
		return g;
	}

	private static Goal daily(String id, long progress)
	{
		Goal g = new Goal();
		g.id = id;
		g.name = id;
		g.kind = GoalKind.DAILY;
		g.target = 1;
		g.dayEpochDay = TODAY;
		g.dayStartValue = 0;
		g.currentValue = progress;
		return g;
	}

	private static List<String> order(List<Goal> goals, List<String> manual, ViewMode view, SortMode mode)
	{
		List<String> ids = new ArrayList<>();
		for (TaskOrder.Entry e : entries(goals, manual, view, mode))
		{
			ids.add(e.goal.id);
		}
		return ids;
	}

	private static List<TaskOrder.Entry> entries(List<Goal> goals, List<String> manual, ViewMode view, SortMode mode)
	{
		List<DailyPlan> plans = new ArrayList<>();
		for (Goal g : goals)
		{
			plans.add(DailyPlan.of(g, TODAY));
		}
		return TaskOrder.sort(goals, plans, manual, view, mode, TODAY);
	}

	private static List<Goal> sample()
	{
		Goal laterGoal = deadline("later", TODAY + 9, 0);
		Goal soonGoal = deadline("soon", TODAY + 2, 0);
		Goal behind = deadline("behind", TODAY + 4, 0);
		behind.startEpochDay = TODAY - 5; // should have 50 by now
		Goal fav = deadline("fav", TODAY + 20, 0);
		fav.favourite = true;
		Goal doneDaily = daily("doneDaily", 1);
		Goal openDaily = daily("openDaily", 0);
		return Arrays.asList(laterGoal, doneDaily, soonGoal, behind, fav, openDaily);
	}

	@Test
	public void groupedRecommendedOrder()
	{
		assertEquals(Arrays.asList("fav", "openDaily", "behind", "soon", "later", "doneDaily"),
			order(sample(), Collections.emptyList(), ViewMode.BY_GROUP, SortMode.RECOMMENDED));
	}

	@Test
	public void unlockedRecommendedOrderMatchesRules()
	{
		assertEquals(Arrays.asList("fav", "openDaily", "behind", "soon", "later", "doneDaily"),
			order(sample(), Collections.emptyList(), ViewMode.UNLOCKED, SortMode.RECOMMENDED));
	}

	@Test
	public void sortByName()
	{
		assertEquals(Arrays.asList("fav", "openDaily", "behind", "later", "soon", "doneDaily"),
			order(sample(), Collections.emptyList(), ViewMode.BY_GROUP, SortMode.NAME));
		assertEquals(Arrays.asList("behind", "fav", "later", "openDaily", "soon", "doneDaily"),
			order(sample(), Collections.emptyList(), ViewMode.UNLOCKED, SortMode.NAME));
	}

	@Test
	public void groupedArrowsStayInGroup()
	{
		Goal a = daily("a", 0);
		Goal b = daily("b", 0);
		Goal c = deadline("c", TODAY + 3, 0);
		List<Goal> goals = Arrays.asList(a, b, c);
		List<TaskOrder.Entry> sorted = entries(goals, Collections.emptyList(), ViewMode.BY_GROUP, SortMode.OLDEST);

		List<String> moved = TaskOrder.move(sorted, "b", -1, ViewMode.BY_GROUP);
		assertEquals(Arrays.asList("b", "a", "c"), moved);
		assertEquals(Arrays.asList("b", "a", "c"), order(goals, moved, ViewMode.BY_GROUP, SortMode.OLDEST));
		assertNull(TaskOrder.move(sorted, "b", 1, ViewMode.BY_GROUP));
	}

	@Test
	public void unlockedArrowsMoveAcrossGroupsButNotIntoDone()
	{
		Goal a = daily("a", 0);
		Goal c = deadline("c", TODAY + 3, 0);
		Goal d = daily("d", 1);
		List<Goal> goals = Arrays.asList(a, c, d);
		List<TaskOrder.Entry> sorted = entries(goals, Collections.emptyList(), ViewMode.UNLOCKED, SortMode.OLDEST);

		List<String> moved = TaskOrder.move(sorted, "c", -1, ViewMode.UNLOCKED);
		assertEquals(Arrays.asList("c", "a", "d"), moved);
		assertEquals(Arrays.asList("c", "a", "d"), order(goals, moved, ViewMode.UNLOCKED, SortMode.OLDEST));
		// The done task stays at the bottom.
		assertNull(TaskOrder.move(entries(goals, moved, ViewMode.UNLOCKED, SortMode.OLDEST), "a", 1, ViewMode.UNLOCKED));
	}

	@Test
	public void doneFavouriteDropsToBottom()
	{
		Goal fav = daily("fav", 1);
		fav.favourite = true;
		Goal open = daily("open", 0);
		assertEquals(Arrays.asList("open", "fav"),
			order(Arrays.asList(fav, open), Collections.emptyList(), ViewMode.BY_GROUP, SortMode.RECOMMENDED));
	}
}
