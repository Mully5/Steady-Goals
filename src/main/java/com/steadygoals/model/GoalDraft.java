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

import java.util.ArrayList;
import java.util.List;

/**
 * What the add/edit form produces. The tracker turns it into a {@link Goal}
 * on the client thread, where it can read the starting value from the game.
 */
public class GoalDraft
{
	public String name = "";
	public GoalKind kind = GoalKind.DEADLINE;
	public SourceType source = SourceType.MANUAL;
	public String sourceKey = "";

	/**
	 * Target value. For SKILL_LEVEL this is the level, not XP.
	 * For DAILY goals it is the amount to gain each day.
	 */
	public long target;

	/**
	 * True when target is an amount to gain from now (e.g. "gain 500k XP") rather than a total to reach.
	 */
	public boolean targetIsGain;

	public long endEpochDay;
	// 0 on a due-date goal = no due date (Future).

	/**
	 * Due-date goals only: begin counting tomorrow instead of today.
	 */
	public boolean startTomorrow;
	public ResetClock resetClock = ResetClock.LOCAL_MIDNIGHT;

	/**
	 * A value the player typed in (current KC, manual progress). Null means "read it from the game".
	 */
	public Long knownValue;

	/**
	 * Icon chosen in the form, or null for the default.
	 */
	public String icon;

	/**
	 * Editing a goal that already has progress, with a new amount or due date (1.4.3): true keeps the progress
	 * made so far ("Change goal amount"), false starts over from today ("Reset goal"). Null = not asked.
	 */
	public Boolean keepProgress;

	/**
	 * Made from the Tears of Guthix tab (new goals only).
	 */
	public boolean tog;
	// FARMING_RUN: patches per run and whether Farming Guild patches count.
	public int runSize;
	public boolean runCountGuild;
	// ToG task: the chosen ToG skill it has to pass (S50).
	public String togPass;

	/**
	 * Custom groups the goal is in, and goals it requires (ids). Null = leave unchanged when editing.
	 */
	public List<String> groups;
	public List<String> requires;

	/**
	 * Quests and diaries: also add every requirement that isn't met yet as a goal (new goals only).
	 */
	public boolean addRequirements;

	/**
	 * Groups created from the goal form, to add before the goal.
	 */
	public List<GoalGroup> newGroups = new ArrayList<>();
}
