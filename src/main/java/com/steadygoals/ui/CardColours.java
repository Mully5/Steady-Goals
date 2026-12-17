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
package com.steadygoals.ui;

import com.steadygoals.SteadyGoalsConfig;
import com.steadygoals.model.Goal;
import com.steadygoals.model.GoalKind;
import com.steadygoals.model.SourceType;
import java.awt.Color;

/**
 * The color of each kind of goal, shared by the side panel and the in-game overlay.
 */
public final class CardColours
{
	private CardColours()
	{
	}

	/**
	 * Outline and bar colour for each kind of task: ToG, quests, diaries, daily tasks, or custom goals.
	 */
	public static Color typeColour(Goal goal, SteadyGoalsConfig config)
	{
		if (goal.tog)
		{
			return config.togColour();
		}
		// Anything added as a diary's requirement (quests too) takes the diary's green.
		if (goal.source == SourceType.DIARY || "DIARY".equals(goal.madeFor))
		{
			return config.diaryColour();
		}
		if (goal.source == SourceType.QUEST || goal.source == SourceType.QUEST_POINTS)
		{
			return config.questColour();
		}
		// Skill, combat level and other goals added as requirements take their quest's or diary's colour.
		if ("DIARY".equals(goal.madeFor))
		{
			return config.diaryColour();
		}
		if ("QUEST".equals(goal.madeFor))
		{
			return config.questColour();
		}
		return goal.kind == GoalKind.DAILY ? config.dailyColour() : config.customColour();
	}
}
