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
 * What a goal needs from the player today. Pure calculation, no game access, so it is unit tested.
 * <p>
 * For a DEADLINE goal the "base" amount is the original even split:
 * (target - start) / total days. Each day the plugin also works out what is really needed to
 * still finish on time: (target - value at start of today) / days left. The difference is the
 * adjustment shown next to the base amount:
 * <ul>
 *   <li>Behind: 100k (+10k), red, card outlined red. Done for today at 110k.</li>
 *   <li>Ahead: 100k (-30k), green, card outlined green. Done for today at the original 100k;
 *   70k is the minimum to stay on schedule and is shown as a marker on the bar.</li>
 * </ul>
 */
public final class DailyPlan
{
	public enum Schedule
	{
		ON_TRACK,
		BEHIND,
		AHEAD
	}

	/**
	 * Ignore differences smaller than this share of the base amount (rounding noise).
	 */
	private static final double TOLERANCE = 0.01;

	private final long baseDaily;
	private final long adjustment;
	private final long todayProgress;
	private final long remaining;
	private final long daysLeft;
	private final Schedule schedule;
	private final boolean doneToday;
	private boolean aheadAfterToday;
	private final boolean complete;
	private final boolean overdue;
	private final boolean hasData;
	private final boolean notStarted;
	private boolean future;
	private boolean locked;
	private boolean waiting;

	private DailyPlan(long baseDaily, long adjustment, long todayProgress, long remaining, long daysLeft,
		Schedule schedule, boolean doneToday, boolean complete, boolean overdue, boolean hasData)
	{
		this(baseDaily, adjustment, todayProgress, remaining, daysLeft, schedule, doneToday, complete, overdue, hasData, false);
	}

	private DailyPlan(long baseDaily, long adjustment, long todayProgress, long remaining, long daysLeft,
		Schedule schedule, boolean doneToday, boolean complete, boolean overdue, boolean hasData, boolean notStarted)
	{
		this.notStarted = notStarted;
		this.baseDaily = baseDaily;
		this.adjustment = adjustment;
		this.todayProgress = todayProgress;
		this.remaining = remaining;
		this.daysLeft = daysLeft;
		this.schedule = schedule;
		this.doneToday = doneToday;
		this.complete = complete;
		this.overdue = overdue;
		this.hasData = hasData;
	}

	/**
	 * @param goal  the goal, already rolled over to {@code today} by the tracker
	 * @param today the current day (epoch day) on the goal's reset clock
	 */
	public static DailyPlan of(Goal goal, long today)
	{
		boolean markedDone = goal.kind == GoalKind.DAILY && goal.manualDoneDay != 0 && goal.manualDoneDay == today;
		if (goal.kind == GoalKind.DEADLINE && goal.isComplete())
		{
			// Includes goals marked complete by hand and completion goals, which may have no value.
			long base = goal.isUndated() ? 0 : evenSplit(goal);
			return new DailyPlan(base, 0, goal.todayProgress(), 0, 0, Schedule.ON_TRACK, true, true, false, goal.hasValue());
		}
		if (goal.locked || (goal.kind == GoalKind.DEADLINE && goal.isUndated()))
		{
			// Locked (waiting on prerequisites) or no due date yet: no daily amount, overall progress only.
			long remaining = goal.hasValue() ? Math.max(0, goal.target - goal.currentValue) : 0;
			DailyPlan plan = new DailyPlan(0, 0, 0, remaining, 0, Schedule.ON_TRACK, false, false, false, goal.hasValue());
			plan.locked = goal.locked;
			plan.future = !goal.locked;
			return plan;
		}
		if (!goal.hasValue())
		{
			long base = goal.kind == GoalKind.DAILY ? goal.target : evenSplit(goal);
			return new DailyPlan(base, 0, 0, 0, 0, Schedule.ON_TRACK, markedDone, false, false, false);
		}

		long todayProgress = goal.todayProgress();

		if (goal.kind == GoalKind.DAILY)
		{
			long dayTarget = goal.dailyTarget(today);
			boolean done = todayProgress >= dayTarget || markedDone;
			DailyPlan plan = new DailyPlan(goal.target, 0, todayProgress, Math.max(0, dayTarget - todayProgress), 1,
				Schedule.ON_TRACK, done, false, false, true);
			// Contract plant not ready again before the reset: not missed, just waiting.
			plan.waiting = dayTarget < goal.target && todayProgress < goal.target && !markedDone;
			return plan;
		}

		long remaining = Math.max(0, goal.target - goal.currentValue);
		long base = evenSplit(goal);

		if (goal.notStartedOn(today))
		{
			// "Start tomorrow" goal: nothing is due yet.
			return new DailyPlan(base, 0, 0, remaining, goal.endEpochDay - goal.startEpochDay + 1,
				Schedule.ON_TRACK, false, false, false, true, true);
		}

		if (goal.isComplete())
		{
			return new DailyPlan(base, 0, todayProgress, 0, 0, Schedule.ON_TRACK, true, true, false, true);
		}

		long daysLeft = goal.endEpochDay - today + 1;
		if (daysLeft <= 0)
		{
			// Past the due date: everything left is needed now.
			return new DailyPlan(base, Math.max(0, remaining - base), todayProgress, remaining, 0,
				Schedule.BEHIND, false, false, true, true);
		}

		long dayStart = goal.dayEpochDay == today ? goal.dayStartValue : goal.currentValue;
		long remainingAtDayStart = Math.max(0, goal.target - dayStart);
		double exactBase = exactSplit(goal);
		double exactNeeded = (double) remainingAtDayStart / daysLeft;
		double threshold = Math.max(1.0, exactBase * TOLERANCE);
		long needed = ceil(exactNeeded);

		Schedule schedule = Schedule.ON_TRACK;
		long adjustment = 0;
		if (exactNeeded - exactBase >= threshold)
		{
			schedule = Schedule.BEHIND;
			adjustment = Math.max(1, needed - base);
		}
		else if (exactBase - exactNeeded >= threshold)
		{
			schedule = Schedule.AHEAD;
			adjustment = Math.min(-1, needed - base);
		}

		// Behind: done once the catch-up amount is reached. Ahead: done at the original amount.
		long doneTarget = schedule == Schedule.AHEAD ? base : base + adjustment;
		boolean done = todayProgress >= doneTarget;
		DailyPlan plan = new DailyPlan(base, adjustment, todayProgress, remaining, daysLeft, schedule, done, false, false, true);
		// With today's progress counted, would tomorrow start ahead of plan? (Tints finished cards green.)
		plan.aheadAfterToday = daysLeft > 1 && exactBase - (double) remaining / (daysLeft - 1) >= threshold;
		return plan;
	}

	private static double exactSplit(Goal goal)
	{
		long totalDays = Math.max(1, goal.endEpochDay - goal.startEpochDay + 1);
		return Math.max(0, goal.target - goal.startValue) / (double) totalDays;
	}

	private static long evenSplit(Goal goal)
	{
		return ceil(exactSplit(goal));
	}

	private static long ceil(double value)
	{
		return (long) Math.ceil(value - 1e-9);
	}

	/**
	 * The original even-split daily amount (the number shown in normal text).
	 */
	/**
	 * A farming contract day capped below its target because the plant can't be ready more often.
	 */
	public boolean isWaiting()
	{
		return waiting;
	}

	public long getBaseDaily()
	{
		return baseDaily;
	}

	/**
	 * Positive when behind (shown red), negative when ahead (shown green), 0 when on track.
	 */
	public long getAdjustment()
	{
		return adjustment;
	}

	/**
	 * The amount needed to stay on schedule today: base plus adjustment.
	 */
	public long getTodayTarget()
	{
		return baseDaily + adjustment;
	}

	/**
	 * The amount at which the task counts as done for today: base + adjustment when behind,
	 * the original base amount when ahead or on track.
	 */
	public long getDoneTarget()
	{
		return schedule == Schedule.AHEAD ? baseDaily : baseDaily + adjustment;
	}

	/**
	 * Length of the "today" bar: the larger of the original amount and the adjusted amount.
	 */
	public long getBarFull()
	{
		return Math.max(baseDaily, baseDaily + adjustment);
	}

	/**
	 * Where to draw the marker on the "today" bar, or -1 for none.
	 * Behind: the original amount. Ahead: the minimum needed to stay on schedule.
	 */
	public long getBarMarker()
	{
		if (adjustment == 0)
		{
			return -1;
		}
		return Math.min(baseDaily, baseDaily + adjustment);
	}

	public long getTodayProgress()
	{
		return todayProgress;
	}

	public long getRemaining()
	{
		return remaining;
	}

	/**
	 * Days left including today. 0 when overdue or complete.
	 */
	public long getDaysLeft()
	{
		return daysLeft;
	}

	public Schedule getSchedule()
	{
		return schedule;
	}

	/**
	 * True when, counting today's progress, the goal is ahead of plan for tomorrow.
	 */
	public boolean isAheadAfterToday()
	{
		return aheadAfterToday;
	}

	public boolean isDoneToday()
	{
		return doneToday;
	}

	public boolean isComplete()
	{
		return complete;
	}

	public boolean isOverdue()
	{
		return overdue;
	}

	public boolean hasData()
	{
		return hasData;
	}

	/**
	 * True for a "start tomorrow" goal on the day it was created.
	 */
	public boolean isNotStarted()
	{
		return notStarted;
	}

	/**
	 * No due date yet: shown in Future with overall progress only.
	 */
	public boolean isFuture()
	{
		return future;
	}

	/**
	 * Waiting on prerequisites: no progress counts and no daily amount.
	 */
	public boolean isLocked()
	{
		return locked;
	}
}
