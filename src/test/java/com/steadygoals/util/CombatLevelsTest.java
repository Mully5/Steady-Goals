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
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class CombatLevelsTest
{
	@Test
	public void levelMatchesTheGame()
	{
		assertEquals(3, CombatLevels.level(1, 1, 1, 10, 1, 1, 1));
		assertEquals(126, CombatLevels.level(99, 99, 99, 99, 99, 99, 99));
		assertEquals(85, CombatLevels.level(70, 70, 70, 70, 43, 70, 70));
	}

	@Test
	public void neededListsEachSingleSkillOption()
	{
		String hint = CombatLevels.needed(86, 70, 70, 70, 70, 43, 70, 70);
		assertTrue(hint, hint.startsWith("+"));
		assertTrue(hint, hint.contains("Attack or Strength"));
		assertTrue(hint, hint.contains("Prayer"));
		assertEquals("", CombatLevels.needed(85, 70, 70, 70, 70, 43, 70, 70));
		// From level 3 no single skill reaches 126.
		assertTrue(CombatLevels.needed(126, 1, 1, 1, 10, 1, 1, 1).startsWith("raise more than one"));
	}
}
