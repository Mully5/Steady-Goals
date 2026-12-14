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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import org.junit.Test;

public class TogJournalTest
{
	private static final long TODAY = 20000;

	@Test
	public void daysLeftSetsTheLastVisit()
	{
		assertEquals(Long.valueOf(TODAY - 4), TearsOfGuthix.lastVisitFromJournal(
			"<col=800000>Tears of Guthix</col> I can visit Juna again in 3 days.", TODAY, 0));
		assertEquals(Long.valueOf(TODAY - 6), TearsOfGuthix.lastVisitFromJournal(
			"Tears of Guthix: 1 more day until I can play again", TODAY, 0));
	}

	@Test
	public void canPlayNowOnlyMovesAWaitingVisit()
	{
		String now = "Tears of Guthix. I can play the minigame now.";
		assertEquals(Long.valueOf(TODAY - 7), TearsOfGuthix.lastVisitFromJournal(now, TODAY, TODAY - 2));
		assertNull(TearsOfGuthix.lastVisitFromJournal(now, TODAY, TODAY - 10));
	}

	@Test
	public void otherJournalsAreIgnored()
	{
		assertNull(TearsOfGuthix.lastVisitFromJournal("Cook's Assistant. Come back in 3 days.", TODAY, 0));
		assertNull(TearsOfGuthix.lastVisitFromJournal("Tears of Guthix. Visit once every 7 days.", TODAY, 0));
		assertNull(TearsOfGuthix.lastVisitFromJournal(null, TODAY, 0));
	}
}
