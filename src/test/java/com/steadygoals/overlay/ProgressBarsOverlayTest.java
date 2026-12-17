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
import com.steadygoals.GoalTracker;
import com.steadygoals.model.Goal;
import com.steadygoals.model.GoalKind;
import com.steadygoals.model.ResetClock;
import com.steadygoals.model.SourceType;
import java.util.Arrays;
import org.junit.Test;

public class ProgressBarsOverlayTest
{
	private static Goal wc(String id, int days, long target, long current)
	{
		Goal g = new Goal();
		g.id = id;
		g.name = id;
		g.kind = GoalKind.DEADLINE;
		g.source = SourceType.SKILL_XP;
		g.sourceKey = "WOODCUTTING";
		g.targetIsGain = true;
		g.resetClock = ResetClock.LOCAL_MIDNIGHT;
		long today = GoalTracker.todayFor(g);
		g.startEpochDay = today;
		g.endEpochDay = today + days - 1;
		g.dayEpochDay = today;
		g.startValue = 0;
		g.dayStartValue = 0;
		g.target = target;
		g.currentValue = current;
		return g;
	}

	@Test
	public void closestToDoneForTodayThenDueDate()
	{
		Goal a = wc("a", 10, 100_000, 4_000);
		Goal b = wc("b", 10, 100_000, 7_000);
		Goal c = wc("c", 5, 50_000, 7_000);
		Goal done = wc("done", 10, 100_000, 20_000);
		Goal other = wc("other", 10, 100_000, 9_000);
		other.sourceKey = "MINING";
		// b is 70% of today's 10k, a only 40%; mining doesn't count for woodcutting.
		assertEquals("b", ProgressBarsOverlay.pick(a, Arrays.asList(a, b, done, other)).id);
		// c is also 70% but due sooner.
		assertEquals("c", ProgressBarsOverlay.pick(a, Arrays.asList(a, b, c, done)).id);
		// Goals already done for today come last.
		assertEquals("a", ProgressBarsOverlay.pick(done, Arrays.asList(done, a)).id);
	}
}
