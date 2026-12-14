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

import com.steadygoals.util.GoalText;
import com.steadygoals.util.Search;

/**
 * The filter on Home. Saved as text, e.g. "ALL", "SKILLS", "GROUP:&lt;id&gt;".
 */
public final class HomeFilter
{
	public static final String ALL = "ALL";
	public static final String SKILLS = "SKILLS";
	public static final String BOSSES = "BOSSES";
	public static final String POINTS = "POINTS";
	public static final String GAME_DAILIES = "GAME_DAILIES";
	public static final String MANUAL = "MANUAL";
	public static final String DAILY_TASKS = "DAILY_TASKS";
	public static final String TOG = "TOG";
	public static final String QUESTS = "QUESTS";
	public static final String DIARIES = "DIARIES";
	public static final String FAVORITES = "FAVORITES";
	public static final String LONG_TERM = "LONG_TERM";
	public static final String GROUP_PREFIX = "GROUP:";

	private HomeFilter()
	{
	}

	/**
	 * Does the goal pass the filter and the search text?
	 *
	 * @param longTermDays goals due more than this many days from today count as long-term
	 */
	public static boolean matches(Goal goal, String filter, String search, long today, int longTermDays)
	{
		if (search != null && !search.trim().isEmpty()
			&& !Search.matches(GoalText.searchText(goal), search))
		{
			return false;
		}
		if (filter == null || filter.equals(ALL))
		{
			return true;
		}
		if (filter.startsWith(GROUP_PREFIX))
		{
			return goal.groupIds().contains(filter.substring(GROUP_PREFIX.length()));
		}
		switch (filter)
		{
			case SKILLS:
				return goal.source == SourceType.SKILL_XP || goal.source == SourceType.SKILL_LEVEL;
			case BOSSES:
				return goal.source == SourceType.BOSS_KC;
			case POINTS:
				return goal.source == SourceType.POINTS;
			case GAME_DAILIES:
				return goal.source == SourceType.GAME_DAILY;
			case MANUAL:
				return goal.source == SourceType.MANUAL || goal.source == SourceType.COMPLETION;
			case DAILY_TASKS:
				return goal.kind == GoalKind.DAILY;
			case TOG:
				return goal.tog;
			case QUESTS:
				return goal.source == SourceType.QUEST || goal.source == SourceType.QUEST_POINTS;
			case DIARIES:
				return goal.source == SourceType.DIARY;
			case FAVORITES:
				return goal.favorite;
			case LONG_TERM:
				return goal.kind == GoalKind.DEADLINE && (goal.isUndated() || goal.endEpochDay - today > longTermDays);
			default:
				return true;
		}
	}

	/**
	 * Label for the filter button.
	 */
	public static String label(String filter, String groupName)
	{
		if (filter == null || filter.equals(ALL))
		{
			return "All";
		}
		if (filter.startsWith(GROUP_PREFIX))
		{
			return groupName == null ? "All" : groupName;
		}
		switch (filter)
		{
			case SKILLS:
				return "Skills";
			case BOSSES:
				return "Bosses";
			case POINTS:
				return "Points";
			case GAME_DAILIES:
				return "Game dailies";
			case MANUAL:
				return "Manual";
			case DAILY_TASKS:
				return "Daily tasks";
			case TOG:
				return "ToG tasks";
			case QUESTS:
				return "Quests";
			case DIARIES:
				return "Diaries";
			case FAVORITES:
				return "Favorites";
			case LONG_TERM:
				return "Long-term";
			default:
				return "All";
		}
	}
}
