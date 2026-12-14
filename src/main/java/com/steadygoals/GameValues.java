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
package com.steadygoals;

import com.steadygoals.model.Goal;
import com.steadygoals.model.SourceType;
import com.steadygoals.quest.QuestData;
import com.steadygoals.quest.QuestStates;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.gameval.VarPlayerID;

/**
 * Where in the game each kind of goal reads its value: skill XP, a points varp or varbit, a game daily's varbit,
 * quest and diary progress, quest points or combat level. Boss KC and manual goals don't read from here.
 * Call {@link #read} on the client thread, outside other scripts (quest progress runs a game script).
 */
final class GameValues
{
	private GameValues()
	{
	}

	/**
	 * The goal's current value from the game, or null if it isn't read from the game or isn't known yet.
	 */
	static Long read(Client client, Goal g)
	{
		switch (g.source)
		{
			case SKILL_XP:
			case SKILL_LEVEL:
			{
				Skill skill = skillOf(g);
				// Hitpoints never has 0 XP on a real account, so 0 means stats have not arrived yet.
				if (skill == null || client.getSkillExperience(Skill.HITPOINTS) == 0)
				{
					return null;
				}
				return (long) client.getSkillExperience(skill);
			}
			case POINTS:
			{
				PointSystem points = PointSystem.fromName(g.sourceKey);
				if (points == null)
				{
					return null;
				}
				return (long) (points.isVarp() ? client.getVarpValue(points.getId()) : client.getVarbitValue(points.getId()));
			}
			case GAME_DAILY:
			{
				GameDaily daily = GameDaily.fromName(g.sourceKey);
				if (daily == null)
				{
					return null;
				}
				return daily.isDone(client.getVarbitValue(daily.getVarbitId())) ? 1L : 0L;
			}
			case QUEST:
			case DIARY:
			{
				QuestData.Entry entry = QuestData.get(g.sourceKey);
				return entry == null ? null : (long) QuestStates.read(client, entry);
			}
			case QUEST_POINTS:
				return (long) client.getVarpValue(VarPlayerID.QP);
			case COMBAT_LEVEL:
			{
				Player player = client.getLocalPlayer();
				return player == null ? null : (long) player.getCombatLevel();
			}
			default:
				return null;
		}
	}

	/**
	 * The varp the goal follows, or -1.
	 */
	static int varpFor(Goal g)
	{
		if (g.source == SourceType.QUEST_POINTS)
		{
			return VarPlayerID.QP;
		}
		if (g.source == SourceType.POINTS)
		{
			PointSystem points = PointSystem.fromName(g.sourceKey);
			return points != null && points.isVarp() ? points.getId() : -1;
		}
		return -1;
	}

	/**
	 * The varbit the goal follows, or -1.
	 */
	static int varbitFor(Goal g)
	{
		if (g.source == SourceType.POINTS)
		{
			PointSystem points = PointSystem.fromName(g.sourceKey);
			return points != null && !points.isVarp() ? points.getId() : -1;
		}
		if (g.source == SourceType.GAME_DAILY)
		{
			GameDaily daily = GameDaily.fromName(g.sourceKey);
			return daily == null ? -1 : daily.getVarbitId();
		}
		if (g.source == SourceType.DIARY || g.source == SourceType.QUEST)
		{
			// Diaries (and quests without a quest id) are a plain varbit; other quests are polled.
			QuestData.Entry entry = QuestData.get(g.sourceKey);
			return entry == null || entry.questId >= 0 ? -1 : entry.varbit;
		}
		return -1;
	}

	private static Skill skillOf(Goal g)
	{
		try
		{
			return Skill.valueOf(g.sourceKey);
		}
		catch (IllegalArgumentException e)
		{
			return null;
		}
	}
}
