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

import net.runelite.api.gameval.VarbitID;

/**
 * Daily tasks the game itself resets at 00:00 UTC. Each is read from a varbit, the same
 * values RuneLite's built-in Daily Task Indicators plugin uses. 0 means not claimed today.
 */
public enum GameDaily
{
	ZAFF_BATTLESTAVES("Zaff's battlestaves", VarbitID.ZAFF_LAST_CLAIMED),
	BERT_SAND("Bert's buckets of sand", VarbitID.YANILLE_SAND_CLAIMED),
	CROMPERTY_ESSENCE("Cromperty's pure essence", VarbitID.ARDOUGNE_FREE_ESSENCE),
	LUNDAIL_RUNES("Lundail's random runes", VarbitID.LUNDAIL_LAST_CLAIMED),
	FLAX_BOWSTRINGS("Flax keeper's bowstrings", VarbitID.SEERS_FREE_FLAX),
	RANTZ_ARROWS("Rantz's ogre arrows", VarbitID.WESTERN_RANTZ_ARROWS),
	THIRUS_DYNAMITE("Thirus's dynamite", VarbitID.KOUREND_FREE_DYNAMITE),
	KINGDOM_APPROVAL("Miscellania approval at 100%", VarbitID.MISC_APPROVAL)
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

	GameDaily(String label, int varbitId)
	{
		this.label = label;
		this.varbitId = varbitId;
	}

	public int getVarbitId()
	{
		return varbitId;
	}

	public boolean isDone(int value)
	{
		return value != 0;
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
