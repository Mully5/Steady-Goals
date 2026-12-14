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
package com.steadygoals.quest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.Map;

/**
 * The built-in list of quests, miniquests and achievement diary tiers, and what each one requires.
 * Comes from {@link QuestTable}; nothing is looked up online.
 */
public final class QuestData
{
	public enum Type
	{
		QUEST,
		MINIQUEST,
		DIARY
	}

	/**
	 * One quest, miniquest or diary tier.
	 */
	public static final class Entry
	{
		/**
		 * Stable name used in saved goals, e.g. DRAGON_SLAYER_II or ARDOUGNE_HARD.
		 */
		public final String key;
		public final Type type;
		/**
		 * The game's quest id, or -1 when the state comes from {@link #varbit} instead.
		 */
		public final int questId;
		public final String name;
		/**
		 * Varbit that is at least {@link #varbitValue} once done (diaries, and quests without a quest id), or -1.
		 */
		public final int varbit;
		public final int varbitValue;
		public final List<Requirement> requirements;

		Entry(String key, Type type, int questId, String name, int varbit, int varbitValue, List<Requirement> requirements)
		{
			this.key = key;
			this.type = type;
			this.questId = questId;
			this.name = name;
			this.varbit = varbit;
			this.varbitValue = varbitValue;
			this.requirements = Collections.unmodifiableList(requirements);
		}

		@Override
		public String toString()
		{
			return name;
		}
	}

	/**
	 * One requirement: a skill level, another quest (finished, or just started), quest points or a combat level.
	 */
	public static final class Requirement
	{
		public enum Kind
		{
			SKILL,
			QUEST,
			QUEST_POINTS,
			COMBAT_LEVEL
		}

		public final Kind kind;
		/**
		 * Skill name (net.runelite.api.Skill#name) or quest key; empty for quest points and combat level.
		 */
		public final String key;
		/**
		 * Level, quest points or combat level. For quests: 2 = finished, 1 = started is enough.
		 */
		public final int amount;
		public final boolean boostable;

		public Requirement(Kind kind, String key, int amount, boolean boostable)
		{
			this.kind = kind;
			this.key = key;
			this.amount = amount;
			this.boostable = boostable;
		}
	}

	private static final Map<String, Entry> BY_KEY = new LinkedHashMap<>();

	static
	{
		for (String row : QuestTable.ROWS)
		{
			Entry e = parse(row);
			if (e != null)
			{
				BY_KEY.put(e.key, e);
			}
		}
	}

	private QuestData()
	{
	}

	public static Entry get(String key)
	{
		return key == null ? null : BY_KEY.get(key);
	}

	/**
	 * Every quest, miniquest and diary tier.
	 */
	public static Collection<Entry> all()
	{
		return Collections.unmodifiableCollection(BY_KEY.values());
	}

	/**
	 * Quests and miniquests (or diary tiers), A to Z.
	 */
	public static List<Entry> list(boolean diaries)
	{
		List<Entry> list = new ArrayList<>();
		for (Entry e : BY_KEY.values())
		{
			if ((e.type == Type.DIARY) == diaries)
			{
				list.add(e);
			}
		}
		if (diaries)
		{
			// Regions A to Z, each region's tiers Easy, Medium, Hard, Elite.
			list.sort(Comparator.comparing((Entry e) -> region(e.name), String.CASE_INSENSITIVE_ORDER)
				.thenComparingInt(e -> tier(e.name)));
		}
		else
		{
			list.sort((a, b) -> sortName(a.name).compareToIgnoreCase(sortName(b.name)));
		}
		return list;
	}

	/**
	 * The first diary tier of the region named in {@code text} (e.g. "Ardougne" or "Lumbridge &amp; Draynor") that
	 * isn't finished yet, or the Elite tier if all are; null if the text names no diary region.
	 */
	public static Entry nextDiaryTier(String text, Set<String> finished)
	{
		if (text == null)
		{
			return null;
		}
		String wanted = plain(text);
		Entry last = null;
		for (Entry e : list(true))
		{
			if (wanted.isEmpty() || !wanted.equals(plain(region(e.name))))
			{
				continue;
			}
			if (!finished.contains(e.key))
			{
				return e;
			}
			last = e;
		}
		return last;
	}

	private static final List<String> TIERS = Arrays.asList("easy", "medium", "hard", "elite");

	/**
	 * "Lumbridge & Draynor Hard" is region "Lumbridge & Draynor".
	 */
	static String region(String diaryName)
	{
		int space = diaryName.lastIndexOf(' ');
		return space < 0 ? diaryName : diaryName.substring(0, space);
	}

	static int tier(String diaryName)
	{
		int t = TIERS.indexOf(diaryName.substring(diaryName.lastIndexOf(' ') + 1).toLowerCase(Locale.ROOT));
		return t < 0 ? TIERS.size() : t;
	}

	/**
	 * Find a quest by the name the game shows in the quest list.
	 */
	public static Entry byName(String name)
	{
		if (name == null)
		{
			return null;
		}
		// Ignore case, spaces and punctuation, so small spelling differences (an apostrophe, a dash) still match.
		String wanted = plain(name);
		for (Entry e : BY_KEY.values())
		{
			if (e.type != Type.DIARY && plain(e.name).equals(wanted))
			{
				return e;
			}
		}
		return null;
	}

	private static String plain(String name)
	{
		return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
	}

	/**
	 * "The Restless Ghost" sorts under R, like in the game's quest list.
	 */
	static String sortName(String name)
	{
		return name.regionMatches(true, 0, "The ", 0, 4) ? name.substring(4) : name;
	}

	static Entry parse(String row)
	{
		String[] f = row.split("\\|", -1);
		if (f.length < 6)
		{
			return null;
		}
		Type type = f[1].equals("D") ? Type.DIARY : f[1].equals("M") ? Type.MINIQUEST : Type.QUEST;
		int varbit = -1;
		int varbitValue = 0;
		if (!f[4].isEmpty())
		{
			String[] v = f[4].split(":");
			varbit = Integer.parseInt(v[1]);
			varbitValue = Integer.parseInt(v[2]);
		}
		List<Requirement> reqs = new ArrayList<>();
		for (String r : f[5].split(";"))
		{
			if (r.isEmpty())
			{
				continue;
			}
			String[] p = r.split(":");
			switch (p[0])
			{
				case "S":
					reqs.add(new Requirement(Requirement.Kind.SKILL, p[1], Integer.parseInt(p[2]), p.length > 3));
					break;
				case "Q":
					reqs.add(new Requirement(Requirement.Kind.QUEST, p[1], p.length > 2 ? 1 : 2, false));
					break;
				case "P":
					reqs.add(new Requirement(Requirement.Kind.QUEST_POINTS, "", Integer.parseInt(p[1]), false));
					break;
				case "C":
					reqs.add(new Requirement(Requirement.Kind.COMBAT_LEVEL, "", Integer.parseInt(p[1]), false));
					break;
				default:
					break;
			}
		}
		return new Entry(f[0], type, Integer.parseInt(f[2]), f[3], varbit, varbitValue, reqs);
	}
}
