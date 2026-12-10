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

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import java.util.ArrayList;
import java.util.Collections;
import org.junit.Test;

public class HomeFilterTest
{
	@Test
	public void filtersAndSearch()
	{
		Goal g = TaskOrderTest.deadline("Slayer grind", 1010, 0);
		g.source = SourceType.SKILL_XP;
		g.groups = new ArrayList<>(Collections.singletonList("grp"));
		assertTrue(HomeFilter.matches(g, HomeFilter.ALL, "slay", 1000, 3));
		g.sourceKey = "SLAYER";
		g.name = "Weekend grind";
		assertTrue(HomeFilter.matches(g, HomeFilter.ALL, "slayer xp", 1000, 3));
		Goal boss = TaskOrderTest.deadline("Weekly kills", 1010, 0);
		boss.source = SourceType.BOSS_KC;
		boss.sourceKey = "Zulrah";
		assertTrue(HomeFilter.matches(boss, HomeFilter.ALL, "zul", 1000, 3));
		assertFalse(HomeFilter.matches(g, HomeFilter.ALL, "zulrah", 1000, 3));
		assertTrue(HomeFilter.matches(g, HomeFilter.SKILLS, "", 1000, 3));
		assertFalse(HomeFilter.matches(g, HomeFilter.BOSSES, "", 1000, 3));
		assertTrue(HomeFilter.matches(g, HomeFilter.GROUP_PREFIX + "grp", "", 1000, 3));
		assertFalse(HomeFilter.matches(g, HomeFilter.FAVORITES, "", 1000, 3));
		assertTrue(HomeFilter.matches(g, HomeFilter.LONG_TERM, "", 1000, 3));
		g.endEpochDay = 1002;
		assertFalse(HomeFilter.matches(g, HomeFilter.LONG_TERM, "", 1000, 3));
		g.endEpochDay = 0;
		assertTrue(HomeFilter.matches(g, HomeFilter.LONG_TERM, "", 1000, 3));
	}
}
