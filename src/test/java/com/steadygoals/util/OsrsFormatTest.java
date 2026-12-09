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
package com.steadygoals.util;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class OsrsFormatTest
{
	@Test
	public void shortensLikeOsrs()
	{
		assertEquals("950", OsrsFormat.amount(950, true));
		assertEquals("9.5k", OsrsFormat.amount(9_500, true));
		assertEquals("100k", OsrsFormat.amount(100_000, true));
		assertEquals("99.9k", OsrsFormat.amount(99_950, true));
		assertEquals("1.23M", OsrsFormat.amount(1_230_000, true));
		assertEquals("2M", OsrsFormat.amount(2_000_000, true));
		assertEquals("1,230,000", OsrsFormat.amount(1_230_000, false));
	}

	@Test
	public void signedAdjustments()
	{
		assertEquals("+10k", OsrsFormat.signed(10_000, true));
		assertEquals("-30k", OsrsFormat.signed(-30_000, true));
	}

	@Test
	public void parsesPlayerShorthand()
	{
		assertEquals(Long.valueOf(500_000), OsrsFormat.parse("500k"));
		assertEquals(Long.valueOf(1_230_000), OsrsFormat.parse("1.23M"));
		assertEquals(Long.valueOf(13_034_431), OsrsFormat.parse("13,034,431"));
		assertEquals(Long.valueOf(250), OsrsFormat.parse(" 250 "));
		assertEquals(null, OsrsFormat.parse("abc"));
		assertEquals(null, OsrsFormat.parse(""));
	}

	@Test
	public void killCountIsWhole()
	{
		assertEquals("1,250 KC", OsrsFormat.killCount(1250));
	}
}
