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

import java.util.ArrayList;
import java.util.List;

/**
 * Combat level maths (the game's formula, as RuneLite's Combat Level plugin uses), to show what it takes to reach
 * a combat level goal.
 */
public final class CombatLevels
{
	private static final int MAX = 99;

	private CombatLevels()
	{
	}

	/**
	 * Combat level (a whole number) from real skill levels.
	 */
	public static int level(int att, int str, int def, int hp, int pray, int range, int mage)
	{
		double base = 0.25 * (def + hp + Math.floor(pray / 2.0));
		double melee = 0.325 * (att + str);
		double ranged = 0.325 * Math.floor(range * 1.5);
		double magic = 0.325 * Math.floor(mage * 1.5);
		return (int) Math.floor(base + Math.max(melee, Math.max(ranged, magic)));
	}

	/**
	 * What it takes to reach {@code target}, e.g. "+3 Attack or Strength, or +5 Defence or Hitpoints, or +9 Prayer".
	 * Each option raises only that skill (up to 99). Empty if already there.
	 */
	public static String needed(int target, int att, int str, int def, int hp, int pray, int range, int mage)
	{
		if (level(att, str, def, hp, pray, range, mage) >= target)
		{
			return "";
		}
		List<String> options = new ArrayList<>();
		add(options, "Attack or Strength", att, n -> level(att + n, str, def, hp, pray, range, mage), target);
		add(options, "Defence or Hitpoints", def, n -> level(att, str, def + n, hp, pray, range, mage), target);
		add(options, "Prayer", pray, n -> level(att, str, def, hp, pray + n, range, mage), target);
		add(options, "Ranged", range, n -> level(att, str, def, hp, pray, range + n, mage), target);
		add(options, "Magic", mage, n -> level(att, str, def, hp, pray, range, mage + n), target);
		return options.isEmpty() ? "raise more than one combat skill (no single skill gets there)"
			: String.join(", or ", options);
	}

	private interface LevelWith
	{
		int level(int extra);
	}

	private static void add(List<String> options, String name, int current, LevelWith with, int target)
	{
		for (int n = 1; current + n <= MAX; n++)
		{
			if (with.level(n) >= target)
			{
				options.add("+" + n + " " + name);
				return;
			}
		}
	}
}
