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
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class KillCountParserTest
{
	@Test
	public void parsesKillCount()
	{
		KillCountParser.Result r = KillCountParser.parse("Your Zulrah kill count is: <col=ff0000>1,152</col>.");
		assertEquals("Zulrah", r.boss);
		assertEquals(1152, r.kc);
	}

	@Test
	public void parsesCompletionCount()
	{
		KillCountParser.Result r = KillCountParser.parse("Your Corrupted Gauntlet completion count is: <col=ff0000>12</col>.");
		assertEquals("Corrupted Gauntlet", r.boss);
		assertEquals(12, r.kc);
	}

	@Test
	public void parsesCompletedRaid()
	{
		KillCountParser.Result r = KillCountParser.parse("Your completed Theatre of Blood count is: <col=ff0000>30</col>.");
		assertEquals("Theatre of Blood", r.boss);
	}

	@Test
	public void parsesCountFor()
	{
		KillCountParser.Result r = KillCountParser.parse("Your completion count for Tombs of Amascut: Expert Mode is: <col=ff0000>7</col>.");
		assertEquals("Tombs of Amascut: Expert Mode", r.boss);
		assertEquals(7, r.kc);
	}

	@Test
	public void ignoresOtherMessages()
	{
		assertNull(KillCountParser.parse("You have a funny feeling like you're being followed."));
	}

	@Test
	public void normalisesNames()
	{
		assertEquals(KillCountParser.normalise("Kree'arra"), KillCountParser.normalise("kreearra"));
	}

	@Test
	public void matchesTheNamesRuneLiteAndTheGameUse()
	{
		// The goal list says "Barrows", the game says "Barrows chest count", Chat Commands stores "barrows chests".
		assertEquals(KillCountParser.normalise("Barrows"), KillCountParser.normalise("Barrows Chests"));
		assertEquals(KillCountParser.normalise("Barrows"),
			KillCountParser.normalise(KillCountParser.parse("Your Barrows chest count is: 52.").boss));
		assertEquals(KillCountParser.normalise("The Leviathan"), KillCountParser.normalise("leviathan"));
		assertEquals(KillCountParser.normalise("The Whisperer"), KillCountParser.normalise("Whisperer"));
	}

	@Test
	public void chatCommandsKeys()
	{
		assertTrue(KillCountParser.chatCommandsKeys("Barrows").contains("barrows chests"));
		assertTrue(KillCountParser.chatCommandsKeys("The Leviathan").contains("leviathan"));
		assertTrue(KillCountParser.chatCommandsKeys("Kree'Arra").contains("kree'arra"));
		assertEquals("zulrah", KillCountParser.chatCommandsKeys("Zulrah").get(0));
	}

	@Test
	public void s56NewBossMessagesMatchTheList()
	{
		// Moons of Peril: "Your Lunar Chest count is: 14." must update a "Lunar Chests" goal.
		KillCountParser.Result lunar = KillCountParser.parse("Your Lunar Chest count is: <col=ff0000>14</col>.");
		assertEquals(14, lunar.kc);
		assertEquals(KillCountParser.normalise("Lunar Chests"), KillCountParser.normalise(lunar.boss));
		assertTrue(KillCountParser.chatCommandsKeys("Lunar Chests").contains("lunar chest"));

		KillCountParser.Result hmt = KillCountParser.parse("Your completed Theatre of Blood: Hard Mode count is: 3.");
		assertEquals(KillCountParser.normalise("Theatre of Blood: Hard Mode"), KillCountParser.normalise(hmt.boss));
		assertTrue(!KillCountParser.normalise("Theatre of Blood").equals(KillCountParser.normalise(hmt.boss)));

		KillCountParser.Result cm = KillCountParser.parse("Your completed Chambers of Xeric Challenge Mode count is: 7.");
		assertEquals(KillCountParser.normalise("Chambers of Xeric: Challenge Mode"), KillCountParser.normalise(cm.boss));

		KillCountParser.Result huey = KillCountParser.parse("Your Hueycoatl kill count is: 21.");
		assertEquals(KillCountParser.normalise("The Hueycoatl"), KillCountParser.normalise(huey.boss));

		KillCountParser.Result pnm = KillCountParser.parse("Your Phosani's Nightmare kill count is: 5.");
		assertEquals(KillCountParser.normalise("Phosani's Nightmare"), KillCountParser.normalise(pnm.boss));
	}
}
