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
package com.steadygoals.overlay;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import com.steadygoals.model.DailyPlan;
import com.steadygoals.model.Goal;
import com.steadygoals.model.GoalKind;
import com.steadygoals.model.SourceType;
import java.time.LocalDate;
import org.junit.Test;

public class GoalsOverlayTest
{
	private static final long TODAY = LocalDate.of(2026, 12, 17).toEpochDay();

	private static Goal goal(GoalKind kind, long start, long end)
	{
		Goal g = new Goal();
		g.id = "a";
		g.name = "a";
		g.kind = kind;
		g.source = SourceType.MANUAL;
		g.target = 100;
		g.startEpochDay = start;
		g.endEpochDay = end;
		g.dayEpochDay = TODAY;
		g.currentValue = 10;
		return g;
	}

	@Test
	public void dueDateInHover()
	{
		Goal due = goal(GoalKind.DEADLINE, TODAY, TODAY + 2);
		assertEquals("Due Sat Dec 19", GoalsOverlay.dueText(due, DailyPlan.of(due, TODAY)));
		Goal late = goal(GoalKind.DEADLINE, TODAY - 5, TODAY - 1);
		assertEquals("Overdue since Wed Dec 16", GoalsOverlay.dueText(late, DailyPlan.of(late, TODAY)));
		Goal daily = goal(GoalKind.DAILY, 0, 0);
		assertNull(GoalsOverlay.dueText(daily, DailyPlan.of(daily, TODAY)));
		Goal undated = goal(GoalKind.DEADLINE, TODAY, 0);
		assertNull(GoalsOverlay.dueText(undated, DailyPlan.of(undated, TODAY)));
	}
}
