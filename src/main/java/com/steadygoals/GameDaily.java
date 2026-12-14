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
import net.runelite.api.gameval.VarbitID;

/**
 * Daily tasks the game itself resets at 00:00 UTC. Each is read from a varbit, the same
 * values RuneLite's built-in Daily Task Indicators plugin uses. 0 means not claimed today.
 */
public enum GameDaily
{
	ZAFF_BATTLESTAVES("Zaff's battlestaves", VarbitID.ZAFF_LAST_CLAIMED, ItemID.BATTLESTAFF),
	BERT_SAND("Bert's buckets of sand", VarbitID.YANILLE_SAND_CLAIMED, ItemID.BUCKET_SAND),
	CROMPERTY_ESSENCE("Cromperty's pure essence", VarbitID.ARDOUGNE_FREE_ESSENCE, ItemID.BLANKRUNE_HIGH),
	LUNDAIL_RUNES("Lundail's random runes", VarbitID.LUNDAIL_LAST_CLAIMED, ItemID.NATURERUNE),
	FLAX_BOWSTRINGS("Flax keeper's bowstrings", VarbitID.SEERS_FREE_FLAX, ItemID.BOW_STRING),
	RANTZ_ARROWS("Rantz's ogre arrows", VarbitID.WESTERN_RANTZ_ARROWS, ItemID.OGRE_ARROW),
	THIRUS_DYNAMITE("Thirus's dynamite", VarbitID.KOUREND_FREE_DYNAMITE, ItemID.LOVAKENGJ_DYNAMITE_FUSED),
	KINGDOM_APPROVAL("Miscellania approval at 100%", VarbitID.MISC_APPROVAL, ItemID.COINS)
		{
			@Override
			public boolean isDone(int value)
			{
				// Approval is stored out of 127; 127 shows as 100% in game.
				return value >= MAX_APPROVAL;
			}
		};

	private static final int MAX_APPROVAL = 127;

	private final String label;
	private final int varbitId;

	private final int iconItemId;

	GameDaily(String label, int varbitId, int iconItemId)
	{
		this.label = label;
		this.varbitId = varbitId;
		this.iconItemId = iconItemId;
	}

	/**
	 * Item shown as the default icon for this task.
	 */
	public int getIconItemId()
	{
		return iconItemId;
	}

	public int getVarbitId()
	{
		return varbitId;
	}

	public boolean isDone(int value)
	{
		return value != 0;
	}

	/**
	 * Estimated Miscellania approval in percent: it drops 2.5% of the maximum a day, or 1% after Royal Trouble,
	 * counted from the last day the game sent a new value (the same estimate as RuneLite's Miscellania plugin).
	 */
	public static int approvalPercent(int lastValue, long daysSince, boolean royalTrouble)
	{
		double perDay = royalTrouble ? 0.01 : 0.025;
		int value = lastValue - (int) (Math.max(0, daysSince) * perDay * MAX_APPROVAL);
		return Math.max(0, value) * 100 / MAX_APPROVAL;
	}

	public static GameDaily fromName(String name)
	{
		for (GameDaily d : values())
		{
			if (d.name().equals(name))
			{
				return d;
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
