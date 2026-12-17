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
import java.util.ArrayList;
import org.junit.Test;

public class OverdueTest
{
	@Test
	public void suggestedEndUsesSevenDayAverage()
	{
		// 200 left; 70 gained over the last 7 days = 10 a day, so 20 days: due today + 19.
		Goal g = TaskOrderTest.deadline("a", 990, 0);
		g.target = 300;
		g.currentValue = 100;
		g.history = new ArrayList<>();
		g.history.add(new DayRecord(995, 40, 0, false));
		g.history.add(new DayRecord(999, 30, 0, false));
		g.history.add(new DayRecord(980, 500, 0, false));
		assertEquals(10.0, Overdue.recentPace(g, 1000), 1e-9);
		assertEquals(1019, Overdue.suggestedEnd(g, 1000));
	}

	@Test
	public void unknownPaceGivesNoSuggestion()
	{
		Goal g = TaskOrderTest.deadline("a", 990, 0);
		g.history = new ArrayList<>();
		assertEquals(-1, Overdue.suggestedEnd(g, 1000));
	}

	@Test
	public void restartMissedKeepsLengthAndAmount()
	{
		// 5 KC in 1 day (day 100), missed; KC is now 13. Restarting on day 110: 5 more KC, due the same day.
		Goal g = TaskOrderTest.deadline("a", 100, 0);
		g.startEpochDay = 100;
		g.endEpochDay = 100;
		g.startValue = 10;
		g.target = 15;
		g.targetIsGain = true;
		g.currentValue = 13;
		Overdue.restartMissed(g, 110);
		assertEquals(110, g.startEpochDay);
		assertEquals(110, g.endEpochDay);
		assertEquals(13, g.startValue);
		assertEquals(18, g.target);

		// A fixed target over 3 days keeps its target and gets 3 days again.
		Goal h = TaskOrderTest.deadline("b", 102, 0);
		h.startEpochDay = 100;
		h.endEpochDay = 102;
		h.startValue = 0;
		h.target = 1000;
		h.currentValue = 400;
		Overdue.restartMissed(h, 110);
		assertEquals(112, h.endEpochDay);
		assertEquals(1000, h.target);
		assertEquals(400, h.startValue);
	}
}
