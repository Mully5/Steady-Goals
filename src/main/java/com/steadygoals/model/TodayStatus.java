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

/**
 * A goal's state today in a few words, for the in-game overlay, pop-ups and the bar under the XP drops (v1.4).
 * Same rules as the side panel: red when behind or overdue, green when ahead or done.
 */
public final class TodayStatus
{
	public enum Tone
	{
		NEUTRAL,
		BEHIND,
		OVERDUE,
		AHEAD,
		DONE
	}

	public final double fraction;
	public final Tone tone;
	public final String text;

	private TodayStatus(double fraction, Tone tone, String text)
	{
		this.fraction = Math.max(0, Math.min(1, fraction));
		this.tone = tone;
		this.text = text;
	}

	public static TodayStatus of(Goal g, DailyPlan plan, boolean compact)
	{
		SourceType source = g.source;
		if (plan.isComplete())
		{
			return new TodayStatus(1, Tone.DONE, "Complete!");
		}
		if (source == SourceType.GAME_DAILY)
		{
			boolean done = g.hasValue() && plan.isDoneToday();
			return new TodayStatus(done ? 1 : 0, done ? Tone.DONE : Tone.NEUTRAL, done ? "Done for today" : "Not done yet");
		}
		if (source == SourceType.COMPLETION)
		{
			int total = Math.max(1, g.requiresCount);
			return new TodayStatus(g.requiresDoneCount / (double) total, Tone.NEUTRAL,
				g.requiresDoneCount + " / " + g.requiresCount + " requirements done");
		}
		if (source.isQuestLike())
		{
			return new TodayStatus(g.hasValue() ? g.currentValue / (double) Math.max(1, g.target) : 0, Tone.NEUTRAL,
				GoalText.questState(g));
		}
		if (!plan.hasData())
		{
			return new TodayStatus(0, Tone.NEUTRAL, "Waiting for data");
		}
		String unit = GoalText.unit(source);
		if (plan.isOverdue())
		{
			return new TodayStatus(1, Tone.OVERDUE, "Overdue: " + GoalText.amount(source, plan.getRemaining(), compact) + unit + " left");
		}
		if (plan.isFuture())
		{
			long span = g.overallSpan();
			long gained = g.overallGained();
			return new TodayStatus(span <= 0 ? 0 : gained / (double) span, Tone.NEUTRAL,
				GoalText.amount(source, gained, compact) + " / " + GoalText.amount(source, span, compact) + unit + " overall");
		}
		long goal = Math.max(1, plan.getDoneTarget());
		String text = GoalText.amount(source, plan.getTodayProgress(), compact) + " / "
			+ GoalText.amount(source, plan.getBaseDaily(), compact) + unit + " today";
		if (plan.getAdjustment() != 0)
		{
			text += " (" + GoalText.signed(source, plan.getAdjustment(), compact) + ")";
		}
		Tone tone;
		if (plan.isDoneToday())
		{
			tone = Tone.DONE;
		}
		else if (plan.getSchedule() == DailyPlan.Schedule.BEHIND)
		{
			tone = Tone.BEHIND;
		}
		else if (plan.getSchedule() == DailyPlan.Schedule.AHEAD)
		{
			tone = Tone.AHEAD;
		}
		else
		{
			tone = Tone.NEUTRAL;
		}
		return new TodayStatus(plan.getTodayProgress() / (double) goal, tone, text);
	}
}
