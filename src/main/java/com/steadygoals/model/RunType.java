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

import net.runelite.api.gameval.ItemID;

/**
 * The kinds of farming and bird house runs a run goal can follow.
 */
public enum RunType
{
	HERB("Herb run", "herb patches", 5, ResetClock.GAME_RESET, ItemID.UNIDENTIFIED_RANARR),
	ALLOTMENT("Allotment run", "allotment patches", 6, ResetClock.GAME_RESET, ItemID.CABBAGE),
	TREE("Tree run", "trees", 5, ResetClock.LOCAL_MIDNIGHT, ItemID.YEW_LOGS),
	FRUIT_TREE("Fruit tree run", "fruit trees", 5, ResetClock.LOCAL_MIDNIGHT, ItemID.PINEAPPLE),
	HARDWOOD_TREE("Hardwood tree run", "hardwood trees", 3, ResetClock.LOCAL_MIDNIGHT, ItemID.MAHOGANY_LOGS),
	SPECIAL_TREE("Special tree run", "special trees", 3, ResetClock.LOCAL_MIDNIGHT, ItemID.SPIRIT_TREE_SEED),
	BIRD_HOUSE("Bird house run", "bird houses", 4, ResetClock.LOCAL_MIDNIGHT, ItemID.BIRDHOUSE_OAK);

	/**
	 * Icon of the "Check farming contract" goal.
	 */
	public static final int CONTRACT_ICON = ItemID.SEEDBOX;

	private final String label;
	private final String patches;
	private final int defaultSize;
	private final ResetClock defaultReset;
	private final int iconItemId;

	RunType(String label, String patches, int defaultSize, ResetClock defaultReset, int iconItemId)
	{
		this.iconItemId = iconItemId;
		this.label = label;
		this.patches = patches;
		this.defaultSize = defaultSize;
		this.defaultReset = defaultReset;
	}

	/**
	 * What one run is made of, e.g. "herb patches", "trees" or "bird houses".
	 */
	public String patches()
	{
		return patches;
	}

	/**
	 * The short word for counting them: "patches", "trees" or "bird houses".
	 */
	public String unit()
	{
		switch (this)
		{
			case HERB:
			case ALLOTMENT:
				return "patches";
			case BIRD_HOUSE:
				return "bird houses";
			default:
				return "trees";
		}
	}

	/**
	 * Form label, e.g. "Trees per run".
	 */
	public String perRunLabel()
	{
		String u = unit();
		return Character.toUpperCase(u.charAt(0)) + u.substring(1) + " per run";
	}

	/**
	 * What doing one of them is called on the card: "planted", or "seeded" for bird houses.
	 */
	public String doneWord()
	{
		return this == BIRD_HOUSE ? "seeded" : "planted";
	}

	public int iconItemId()
	{
		return iconItemId;
	}

	public int defaultSize()
	{
		return defaultSize;
	}

	/**
	 * Herb and allotment runs follow the game reset (diary teleports reset then); the rest local midnight.
	 */
	public ResetClock defaultReset()
	{
		return defaultReset;
	}

	/**
	 * Bird houses are on Fossil Island only: at most 4.
	 */
	public int maxSize()
	{
		return this == BIRD_HOUSE ? 4 : 20;
	}

	public static RunType fromName(String name)
	{
		for (RunType t : values())
		{
			if (t.name().equals(name))
			{
				return t;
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
