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
package com.steadygoals.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import com.steadygoals.GameDaily;
import com.steadygoals.PointSystem;
import net.runelite.client.hiscore.HiscoreSkill;
import org.junit.Test;

public class GoalIconsTest
{
	@Test
	public void everyBossInTheListHasAnIcon()
	{
		for (String boss : GoalEditor.BOSSES)
		{
			assertNotNull("No hiscore icon for " + boss, GoalIcons.findBoss(boss));
		}
	}

	@Test
	public void killMessageNamesMatchHiscoreNames()
	{
		assertEquals(HiscoreSkill.BARROWS_CHESTS, GoalIcons.findBoss("Barrows"));
		assertEquals(HiscoreSkill.THE_CORRUPTED_GAUNTLET, GoalIcons.findBoss("Corrupted Gauntlet"));
		assertEquals(HiscoreSkill.THE_GAUNTLET, GoalIcons.findBoss("Gauntlet"));
		assertEquals(HiscoreSkill.KREEARRA, GoalIcons.findBoss("Kree'Arra"));
		assertEquals(HiscoreSkill.VETION, GoalIcons.findBoss("Vet'ion"));
		// S56d: bosses with no icon of their own borrow the closest one.
		assertEquals(HiscoreSkill.MIMIC, GoalIcons.findBoss("The Mimic"));
		assertEquals(HiscoreSkill.THEATRE_OF_BLOOD, GoalIcons.findBoss("Theatre of Blood: Entry Mode"));
		assertEquals(HiscoreSkill.THEATRE_OF_BLOOD_HARD_MODE, GoalIcons.findBoss("Theatre of Blood: Hard Mode"));
		assertEquals(HiscoreSkill.TOMBS_OF_AMASCUT, GoalIcons.findBoss("Tombs of Amascut: Entry Mode"));
		assertEquals(HiscoreSkill.LUNAR_CHESTS, GoalIcons.findBoss("Lunar Chests"));
		assertEquals(HiscoreSkill.THERMONUCLEAR_SMOKE_DEVIL, GoalIcons.findBoss("Thermonuclear Smoke Devil"));
		assertNull(GoalIcons.findBoss("My made-up boss"));
		assertNull(GoalIcons.findBoss(""));
	}

	@Test
	public void defaults()
	{
		assertEquals("skill:MINING", GoalIcons.defaultFor("SKILL_XP", "MINING"));
		assertEquals("skill:SLAYER", GoalIcons.defaultFor("SKILL_LEVEL", "SLAYER"));
		assertEquals("boss:VORKATH", GoalIcons.defaultFor("BOSS_KC", "Vorkath"));
		assertEquals(PointSystem.TITHE_FARM.getIcon(), GoalIcons.defaultFor("POINTS", "TITHE_FARM"));
		assertEquals("item:" + GameDaily.ZAFF_BATTLESTAVES.getIconItemId(), GoalIcons.defaultFor("GAME_DAILY", "ZAFF_BATTLESTAVES"));
		assertNull(GoalIcons.defaultFor("MANUAL", ""));
		assertNull(GoalIcons.defaultFor(null, null));
	}
}
