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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the game's kill count chat messages, e.g.
 * "Your Zulrah kill count is: 152." or "Your Corrupted Gauntlet completion count is: 12."
 * The client does not otherwise expose boss KC, so this is how KC goals update.
 */
public final class KillCountParser
{
	private static final Pattern TAGS = Pattern.compile("<[^>]*>");
	private static final Pattern COUNT_FOR = Pattern.compile(
		"^Your completion count for (?<boss>.+?) is: ?(?<kc>[\\d,]+)");
	private static final Pattern COUNT = Pattern.compile(
		"^Your (?:subdued |completed )?(?<boss>.+?) (?:(?:kill|harvest|lap|completion|success|chest) )?count is: ?(?<kc>[\\d,]+)");

	private KillCountParser()
	{
	}

	public static final class Result
	{
		public final String boss;
		public final int kc;

		Result(String boss, int kc)
		{
			this.boss = boss;
			this.kc = kc;
		}
	}

	/**
	 * @return the boss and KC, or null if the message is not a kill count message
	 */
	public static Result parse(String rawMessage)
	{
		if (rawMessage == null)
		{
			return null;
		}
		String message = TAGS.matcher(rawMessage).replaceAll("").trim();
		Matcher m = COUNT_FOR.matcher(message);
		if (!m.find())
		{
			m = COUNT.matcher(message);
			if (!m.find())
			{
				return null;
			}
		}
		try
		{
			return new Result(m.group("boss").trim(), Integer.parseInt(m.group("kc").replace(",", "")));
		}
		catch (NumberFormatException e)
		{
			return null;
		}
	}

	/**
	 * Compare boss names loosely: case, apostrophes, colons, a leading "The" and a trailing "chest(s)" are ignored,
	 * so "The Leviathan", "Leviathan", "Barrows" and "Barrows Chests" match the names the game and RuneLite use.
	 */
	public static String normalise(String boss)
	{
		if (boss == null)
		{
			return "";
		}
		String n = boss.toLowerCase(Locale.ROOT).replaceAll("[':]", "").replaceAll("\\s+", " ").trim();
		if (n.startsWith("the "))
		{
			n = n.substring(4);
		}
		if (n.endsWith(" chests"))
		{
			n = n.substring(0, n.length() - 7);
		}
		else if (n.endsWith(" chest"))
		{
			n = n.substring(0, n.length() - 6);
		}
		return n;
	}

	/**
	 * Keys RuneLite's Chat Commands plugin may have stored this boss's KC under (it lower-cases its own
	 * boss names, e.g. "barrows chests", "leviathan").
	 */
	public static List<String> chatCommandsKeys(String boss)
	{
		Set<String> keys = new LinkedHashSet<>();
		String plain = boss.toLowerCase(Locale.ROOT).replace(":", "").trim();
		keys.add(plain);
		String n = normalise(boss);
		keys.add(n);
		keys.add("the " + n);
		keys.add(n + " chests");
		// Chat Commands stores Moons of Peril as "lunar chest" (S56).
		keys.add(n + " chest");
		return new ArrayList<>(keys);
	}
}
