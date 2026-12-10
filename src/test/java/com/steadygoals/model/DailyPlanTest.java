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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class DailyPlanTest
{
	private static Goal xpGoal(long gainedByDayStart, long today)
	{
		// 500k XP over 5 days, starting at 0 on day 100.
		Goal g = new Goal();
		g.kind = GoalKind.DEADLINE;
		g.source = SourceType.SKILL_XP;
		g.startValue = 0;
		g.target = 500_000;
		g.startEpochDay = 100;
		g.endEpochDay = 104;
		g.dayEpochDay = today;
		g.dayStartValue = gainedByDayStart;
		g.currentValue = gainedByDayStart;
		return g;
	}

	@Test
	public void dayOneIsEvenSplit()
	{
		DailyPlan p = DailyPlan.of(xpGoal(0, 100), 100);
		assertEquals(100_000, p.getBaseDaily());
		assertEquals(0, p.getAdjustment());
		assertEquals(DailyPlan.Schedule.ON_TRACK, p.getSchedule());
		assertEquals(5, p.getDaysLeft());
	}

	@Test
	public void behindShowsPositiveAdjustment()
	{
		// Only 60k on day one: 440k over 4 days = 110k, shown as 100k (+10k).
		DailyPlan p = DailyPlan.of(xpGoal(60_000, 101), 101);
		assertEquals(100_000, p.getBaseDaily());
		assertEquals(10_000, p.getAdjustment());
		assertEquals(DailyPlan.Schedule.BEHIND, p.getSchedule());
		assertEquals(110_000, p.getTodayTarget());
	}

	@Test
	public void aheadShowsNegativeAdjustment()
	{
		// 220k on day one: 280k over 4 days = 70k, shown as 100k (-30k).
		DailyPlan p = DailyPlan.of(xpGoal(220_000, 101), 101);
		assertEquals(-30_000, p.getAdjustment());
		assertEquals(DailyPlan.Schedule.AHEAD, p.getSchedule());
		assertEquals(70_000, p.getTodayTarget());
		// Bar: full = original 100k, marker at the 70k minimum.
		assertEquals(100_000, p.getBarFull());
		assertEquals(70_000, p.getBarMarker());
	}

	@Test
	public void aheadIsDoneOnlyAtOriginalAmount()
	{
		Goal g = xpGoal(220_000, 101);
		g.currentValue = 220_000 + 70_000;
		assertFalse(DailyPlan.of(g, 101).isDoneToday());
		g.currentValue = 220_000 + 100_000;
		assertTrue(DailyPlan.of(g, 101).isDoneToday());
	}

	@Test
	public void behindBarIncludesCatchUp()
	{
		DailyPlan p = DailyPlan.of(xpGoal(60_000, 101), 101);
		assertEquals(110_000, p.getBarFull());
		assertEquals(100_000, p.getBarMarker());
		assertEquals(110_000, p.getDoneTarget());
	}

	@Test
	public void doneTodayOnceTargetReached()
	{
		Goal g = xpGoal(60_000, 101);
		g.currentValue = 60_000 + 110_000;
		DailyPlan p = DailyPlan.of(g, 101);
		assertTrue(p.isDoneToday());
		assertFalse(p.isComplete());
	}

	@Test
	public void roundingNoiseIsOnTrack()
	{
		// 250 Tithe points... 100 KC over 3 days: base 34, after 34 kills 66/2 = 33. Not "ahead".
		Goal g = new Goal();
		g.source = SourceType.BOSS_KC;
		g.target = 100;
		g.startEpochDay = 0;
		g.endEpochDay = 2;
		g.dayEpochDay = 1;
		g.dayStartValue = 34;
		g.currentValue = 34;
		DailyPlan p = DailyPlan.of(g, 1);
		assertEquals(34, p.getBaseDaily());
		assertEquals(DailyPlan.Schedule.ON_TRACK, p.getSchedule());
	}

	@Test
	public void overdueNeedsEverythingLeft()
	{
		Goal g = xpGoal(400_000, 106);
		DailyPlan p = DailyPlan.of(g, 106);
		assertTrue(p.isOverdue());
		assertEquals(100_000, p.getRemaining());
	}

	@Test
	public void completeWhenTargetReached()
	{
		Goal g = xpGoal(500_000, 103);
		assertTrue(DailyPlan.of(g, 103).isComplete());
	}

	@Test
	public void dailyGoalCountsTodayOnly()
	{
		Goal g = new Goal();
		g.kind = GoalKind.DAILY;
		g.source = SourceType.BOSS_KC;
		g.target = 1;
		g.dayEpochDay = 5;
		g.dayStartValue = 40;
		g.currentValue = 40;
		assertFalse(DailyPlan.of(g, 5).isDoneToday());
		g.currentValue = 41;
		assertTrue(DailyPlan.of(g, 5).isDoneToday());
	}

	@Test
	public void startTomorrowHasNothingDueToday()
	{
		Goal g = xpGoal(0, 99);
		DailyPlan p = DailyPlan.of(g, 99); // goal starts on day 100
		assertTrue(p.isNotStarted());
		assertFalse(p.isDoneToday());
		assertEquals(100_000, p.getBaseDaily());
		assertEquals(5, p.getDaysLeft());
	}

	@Test
	public void doingExtraTodayMeansAheadTomorrow()
	{
		// Day one, on track at the start; 150k done today (50k more than the 100k needed).
		Goal g = xpGoal(0, 100);
		g.currentValue = 150_000;
		DailyPlan p = DailyPlan.of(g, 100);
		assertTrue(p.isDoneToday());
		assertEquals(DailyPlan.Schedule.ON_TRACK, p.getSchedule());
		assertTrue(p.isAheadAfterToday());

		// Exactly the daily amount: done, but not ahead.
		g.currentValue = 100_000;
		assertFalse(DailyPlan.of(g, 100).isAheadAfterToday());
	}

	@Test
	public void dailyMarkedCompleteByHandCountsForThatDayOnly()
	{
		Goal g = new Goal();
		g.kind = GoalKind.DAILY;
		g.source = SourceType.BOSS_KC;
		g.target = 1;
		g.dayEpochDay = 200;
		g.dayStartValue = 10;
		g.currentValue = 10;
		assertFalse(DailyPlan.of(g, 200).isDoneToday());
		g.manualDoneDay = 200;
		assertTrue(DailyPlan.of(g, 200).isDoneToday());
		assertFalse(DailyPlan.of(g, 201).isDoneToday());
	}
	@Test
	public void undatedGoalIsFuture()
	{
		Goal g = xpGoal(100_000, 101);
		g.endEpochDay = 0;
		DailyPlan p = DailyPlan.of(g, 101);
		assertTrue(p.isFuture());
		assertFalse(p.isLocked());
		assertFalse(p.isOverdue());
		assertEquals(400_000, p.getRemaining());
	}

	@Test
	public void lockedGoalMakesNoDailyPlan()
	{
		Goal g = xpGoal(0, 101);
		g.locked = true;
		DailyPlan p = DailyPlan.of(g, 101);
		assertTrue(p.isLocked());
		assertFalse(p.isFuture());
		assertEquals(0, p.getBaseDaily());
	}

	@Test
	public void manualCompleteIsComplete()
	{
		Goal g = xpGoal(0, 101);
		g.manualComplete = true;
		assertTrue(DailyPlan.of(g, 101).isComplete());
	}
}
