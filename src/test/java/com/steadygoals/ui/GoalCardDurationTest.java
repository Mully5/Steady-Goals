package com.steadygoals.ui;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class GoalCardDurationTest
{
	@Test
	public void shortTimesShowMinutes()
	{
		assertEquals("52 min", GoalCard.duration(52 * 60_000L));
		assertEquals("1 h 5 min", GoalCard.duration(65 * 60_000L));
	}

	@Test
	public void longTimesShowDaysAndHours()
	{
		assertEquals("1 d 4 h", GoalCard.duration((28 * 60 + 10) * 60_000L));
	}
}
