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
 * Suggestions for goals past their due date.
 */
public final class Overdue
{
	/**
	 * Days of history used for the recent pace.
	 */
	public static final int PACE_DAYS = 7;

	private Overdue()
	{
	}

	/**
	 * Average gained per day over the last 7 days (not counting today), or 0 if unknown.
	 */
	public static double recentPace(Goal goal, long today)
	{
		if (goal.history == null)
		{
			return 0;
		}
		long total = 0;
		for (DayRecord r : goal.history)
		{
			if (r.day >= today - PACE_DAYS && r.day < today)
			{
				total += Math.max(0, r.gained);
			}
		}
		return total / (double) PACE_DAYS;
	}

	/**
	 * A new due date that finishes what's left at the recent pace, or -1 when the pace is unknown.
	 * Today counts as the first day.
	 */
	public static long suggestedEnd(Goal goal, long today)
	{
		double pace = recentPace(goal, today);
		if (pace <= 0 || !goal.hasValue())
		{
			return -1;
		}
		long remaining = Math.max(0, goal.target - goal.currentValue);
		long days = Math.max(1, (long) Math.ceil(remaining / pace - 1e-9));
		return today + days - 1;
	}

	/**
	 * Restart a goal that was marked as missed: same length and same amount as before, from today.
	 * A "gain X" goal gets X again from where you are now; a fixed target (e.g. level 80) keeps it.
	 */
	public static void restartMissed(Goal g, long today)
	{
		long length = g.endEpochDay > 0 ? Math.max(0, g.endEpochDay - g.startEpochDay) : 0;
		long gain = g.target - g.startValue;
		g.startEpochDay = today;
		g.endEpochDay = g.endEpochDay > 0 ? today + length : 0;
		if (g.hasValue())
		{
			g.startValue = g.currentValue;
			g.dayStartValue = g.currentValue;
			if (g.targetIsGain)
			{
				g.target = g.currentValue + Math.max(0, gain);
			}
		}
		g.remindedOverdue = false;
		g.remindedDueDay = 0;
		g.notifiedToday = false;
	}
}
