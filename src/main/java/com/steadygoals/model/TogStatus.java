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

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * What the Tears of Guthix tab shows: the chosen skill, the skills below it and whether you can play yet.
 */
public class TogStatus
{
	/**
	 * Tears of Guthix needs 100k total XP or 1 quest point since the last visit.
	 */
	public static final long XP_NEEDED = 100_000;
	public static final int DAYS_BETWEEN = 7;

	public static final class Gap
	{
		public final String skill;
		public final String label;
		public final long xp;

		public Gap(String skill, String label, long xp)
		{
			this.skill = skill;
			this.label = label;
			this.xp = xp;
		}
	}

	public boolean loggedIn;
	/**
	 * Skill (enum name) the player wants Tears of Guthix to train, or null.
	 */
	public String skill;
	public String skillLabel;
	/**
	 * Game day (UTC, the game's daily reset) of the last visit, or 0 if unknown.
	 */
	public long lastVisit;
	/**
	 * Total XP and quest points gained since the last visit, or -1 if unknown.
	 */
	public long xpSince = -1;
	public int qpSince = -1;
	/**
	 * Skills with less XP than the chosen one, lowest first: Tears of Guthix would train these instead.
	 */
	public List<Gap> gaps = new ArrayList<>();

	/**
	 * When this status was made (ms since 1970), for the countdown.
	 */
	public long nowMillis = System.currentTimeMillis();

	private static final long HOUR = 3_600_000L;
	private static final long DAY = 24 * HOUR;

	/**
	 * Today's game day: days since 1970 counted at the game reset (00:00 UTC).
	 */
	public static long gameDay(long millis)
	{
		return Math.floorDiv(millis, DAY);
	}

	/**
	 * When you can play again (ms since 1970): the game reset that starts the 7th day after the last visit, or 0.
	 */
	public long nextVisitMillis()
	{
		return lastVisit <= 0 ? 0 : nextVisit() * DAY;
	}

	/**
	 * Time left until the next visit (1.4.2): "now!" once it's open, hours in the last day, else days.
	 * Empty if the last visit is unknown.
	 */
	public String countdown()
	{
		if (lastVisit <= 0)
		{
			return "";
		}
		long left = nextVisitMillis() - nowMillis;
		if (left <= 0)
		{
			return "now!";
		}
		if (left < HOUR)
		{
			return "<1 h";
		}
		if (left < DAY)
		{
			return (left + HOUR - 1) / HOUR + " h";
		}
		return (left + DAY - 1) / DAY + " d";
	}

	public long nextVisit()
	{
		return lastVisit <= 0 ? 0 : lastVisit + DAYS_BETWEEN;
	}

	public boolean xpOrQpMet()
	{
		return xpSince >= XP_NEEDED || qpSince >= 1;
	}

	public boolean xpOrQpKnown()
	{
		return xpSince >= 0 && qpSince >= 0;
	}

	/**
	 * Whether the tab would look the same for both, so it only redraws when something changed.
	 */
	public boolean sameAs(TogStatus o)
	{
		if (loggedIn != o.loggedIn || lastVisit != o.lastVisit || xpSince != o.xpSince || qpSince != o.qpSince
			|| gaps.size() != o.gaps.size() || !Objects.equals(skill, o.skill)
			|| !countdown().equals(o.countdown()))
		{
			return false;
		}
		for (int i = 0; i < gaps.size(); i++)
		{
			if (gaps.get(i).xp != o.gaps.get(i).xp || !gaps.get(i).skill.equals(o.gaps.get(i).skill))
			{
				return false;
			}
		}
		return true;
	}
}
