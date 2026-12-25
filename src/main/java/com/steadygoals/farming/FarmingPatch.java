/*
 * Copyright (c) 2018 Abex
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *     list of conditions and the following disclaimer.
 *  2. Redistributions in binary form must reproduce the above copyright notice,
 *     this list of conditions and the following disclaimer in the documentation
 *     and/or other materials provided with the distribution.
 *
 *  THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 *  ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 *  WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 *  DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 *  ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 *  (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 *  LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 *  ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 *  (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 *  SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
/*
 * Copied from RuneLite's Time Tracking plugin (net.runelite.client.plugins.timetracking), BSD-2-Clause,
 * keeping its copyright notice above. Changes: own package, no Lombok, only what Steady Goals needs.
 */
package com.steadygoals.farming;

public final class FarmingPatch
{
	private FarmingRegion region;
	private final String name;
	private final int varbit;
	private final PatchImplementation implementation;

	FarmingPatch(String name, int varbit, PatchImplementation implementation)
	{
		this(name, varbit, implementation, -1);
	}

	FarmingPatch(String name, int varbit, PatchImplementation implementation, int farmer)
	{
		this(name, varbit, implementation, farmer, -1);
	}

	FarmingPatch(String name, int varbit, PatchImplementation implementation, int farmer, int patchNumber)
	{
		this.name = name;
		this.varbit = varbit;
		this.implementation = implementation;
	}

	void setRegion(FarmingRegion region)
	{
		this.region = region;
	}

	public FarmingRegion getRegion()
	{
		return region;
	}

	public String getName()
	{
		return name;
	}

	public int getVarbit()
	{
		return varbit;
	}

	public PatchImplementation getImplementation()
	{
		return implementation;
	}

	/**
	 * Same key as RuneLite's Time Tracking: region ID and varbit.
	 */
	public String key()
	{
		return region.getRegionID() + "." + varbit;
	}
}
