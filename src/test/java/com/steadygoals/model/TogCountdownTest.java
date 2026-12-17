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
import org.junit.Test;

public class TogCountdownTest
{
	private static final long HOUR = 3_600_000L;
	private static final long DAY = 24 * HOUR;

	private static TogStatus at(long lastVisit, long now)
	{
		TogStatus s = new TogStatus();
		s.lastVisit = lastVisit;
		s.nowMillis = now;
		return s;
	}

	@Test
	public void countsToTheGameReset()
	{
		long visit = 20000;
		// Visited late on game day 20000: it opens at 00:00 UTC on day 20007, not 7 x 24 hours later.
		assertEquals(visit, TogStatus.gameDay(visit * DAY + 23 * HOUR));
		assertEquals((visit + 7) * DAY, at(visit, 0).nextVisitMillis());
		assertEquals("7 d", at(visit, visit * DAY + 23 * HOUR).countdown());
		assertEquals("2 d", at(visit, (visit + 5) * DAY + HOUR).countdown());
		assertEquals("1 d", at(visit, (visit + 6) * DAY).countdown());
		assertEquals("23 h", at(visit, (visit + 6) * DAY + HOUR).countdown());
		assertEquals("1 h", at(visit, (visit + 7) * DAY - HOUR).countdown());
		assertEquals("<1 h", at(visit, (visit + 7) * DAY - 60_000).countdown());
		assertEquals("now!", at(visit, (visit + 7) * DAY).countdown());
		assertEquals("", at(0, 0).countdown());
	}
}
