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
import org.junit.Test;

public class OverlayContentTest
{
	private static final long TODAY = 1000;

	@Test
	public void settingAndCardChoice()
	{
		Goal deadline = TaskOrderTest.deadline("a", TODAY + 3, 0);
		Goal daily = TaskOrderTest.deadline("b", TODAY + 3, 0);
		daily.kind = GoalKind.DAILY;
		DailyPlan dp = DailyPlan.of(deadline, TODAY);
		DailyPlan pp = DailyPlan.of(daily, TODAY);

		assertTrue(OverlayContent.DAILIES.shows(daily, pp));
		assertFalse(OverlayContent.DAILIES.shows(deadline, dp));
		assertTrue(OverlayContent.DUE_DATES.shows(deadline, dp));
		assertFalse(OverlayContent.FAVORITES.shows(deadline, dp));
		deadline.favorite = true;
		assertTrue(OverlayContent.FAVORITES.shows(deadline, dp));
		assertTrue(OverlayContent.DAILIES_AND_FAVORITES.shows(deadline, dp));

		// The card's own choice wins over the setting.
		deadline.overlayShow = false;
		assertFalse(OverlayContent.FAVORITES.shows(deadline, dp));
		daily.overlayShow = true;
		assertTrue(OverlayContent.DUE_DATES.shows(daily, pp));
		daily.archived = true;
		assertFalse(OverlayContent.DUE_DATES.shows(daily, pp));
	}

	@Test
	public void hideOnceDone()
	{
		Goal g = TaskOrderTest.deadline("a", TODAY + 3, 100);
		g.kind = GoalKind.DAILY;
		g.target = 100;
		DailyPlan plan = DailyPlan.of(g, TODAY);
		assertTrue(plan.isDoneToday());
		// Done goals hide by default (1.4.2), even when the card says "Show on overlay".
		assertFalse(OverlayContent.DAILIES.shows(g, plan));
		g.overlayShow = true;
		assertFalse(OverlayContent.DAILIES.shows(g, plan));
		g.overlayKeepDone = true;
		assertTrue(OverlayContent.DAILIES.shows(g, plan));
		TodayStatus s = TodayStatus.of(g, plan, true);
		assertEquals(TodayStatus.Tone.DONE, s.tone);
		assertEquals(1.0, s.fraction, 0.0001);
	}
}
