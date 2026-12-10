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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class LinksTest
{
	private static Goal goal(String id, long progress, String... requires)
	{
		Goal g = TaskOrderTest.deadline(id, 1004, progress);
		g.requires = new ArrayList<>(Arrays.asList(requires));
		return g;
	}

	@Test
	public void lockedUntilRequirementDone()
	{
		Goal a = goal("a", 50);
		Goal b = goal("b", 0, "a");
		List<Goal> goals = Arrays.asList(a, b);
		Links.update(goals);
		assertTrue(b.locked);
		assertEquals(0, b.requiresDoneCount);
		a.currentValue = 100;
		Links.update(goals);
		assertFalse(b.locked);
		assertEquals(1, b.requiresDoneCount);
	}

	@Test
	public void manualCompleteAndArchivedCountAsDone()
	{
		Goal a = goal("a", 0);
		Goal c = goal("c", 0);
		Goal b = goal("b", 0, "a", "c");
		a.manualComplete = true;
		c.archived = true;
		Links.update(Arrays.asList(a, b, c));
		assertFalse(b.locked);
	}

	@Test
	public void completionGoalCompletesWhenAllRequirementsDone()
	{
		Goal a = goal("a", 100);
		Goal b = goal("b", 0);
		Goal done = goal("done", 0, "a", "b");
		done.source = SourceType.COMPLETION;
		done.target = 1;
		List<Goal> goals = Arrays.asList(a, b, done);
		Links.update(goals);
		assertFalse(done.locked);
		assertFalse(done.isComplete());
		assertEquals(1, done.requiresDoneCount);
		b.manualComplete = true;
		Links.update(goals);
		assertTrue(done.isComplete());
	}

	@Test
	public void chainedCompletionGoalUnlocksNextGoal()
	{
		Goal a = goal("a", 100);
		Goal prep = goal("prep", 0, "a");
		prep.source = SourceType.COMPLETION;
		Goal next = goal("next", 0, "prep");
		Links.update(Arrays.asList(a, prep, next));
		assertFalse(next.locked);
	}

	@Test
	public void dailyGoalsAreNeverLocked()
	{
		Goal a = goal("a", 0);
		Goal d = goal("d", 0, "a");
		d.kind = GoalKind.DAILY;
		Links.update(Arrays.asList(a, d));
		assertFalse(d.locked);
	}

	@Test
	public void loopsAreFound()
	{
		Goal a = goal("a", 0, "b");
		Goal b = goal("b", 0, "c");
		Goal c = goal("c", 0);
		List<Goal> goals = Arrays.asList(a, b, c);
		assertTrue(Links.wouldLoop(goals, "c", Collections.singletonList("a")));
		assertTrue(Links.wouldLoop(goals, "a", Collections.singletonList("a")));
		assertFalse(Links.wouldLoop(goals, "a", Collections.singletonList("c")));
	}

	@Test
	public void loopFromImportDoesNotHang()
	{
		Goal a = goal("a", 0, "b");
		Goal b = goal("b", 0, "a");
		a.source = SourceType.COMPLETION;
		b.source = SourceType.COMPLETION;
		Links.update(Arrays.asList(a, b));
		assertFalse(a.isComplete());
	}
}
