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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Old School style number shortening: 950, 9.5k, 100k, 1.23M, 2.1B.
 * Kill counts are always whole numbers and labelled "KC".
 */
public final class OsrsFormat
{
	private OsrsFormat()
	{
	}

	public static String amount(long value, boolean compact)
	{
		if (!compact)
		{
			return NumberFormat.getIntegerInstance(Locale.US).format(value);
		}

		long abs = Math.abs(value);
		String sign = value < 0 ? "-" : "";
		if (abs < 1_000)
		{
			return sign + abs;
		}
		if (abs < 1_000_000)
		{
			return sign + trim(abs / 1_000.0, 1) + "k";
		}
		if (abs < 1_000_000_000)
		{
			return sign + trim(abs / 1_000_000.0, 2) + "M";
		}
		return sign + trim(abs / 1_000_000_000.0, 2) + "B";
	}

	/**
	 * Signed adjustment, e.g. "+10k" or "-30k".
	 */
	public static String signed(long value, boolean compact)
	{
		return (value > 0 ? "+" : "") + amount(value, compact);
	}

	/**
	 * Kill counts never show partial kills or k/M shortening: "34 KC".
	 */
	public static String killCount(long value)
	{
		return NumberFormat.getIntegerInstance(Locale.US).format(value) + " KC";
	}

	/**
	 * Parse an amount the way players write it: "500k", "1.2m", "13,034,431", "250".
	 *
	 * @return the value, or null if the text is not a number
	 */
	public static Long parse(String text)
	{
		if (text == null)
		{
			return null;
		}
		String t = text.trim().toLowerCase(Locale.ROOT).replace(",", "").replace(" ", "");
		if (t.isEmpty())
		{
			return null;
		}
		long multiplier = 1;
		char last = t.charAt(t.length() - 1);
		if (last == 'k' || last == 'm' || last == 'b')
		{
			multiplier = last == 'k' ? 1_000L : last == 'm' ? 1_000_000L : 1_000_000_000L;
			t = t.substring(0, t.length() - 1);
		}
		try
		{
			BigDecimal value = new BigDecimal(t).multiply(BigDecimal.valueOf(multiplier));
			if (value.signum() < 0)
			{
				return null;
			}
			return value.setScale(0, RoundingMode.CEILING).longValueExact();
		}
		catch (NumberFormatException | ArithmeticException e)
		{
			return null;
		}
	}

	private static String trim(double value, int decimals)
	{
		// Round down so progress is never overstated (99,950 shows as 99.9k, not 100k).
		return BigDecimal.valueOf(value)
			.setScale(decimals, RoundingMode.DOWN)
			.stripTrailingZeros()
			.toPlainString();
	}
}
