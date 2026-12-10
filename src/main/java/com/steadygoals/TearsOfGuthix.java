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

import com.steadygoals.model.TogStatus;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.client.config.ConfigManager;

/**
 * Tears of Guthix reminder: remembers your last visit and works out which skills are below the one you want trained.
 * Read-only: it only notices when you leave the Tears of Guthix cave.
 */
@Singleton
public class TearsOfGuthix
{
	/**
	 * Map region of the cave where the tears are collected.
	 */
	static final int TOG_REGION = 12948;
	/**
	 * Quest points (VarPlayer QUEST_POINTS).
	 */
	static final int QUEST_POINTS_VARP = 101;

	static final String SKILL_KEY = "togSkill";
	static final String VISIT_KEY = "togLastVisit";
	static final String XP_KEY = "togXpAtVisit";
	static final String QP_KEY = "togQpAtVisit";

	private final Client client;
	private final ConfigManager configManager;
	private boolean inCave;
	/**
	 * Total XP when you walked into the cave, or -1 when not in it.
	 */
	private long xpOnEntry = -1;
	private boolean recordedThisVisit;
	/**
	 * Ticks left after walking out during which Juna's XP still counts (in case it lands just after leaving).
	 */
	private int graceTicks;
	static final int GRACE_TICKS = 10;

	@Inject
	TearsOfGuthix(Client client, ConfigManager configManager)
	{
		this.client = client;
		this.configManager = configManager;
	}

	/**
	 * Call every game tick. Returns true when a visit was just recorded.
	 */
	public boolean onGameTick()
	{
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			return false;
		}
		Player player = client.getLocalPlayer();
		if (player == null || player.getWorldLocation() == null)
		{
			return false;
		}
		boolean now = player.getWorldLocation().getRegionID() == TOG_REGION;
		long xp = client.getOverallExperience();
		boolean entered = !inCave && now;
		boolean left = inCave && !now;
		inCave = now;
		if (entered)
		{
			xpOnEntry = xp;
			recordedThisVisit = false;
			return false;
		}
		if (left)
		{
			graceTicks = GRACE_TICKS;
		}
		else if (!now && graceTicks > 0)
		{
			graceTicks--;
		}
		// A visit counts when Juna's XP arrives: while you're in the cave, or just after you leave.
		// Walking in to look around doesn't count. A visit replaces any date typed in by hand.
		boolean watching = now || graceTicks > 0;
		if (watching && xpOnEntry >= 0 && xp > xpOnEntry && !recordedThisVisit)
		{
			recordVisit(xp);
			recordedThisVisit = true;
			return true;
		}
		if (!watching)
		{
			xpOnEntry = -1;
		}
		return false;
	}

	private void recordVisit(long xp)
	{
		// Remember the day and the XP / quest points, to measure the next 100k XP or 1 quest point from here.
		set(VISIT_KEY, Long.toString(LocalDate.now().toEpochDay()));
		set(XP_KEY, Long.toString(xp));
		set(QP_KEY, Integer.toString(client.getVarpValue(QUEST_POINTS_VARP)));
	}

	/**
	 * Forget where the player was. Call on logout, world hop and account switch, so the next account
	 * (or the next login) doesn't look like it just left the cave.
	 */
	public void reset()
	{
		inCave = false;
		xpOnEntry = -1;
		recordedThisVisit = false;
		graceTicks = 0;
	}

	public void setSkill(String skill)
	{
		set(SKILL_KEY, skill);
	}

	/**
	 * Typed in by the player. The XP and quest points at that time aren't known.
	 */
	public void setLastVisit(long epochDay)
	{
		set(VISIT_KEY, Long.toString(epochDay));
		configManager.unsetRSProfileConfiguration(SteadyGoalsConfig.GROUP, XP_KEY);
		configManager.unsetRSProfileConfiguration(SteadyGoalsConfig.GROUP, QP_KEY);
	}

	/**
	 * Build the tab's contents. Call on the client thread.
	 */
	public TogStatus status()
	{
		TogStatus s = new TogStatus();
		s.loggedIn = client.getGameState() == GameState.LOGGED_IN && client.getSkillExperience(Skill.HITPOINTS) > 0;
		s.skill = get(SKILL_KEY);
		s.lastVisit = parseLong(get(VISIT_KEY), 0);
		Skill chosen = skillOf(s.skill);
		s.skillLabel = chosen == null ? null : chosen.getName();
		if (!s.loggedIn)
		{
			return s;
		}
		long xpAtVisit = parseLong(get(XP_KEY), -1);
		long qpAtVisit = parseLong(get(QP_KEY), -1);
		if (xpAtVisit >= 0 && qpAtVisit >= 0)
		{
			s.xpSince = Math.max(0, client.getOverallExperience() - xpAtVisit);
			s.qpSince = (int) Math.max(0, client.getVarpValue(QUEST_POINTS_VARP) - qpAtVisit);
		}
		if (chosen != null)
		{
			long target = client.getSkillExperience(chosen);
			List<TogStatus.Gap> gaps = new ArrayList<>();
			for (Skill skill : Skill.values())
			{
				long xp = client.getSkillExperience(skill);
				if (skill != chosen && xp <= target)
				{
					// Just enough to pass the chosen skill: one more XP than it has.
					gaps.add(new TogStatus.Gap(skill.name(), skill.getName(), target - xp + 1));
				}
			}
			gaps.sort(Comparator.comparingLong((TogStatus.Gap g) -> g.xp).reversed());
			s.gaps = gaps;
		}
		return s;
	}

	private static Skill skillOf(String name)
	{
		if (name == null)
		{
			return null;
		}
		try
		{
			return Skill.valueOf(name);
		}
		catch (IllegalArgumentException e)
		{
			return null;
		}
	}

	private static long parseLong(String text, long fallback)
	{
		try
		{
			return text == null ? fallback : Long.parseLong(text);
		}
		catch (NumberFormatException e)
		{
			return fallback;
		}
	}

	private String get(String key)
	{
		return configManager.getRSProfileConfiguration(SteadyGoalsConfig.GROUP, key);
	}

	private void set(String key, String value)
	{
		configManager.setRSProfileConfiguration(SteadyGoalsConfig.GROUP, key, value);
	}
}
