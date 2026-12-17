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

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the kill count from the header of an open collection log page, e.g. "Zulrah kills: 54" (S33).
 */
public final class CollectionLogKc
{
	private static final Pattern LINE = Pattern.compile("^(.+?):\\s*([\\d,]+)$");

	private CollectionLogKc()
	{
	}

	/**
	 * The KC shown in the header lines (title excluded), or null when the page shows none.
	 * Lines like "Obtained: 5/10" are skipped; a line naming kills, a count or completions wins.
	 */
	public static Integer kc(List<String> lines)
	{
		Integer first = null;
		for (String raw : lines)
		{
			String line = raw == null ? "" : raw.replaceAll("<[^>]*>", "").trim();
			Matcher m = LINE.matcher(line);
			if (!m.matches())
			{
				continue;
			}
			String label = m.group(1).toLowerCase();
			if (label.startsWith("obtained"))
			{
				continue;
			}
			int value;
			try
			{
				value = Integer.parseInt(m.group(2).replace(",", ""));
			}
			catch (NumberFormatException e)
			{
				continue;
			}
			if (label.contains("kill") || label.contains("count") || label.contains("completion") || label.contains("clear"))
			{
				return value;
			}
			if (first == null)
			{
				first = value;
			}
		}
		return first;
	}

	/**
	 * The page title with formatting tags removed.
	 */
	public static String title(String raw)
	{
		return raw == null ? "" : raw.replaceAll("<[^>]*>", "").trim();
	}
}
