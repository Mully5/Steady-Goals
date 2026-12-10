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
package com.steadygoals.util;

import static org.junit.Assert.assertEquals;

import com.steadygoals.model.SourceType;
import org.junit.Test;

public class GoalTextTest
{
	@Test
	public void units()
	{
		assertEquals(" XP", GoalText.unit(SourceType.SKILL_XP));
		assertEquals(" KC", GoalText.unit(SourceType.BOSS_KC));
		assertEquals(" pts", GoalText.unit(SourceType.POINTS));
		assertEquals("", GoalText.unit(SourceType.MANUAL));
	}

	@Test
	public void killCountsStayWhole()
	{
		assertEquals("1250", GoalText.amount(SourceType.BOSS_KC, 1250, true));
		assertEquals("+3", GoalText.signed(SourceType.BOSS_KC, 3, true));
		assertEquals("-2", GoalText.signed(SourceType.BOSS_KC, -2, true));
	}

	@Test
	public void whatAGoalTracks()
	{
		assertEquals("Mining XP", GoalText.tracks(SourceType.SKILL_XP, "MINING"));
		assertEquals("Zulrah KC", GoalText.tracks(SourceType.BOSS_KC, "Zulrah"));
		assertEquals("Tithe Farm points", GoalText.tracks(SourceType.POINTS, "TITHE_FARM"));
		assertEquals("Your own count", GoalText.tracks(SourceType.MANUAL, ""));
		assertEquals("NOT_A_SKILL", GoalText.skillName("NOT_A_SKILL"));
	}
}
