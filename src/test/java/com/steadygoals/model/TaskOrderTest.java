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
		g.kind = GoalKind.DAILY;
		g.target = 1;
		g.dayEpochDay = TODAY;
		g.dayStartValue = 0;
		g.currentValue = progress;
		return g;
	}

	private static List<String> order(List<Goal> goals, List<String> manual)
	{
		List<DailyPlan> plans = new ArrayList<>();
		for (Goal g : goals)
		{
			plans.add(DailyPlan.of(g, TODAY));
		}
		List<String> ids = new ArrayList<>();
		for (TaskOrder.Entry e : TaskOrder.sort(goals, plans, manual))
		{
			ids.add(e.goal.id);
		}
		return ids;
	}

	@Test
	public void defaultGroupOrder()
	{
		Goal laterGoal = deadline("later", TODAY + 9, 0);
		Goal soonGoal = deadline("soon", TODAY + 2, 0);
		Goal behind = deadline("behind", TODAY + 4, 0);
		behind.startEpochDay = TODAY - 5; // should have 50 by now
		Goal fav = deadline("fav", TODAY + 20, 0);
		fav.favourite = true;
		Goal doneDaily = daily("doneDaily", 1);
		Goal openDaily = daily("openDaily", 0);

		List<Goal> goals = Arrays.asList(laterGoal, doneDaily, soonGoal, behind, fav, openDaily);
		assertEquals(Arrays.asList("fav", "openDaily", "behind", "soon", "later", "doneDaily"),
			order(goals, Collections.emptyList()));
	}

	@Test
	public void arrowsOnlyMoveWithinGroup()
	{
		Goal a = daily("a", 0);
		Goal b = daily("b", 0);
		Goal c = deadline("c", TODAY + 3, 0);
		List<Goal> goals = Arrays.asList(a, b, c);
		List<DailyPlan> plans = new ArrayList<>();
		for (Goal g : goals)
		{
			plans.add(DailyPlan.of(g, TODAY));
		}
		List<TaskOrder.Entry> sorted = TaskOrder.sort(goals, plans, Collections.emptyList());

		List<String> moved = TaskOrder.move(sorted, "b", -1);
		assertEquals(Arrays.asList("b", "a", "c"), moved);
		assertEquals(Arrays.asList("b", "a", "c"), order(goals, moved));

		// "b" is the last daily task, "c" is in another group.
		assertNull(TaskOrder.move(sorted, "b", 1));
	}

	@Test
	public void doneFavouriteDropsToBottom()
	{
		Goal fav = daily("fav", 1);
		fav.favourite = true;
		Goal open = daily("open", 0);
		assertEquals(Arrays.asList("open", "fav"), order(Arrays.asList(fav, open), Collections.emptyList()));
	}
}
