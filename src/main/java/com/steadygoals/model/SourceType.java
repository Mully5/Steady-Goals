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

/**
 * Where a goal's progress comes from. Everything except MANUAL is read automatically.
 */
public enum SourceType
{
	SKILL_XP("Skill XP"),
	SKILL_LEVEL("Skill level"),
	BOSS_KC("Boss KC"),
	POINTS("Minigame / reward points"),
	GAME_DAILY("Game daily task"),
	MANUAL("Manual"),
	QUEST("Quest / miniquest"),
	DIARY("Achievement diary"),
	QUEST_POINTS("Quest points"),
	COMBAT_LEVEL("Combat level"),
	/**
	 * Done when everything it requires is done, e.g. "Barrows prep done".
	 */
	COMPLETION("Completion (when its requirements are done)"),
	FARMING_RUN("Farming / bird house run"),
	FARMING_CONTRACT("Farming contract check");

	private final String label;

	SourceType(String label)
	{
		this.label = label;
	}

	/**
	 * Kill counts are always whole kills and are labelled "KC".
	 */
	public boolean isKillCount()
	{
		return this == BOSS_KC;
	}

	/**
	 * Whole numbers that are shown as they are (kill counts, quest points, combat level), never shortened to 1.2k.
	 */
	public boolean isWholeCount()
	{
		return this == BOSS_KC || this == QUEST_POINTS || this == COMBAT_LEVEL || isFarming();
	}

	/**
	 * Amounts that grow as you play (XP, levels, KC, points, quest points, combat level): these get a
	 * progress bar under the XP drops when they go up (1.4.3).
	 */
	public boolean countsUp()
	{
		return this == SKILL_XP || this == SKILL_LEVEL || this == BOSS_KC || this == POINTS || this == QUEST_POINTS
			|| this == COMBAT_LEVEL;
	}

	/**
	 * Quests and diaries: done or not done (quests also "started"), read from the game.
	 */
	/**
	 * Counted by the plugin itself (patches planted, contract checks): starts at 0 and only goes up.
	 */
	public boolean isFarming()
	{
		return this == FARMING_RUN || this == FARMING_CONTRACT;
	}

	/**
	 * Farming runs and contract checks only make sense as daily tasks.
	 */
	public boolean isDailyOnly()
	{
		return isFarming();
	}

	public boolean isQuestLike()
	{
		return this == QUEST || this == DIARY;
	}

	/**
	 * Goals that only make sense with a target to reach (never "every day").
	 */
	public boolean isOneTimeOnly()
	{
		return this == COMPLETION || this == QUEST || this == DIARY || this == QUEST_POINTS || this == COMBAT_LEVEL;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
