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
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.Test;

public class TaskOrderTest
{
	private static final long TODAY = 1000;

	static Goal deadline(String id, long end, long progress)
	{
		Goal g = new Goal();
		g.id = id;
		g.name = id;
		g.kind = GoalKind.DEADLINE;
		g.source = SourceType.MANUAL;
		g.target = 100;
		g.startEpochDay = TODAY;
		g.endEpochDay = end;
		g.dayEpochDay = TODAY;
		g.dayStartValue = 0;
		g.currentValue = progress;
		return g;
	}

	private static List<TaskOrder.Entry> entries(List<Goal> goals, List<String> saved, Set<String> holdBack)
	{
		Links.update(goals);
		List<DailyPlan> plans = new ArrayList<>();
		for (Goal g : goals)
		{
			plans.add(DailyPlan.of(g, TODAY));
		}
		return TaskOrder.order(goals, plans, saved, holdBack);
	}

	private static List<String> ids(List<TaskOrder.Entry> entries)
	{
		List<String> ids = new ArrayList<>();
		for (TaskOrder.Entry e : entries)
		{
			ids.add(e.goal.id);
		}
		return ids;
	}

	@Test
	public void sectionsComeInOrderActiveFutureLockedDone()
	{
		Goal done = deadline("done", TODAY + 4, 100);
		Goal locked = deadline("locked", TODAY + 4, 0);
		locked.requires = new ArrayList<>(Collections.singletonList("active"));
		Goal future = deadline("future", 0, 0);
		Goal active = deadline("active", TODAY + 4, 0);
		List<TaskOrder.Entry> e = entries(Arrays.asList(done, locked, future, active), Collections.emptyList(), null);
		assertEquals(Arrays.asList("active", "future", "locked", "done"), ids(e));
		assertEquals(TaskOrder.Section.FUTURE, e.get(1).section);
		assertEquals(TaskOrder.Section.LOCKED, e.get(2).section);
	}

	@Test
	public void savedOrderWinsAndNewTasksGoToTheBottom()
	{
		List<Goal> goals = Arrays.asList(deadline("a", TODAY + 4, 0), deadline("b", TODAY + 4, 0), deadline("c", TODAY + 4, 0));
		assertEquals(Arrays.asList("b", "a", "c"), ids(entries(goals, Arrays.asList("b", "a"), null)));
	}

	@Test
	public void lockedOverridesFuture()
	{
		Goal a = deadline("a", TODAY + 4, 0);
		Goal b = deadline("b", 0, 0);
		b.requires = new ArrayList<>(Collections.singletonList("a"));
		List<TaskOrder.Entry> e = entries(Arrays.asList(a, b), Collections.emptyList(), null);
		assertEquals(TaskOrder.Section.LOCKED, e.get(1).section);
	}

	@Test
	public void heldBackDoneTaskStaysInPlace()
	{
		Goal a = deadline("a", TODAY + 4, 100);
		Goal b = deadline("b", TODAY + 4, 0);
		Set<String> hold = new HashSet<>(Collections.singletonList("a"));
		List<TaskOrder.Entry> e = entries(Arrays.asList(a, b), Arrays.asList("a", "b"), hold);
		assertEquals(Arrays.asList("a", "b"), ids(e));
		assertEquals(TaskOrder.Section.ACTIVE, e.get(0).section);
	}

	@Test
	public void moveBeforeAndToEdges()
	{
		List<Goal> goals = Arrays.asList(deadline("a", TODAY + 4, 0), deadline("b", TODAY + 4, 0),
			deadline("c", TODAY + 4, 0), deadline("f", 0, 0));
		List<TaskOrder.Entry> e = entries(goals, Collections.emptyList(), null);
		assertEquals(Arrays.asList("c", "a", "b", "f"), TaskOrder.moveBefore(e, "c", "a"));
		assertEquals(Arrays.asList("b", "c", "f", "a"), TaskOrder.moveBefore(e, "a", null));
		// Bottom of its section: before the first Future task.
		assertEquals(Arrays.asList("b", "c", "a", "f"), TaskOrder.moveToEdge(e, e, "a", false));
		assertEquals(Arrays.asList("c", "a", "b", "f"), TaskOrder.moveToEdge(e, e, "c", true));
		assertNull(TaskOrder.moveToEdge(e, e, "a", true));
		// With "c" hidden by a filter, the bottom is just after the last task on screen, so "c" keeps its place.
		List<TaskOrder.Entry> shown = Arrays.asList(e.get(0), e.get(1), e.get(3));
		assertEquals(Arrays.asList("b", "a", "c", "f"), TaskOrder.moveToEdge(e, shown, "a", false));
		assertEquals("c", TaskOrder.idAfter(e, "b"));
		assertNull(TaskOrder.idAfter(e, "f"));
	}
}
