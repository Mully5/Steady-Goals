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

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;

/**
 * Decides which "day" an instant belongs to.
 * <p>
 * The game's daily reset happens at 00:00 UTC. Working from UTC means daylight saving
 * is handled for free (it is 6 PM Central in winter and 7 PM in summer).
 */
public enum ResetClock
{
	/**
	 * Game daily reset, 00:00 UTC. Used by tasks the game itself resets (Zaff, Bert, Kingdom...).
	 */
	GAME_RESET("Game reset (00:00 UTC)"),

	/**
	 * Midnight in the player's own time zone. Used by every other goal.
	 */
	LOCAL_MIDNIGHT("Local midnight");

	private final String label;

	ResetClock(String label)
	{
		this.label = label;
	}

	public LocalDate dayOf(Instant instant, ZoneId localZone)
	{
		ZoneId zone = this == GAME_RESET ? ZoneOffset.UTC : localZone;
		return instant.atZone(zone).toLocalDate();
	}

	/**
	 * When the day after the one containing this instant starts.
	 */
	public Instant nextReset(Instant instant, ZoneId localZone)
	{
		ZoneId zone = this == GAME_RESET ? ZoneOffset.UTC : localZone;
		return dayOf(instant, localZone).plusDays(1).atStartOfDay(zone).toInstant();
	}

	@Override
	public String toString()
	{
		return label;
	}
}
