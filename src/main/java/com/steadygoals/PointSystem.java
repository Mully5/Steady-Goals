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

import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

/**
 * Reward point balances the game sends to the client, so they can be tracked automatically.
 * Some are varbits, some are varps (VarPlayer).
 * <p>
 * Not here because the client has no readable value for them: Pest Control, Mahogany Homes,
 * Guardians of the Rift. Those would need to be read from chat messages or interfaces instead.
 */
public enum PointSystem
{
	TITHE_FARM("Tithe Farm points", VarbitID.HOSIDIUS_TITHE_REWARDPOINTS, false, "skill:FARMING"),
	SLAYER("Slayer points", VarbitID.SLAYER_POINTS, false, "skill:SLAYER"),
	NIGHTMARE_ZONE("Nightmare Zone points", VarPlayerID.NZONE_REWARDPOINTS, true,
		"item:" + ItemID.NZONE4DOSEABSORPTIONPOTION),
	GIANTS_FOUNDRY("Giants' Foundry reward points", VarPlayerID.GIANTS_FOUNDRY_REWARD_SHOP_POINTS, true,
		"item:" + ItemID.GIANTS_FOUNDRY_COLOSSAL_BLADE);

	private final String label;
	private final int id;
	private final boolean varp;
	private final String icon;

	PointSystem(String label, int id, boolean varp, String icon)
	{
		this.label = label;
		this.id = id;
		this.varp = varp;
		this.icon = icon;
	}

	/**
	 * Default icon for goals that track these points.
	 */
	public String getIcon()
	{
		return icon;
	}

	public int getId()
	{
		return id;
	}

	/**
	 * True when {@link #getId()} is a varp (VarPlayer) id, false when it is a varbit id.
	 */
	public boolean isVarp()
	{
		return varp;
	}

	public static PointSystem fromName(String name)
	{
		for (PointSystem p : values())
		{
			if (p.name().equals(name))
			{
				return p;
			}
		}
		return null;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
