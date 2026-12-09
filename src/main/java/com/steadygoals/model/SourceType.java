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

/**
 * Where a goal's progress comes from. Everything except MANUAL is read automatically.
 */
public enum SourceType
{
	SKILL_XP("Skill XP", true),
	SKILL_LEVEL("Skill level", true),
	BOSS_KC("Boss KC", true),
	POINTS("Minigame / reward points", true),
	GAME_DAILY("Game daily task", true),
	MANUAL("Manual", false);

	private final String label;
	private final boolean automatic;

	SourceType(String label, boolean automatic)
	{
		this.label = label;
		this.automatic = automatic;
	}

	public boolean isAutomatic()
	{
		return automatic;
	}

	/**
	 * Kill counts are always whole kills and are labelled "KC".
	 */
	public boolean isKillCount()
	{
		return this == BOSS_KC;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
