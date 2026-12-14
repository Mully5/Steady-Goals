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

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Search that understands common OSRS short names: "rc" finds Runecraft, "cox" finds Chambers of Xeric,
 * "mm2" finds Monkey Madness II. Every word typed must match, either as typed or as its long name.
 */
public final class Search
{
	private static final Map<String, String[]> SHORT = new HashMap<>();

	static
	{
		add("att", "attack");
		add("str", "strength");
		add("def", "defence");
		add("range", "ranged");
		add("ranging", "ranged");
		add("pray", "prayer");
		add("mage", "magic");
		add("rc", "runecraft");
		add("rcing", "runecraft");
		add("con", "construction");
		add("hp", "hitpoints");
		add("agi", "agility");
		add("agil", "agility");
		add("herb", "herblore");
		add("thiev", "thieving");
		add("thieve", "thieving");
		add("craft", "crafting");
		add("fletch", "fletching");
		add("slay", "slayer");
		add("hunt", "hunter");
		add("mine", "mining");
		add("smith", "smithing");
		add("fish", "fishing");
		add("cook", "cooking");
		add("fm", "firemaking");
		add("wc", "woodcutting");
		add("farm", "farming");
		add("lvl", "level");
		add("qp", "quest points");
		add("cb", "combat");
		add("nmz", "nightmare zone");
		add("cg", "corrupted gauntlet");
		add("toa", "tombs of amascut");
		add("tob", "theatre of blood");
		add("cox", "chambers of xeric");
		add("corp", "corporeal beast");
		add("kq", "kalphite queen");
		add("kbd", "king black dragon");
		add("gg", "grotesque guardians");
		add("thermy", "thermonuclear smoke devil");
		add("sire", "abyssal sire");
		add("hydra", "alchemical hydra");
		add("jad", "tztok-jad");
		add("zuk", "tzkal-zuk");
		add("inferno", "tzkal-zuk");
		add("dks", "dagannoth");
		add("gwd", "general graardor", "commander zilyana", "kree'arra", "k'ril tsutsaroth", "nex");
		add("bandos", "general graardor");
		add("sara", "commander zilyana");
		add("arma", "kree'arra");
		add("zammy", "k'ril tsutsaroth");
		add("wt", "wintertodt");
		add("gotr", "guardians of the rift");
		add("mta", "mage training arena");
		add("pc", "pest control");
		add("lms", "last man standing");
		add("hs", "hallowed sepulchre");
		add("misc", "miscellania");
		add("tog", "tears of guthix");
		add("rfd", "recipe for disaster");
		add("sote", "song of the elves");
		add("mep1", "mourning's end part i");
		add("mep2", "mourning's end part ii");
		add("me1", "mourning's end part i");
		add("me2", "mourning's end part ii");
		add("mm1", "monkey madness i");
		add("mm2", "monkey madness ii");
		add("ds1", "dragon slayer i");
		add("ds2", "dragon slayer ii");
		add("dt1", "desert treasure i");
		add("dt2", "desert treasure ii");
		add("fremmy", "fremennik");
		add("lumby", "lumbridge");
		add("ardy", "ardougne");
		add("fally", "falador");
		add("wildy", "wilderness");
		add("wgs", "while guthix sleeps");
		add("hftd", "horror from the deep");
		add("bkf", "black knights' fortress");
		add("lq", "legends' quest");
	}

	/**
	 * Long names swapped for their usual OSRS short forms on one-line card text. Longest first, so
	 * "Monkey Madness II" becomes "MM2" before anything shorter matches.
	 */
	private static final String[][] SHORTEN = {
		{"Chambers of Xeric", "CoX"},
		{"Theatre of Blood", "ToB"},
		{"Tombs of Amascut", "ToA"},
		{"Corporeal Beast", "Corp"},
		{"Recipe for Disaster", "RFD"},
		{"Song of the Elves", "SotE"},
		{"Monkey Madness II", "MM2"},
		{"Monkey Madness I", "MM1"},
		{"Dragon Slayer II", "DS2"},
		{"Dragon Slayer I", "DS1"},
		{"Desert Treasure II", "DT2"},
		{"Desert Treasure I", "DT1"},
		{"Tears of Guthix", "ToG"},
		{"Guardians of the Rift", "GotR"},
		{"Achievement diary", "Diary"},
		{"requirements", "reqs"},
		{"quest points", "QP"},
		{"Construction", "Con"},
		{"Woodcutting", "WC"},
		{"Runecraft", "RC"},
		{"Firemaking", "FM"},
		{"Hitpoints", "HP"},
		{"Experience", "XP"},
		{"experience", "XP"},
		{"level", "lvl"},
		{"Level", "Lvl"},
	};

	private Search()
	{
	}

	/**
	 * The same text with common long names replaced by their short OSRS forms (Construction to Con,
	 * level to lvl, Corporeal Beast to Corp...). Only whole words are replaced.
	 */
	public static String shorten(String text)
	{
		if (text == null)
		{
			return "";
		}
		String out = text;
		for (String[] pair : SHORTEN)
		{
			out = out.replaceAll("\\b" + Pattern.quote(pair[0]) + "\\b", pair[1]);
		}
		return out;
	}

	private static void add(String shortName, String... longNames)
	{
		SHORT.put(shortName, longNames);
	}

	/**
	 * True if every word of {@code query} is found in {@code text} (ignoring case), as typed or as its long name.
	 * An empty query matches everything.
	 */
	public static boolean matches(String text, String query)
	{
		if (query == null || query.trim().isEmpty())
		{
			return true;
		}
		String hay = text == null ? "" : text.toLowerCase(Locale.ROOT);
		for (String word : query.trim().toLowerCase(Locale.ROOT).split("\\s+"))
		{
			if (!wordMatches(hay, word))
			{
				return false;
			}
		}
		return true;
	}

	private static boolean wordMatches(String hay, String word)
	{
		if (hay.contains(word))
		{
			return true;
		}
		String[] longNames = SHORT.get(word);
		if (longNames != null)
		{
			for (String l : longNames)
			{
				if (hay.contains(l))
				{
					return true;
				}
			}
		}
		return false;
	}
}
