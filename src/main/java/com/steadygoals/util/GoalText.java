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

import com.steadygoals.GameDaily;
import com.steadygoals.PointSystem;
import com.steadygoals.model.Goal;
import com.steadygoals.model.RunType;
import com.steadygoals.model.SourceType;
import com.steadygoals.quest.QuestData;
import com.steadygoals.quest.QuestStates;
import net.runelite.api.Skill;

/**
 * Shared wording for goals: units, amounts and what a goal tracks. Used by the cards and the goal form.
 */
public final class GoalText
{
	private GoalText()
	{
	}

	/**
	 * Unit suffix with a leading space (" XP", " KC", " pts"), or "" for manual counts and game dailies.
	 */
	public static String unit(SourceType source)
	{
		switch (source)
		{
			case SKILL_XP:
			case SKILL_LEVEL:
				return " XP";
			case BOSS_KC:
				return " KC";
			case POINTS:
				return " pts";
			case QUEST_POINTS:
				return " QP";
			case FARMING_RUN:
				return " runs";
			case FARMING_CONTRACT:
				return " checks";
			default:
				return "";
		}
	}

	/**
	 * An amount in OSRS style (100k, 1.23M); kill counts are always whole numbers.
	 */
	public static String amount(SourceType source, long value, boolean compact)
	{
		return source.isWholeCount() ? Long.toString(value) : OsrsFormat.amount(value, compact);
	}

	/**
	 * Like {@link #amount} with a + or - sign.
	 */
	public static String signed(SourceType source, long value, boolean compact)
	{
		return source.isWholeCount() ? (value > 0 ? "+" : "") + value : OsrsFormat.signed(value, compact);
	}

	/**
	 * Display name for a saved skill key ("MINING" -> "Mining"); the key itself if it isn't a skill.
	 */
	public static String skillName(String key)
	{
		try
		{
			return Skill.valueOf(key).getName();
		}
		catch (IllegalArgumentException | NullPointerException e)
		{
			return key == null ? "" : key;
		}
	}

	/**
	 * What a goal tracks, e.g. "Mining XP", "Zulrah KC", "Tithe Farm points".
	 */
	public static String tracks(SourceType source, String sourceKey)
	{
		switch (source)
		{
			case SKILL_XP:
				return skillName(sourceKey) + " XP";
			case SKILL_LEVEL:
				return skillName(sourceKey) + " level";
			case BOSS_KC:
				return sourceKey + " KC";
			case POINTS:
			{
				PointSystem p = PointSystem.fromName(sourceKey);
				return p == null ? "Points" : p.toString();
			}
			case GAME_DAILY:
				return "Game daily";
			case QUEST:
			case DIARY:
			{
				QuestData.Entry e = QuestData.get(sourceKey);
				if (e == null)
				{
					return source == SourceType.QUEST ? "Quest" : "Achievement diary";
				}
				return e.type == QuestData.Type.DIARY ? e.name + " diary" : e.name;
			}
			case QUEST_POINTS:
				return "Quest points";
			case COMBAT_LEVEL:
				return "Combat level";
			case FARMING_RUN:
			{
				RunType type = RunType.fromName(sourceKey);
				return (type == null ? "Farming run" : type.toString()) + " farming";
			}
			case FARMING_CONTRACT:
				return "Farming contract guild";
			default:
				return "Your own count";
		}
	}

	/**
	 * "Not started", "Started" or "Finished" for a quest or diary goal (diaries are just done or not).
	 */
	public static String questState(Goal goal)
	{
		if (!goal.hasValue())
		{
			return "Log in to check";
		}
		if (goal.currentValue >= QuestStates.FINISHED)
		{
			return goal.source == SourceType.DIARY ? "Done" : "Finished";
		}
		if (goal.currentValue >= QuestStates.STARTED)
		{
			return "Started";
		}
		return goal.source == SourceType.DIARY ? "Not done" : "Not started";
	}

	/**
	 * Everything the Home search box looks in: the goal's name and what it tracks (skill, boss, points, game daily,
	 * quest or diary).
	 */
	public static String searchText(Goal goal)
	{
		StringBuilder sb = new StringBuilder(goal.name == null ? "" : goal.name);
		if (goal.source != null)
		{
			sb.append(' ').append(tracks(goal.source, goal.sourceKey));
			if (goal.source == SourceType.GAME_DAILY)
			{
				GameDaily daily = GameDaily.fromName(goal.sourceKey);
				if (daily != null)
				{
					sb.append(' ').append(daily);
				}
			}
		}
		return sb.toString();
	}
}
