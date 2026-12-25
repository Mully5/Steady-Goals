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

import com.steadygoals.farming.CropState;
import com.steadygoals.farming.FarmingPatch;
import com.steadygoals.farming.FarmingRegion;
import com.steadygoals.farming.FarmingWorld;
import com.steadygoals.farming.PatchImplementation;
import com.steadygoals.farming.PatchState;
import com.steadygoals.farming.Produce;
import com.steadygoals.model.RunType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

/**
 * Watches farming patches and bird houses (read only) and reports newly planted ones.
 *
 * <p>The game sends a patch's state only while you are near it, through varbits shared by every farming area
 * (FARMING_TRANSMIT_A, B...), so they mean a different patch in each area. Like RuneLite's Time Tracking plugin,
 * a value only counts once we've seen the same area for a couple of ticks: right after arriving the varbits may
 * still hold the last area's values. A patch counts as planted when it turns into a crop at its first growth
 * stage from anything else (weeds, empty, dead, a grown crop).</p>
 */
final class FarmingRuns
{
	/**
	 * Ticks to wait after arriving somewhere new before trusting patch values.
	 */
	static final int SETTLE_TICKS = 2;

	/**
	 * A bird house fills about 50 minutes after it's seeded.
	 */
	static final long BIRD_HOUSE_MILLIS = 50 * 60_000L;

	/**
	 * Kinds of bird house (regular to redwood), as in RuneLite's BirdHouse enum.
	 */
	private static final int BIRD_HOUSE_KINDS = 9;

	private static final int[] BIRD_HOUSE_VARPS = {
		VarPlayerID.BIRDHOUSE_TRANSMIT_A, VarPlayerID.BIRDHOUSE_TRANSMIT_B,
		VarPlayerID.BIRDHOUSE_TRANSMIT_C, VarPlayerID.BIRDHOUSE_TRANSMIT_D};

	/**
	 * Something worth counting.
	 */
	static final class Event
	{
		/**
		 * The run type this patch belongs to, or null for a contract-only event.
		 */
		final RunType type;
		final String key;
		final boolean inGuild;
		/**
		 * When the crop will be grown (epoch millis), or 0 if unknown.
		 */
		final long readyAt;
		/**
		 * This counts as a farming contract check (contract crop planted, or a dead contract plant cleared).
		 */
		final boolean contractCheck;
		/**
		 * When the contract plant will next be ready, or 0 if this event doesn't tell.
		 */
		final long contractReadyAt;
		/**
		 * How long the planted crop takes to grow (millis), or 0.
		 */
		final long growMillis;

		Event(RunType type, String key, boolean inGuild, long readyAt, boolean contractCheck, long contractReadyAt,
			long growMillis)
		{
			this.growMillis = growMillis;
			this.type = type;
			this.key = key;
			this.inGuild = inGuild;
			this.readyAt = readyAt;
			this.contractCheck = contractCheck;
			this.contractReadyAt = contractReadyAt;
		}
	}

	private final FarmingWorld world;
	private final Map<String, PatchState> lastPatch = new HashMap<>();
	private final Map<Integer, Integer> lastBirdHouse = new HashMap<>();
	private Set<FarmingRegion> lastRegions = new HashSet<>();
	private int settle;

	FarmingRuns(FarmingWorld world)
	{
		this.world = world;
	}

	/**
	 * Forget everything seen (login, world hop, account switch): the next values are a fresh start.
	 */
	void reset()
	{
		lastPatch.clear();
		lastBirdHouse.clear();
		lastRegions = new HashSet<>();
		settle = 0;
	}

	/**
	 * The run type a patch counts toward, or null for patches no run follows (flowers, hops, compost...).
	 */
	static RunType runTypeOf(PatchImplementation impl)
	{
		switch (impl)
		{
			case HERB:
				return RunType.HERB;
			case ALLOTMENT:
				return RunType.ALLOTMENT;
			case TREE:
				return RunType.TREE;
			case FRUIT_TREE:
				return RunType.FRUIT_TREE;
			case HARDWOOD_TREE:
				return RunType.HARDWOOD_TREE;
			case SPIRIT_TREE:
			case REDWOOD:
			case CALQUAT:
			case CELASTRUS:
			case CRYSTAL_TREE:
				return RunType.SPECIAL_TREE;
			default:
				return null;
		}
	}

	/**
	 * Whether this state is a crop just planted (its first growth stage).
	 */
	static boolean isPlanted(PatchState s)
	{
		return s != null && s.getCropState() == CropState.GROWING && s.getStage() == 0
			&& s.getProduce() != Produce.WEEDS && s.getProduce() != Produce.SCARECROW;
	}

	/**
	 * Minutes from planting until the crop is grown (one growth tick per stage after the first).
	 */
	static long growMillis(Produce p)
	{
		return Math.max(0, (long) p.getTickrate() * Math.max(0, p.getStages() - 1)) * 60_000L;
	}

	/**
	 * Read the patches around the player once a tick.
	 *
	 * @param regions      the farming areas the player is in (FarmingWorld.getRegionsForLocation)
	 * @param varbits      reads a varbit
	 * @param contractType the value of FARMGUILD_CONTRACT_TYPE (0 = no contract)
	 * @param now          epoch millis
	 */
	List<Event> observe(Collection<FarmingRegion> regions, IntUnaryOperator varbits, long now)
	{
		List<Event> events = new ArrayList<>();
		Set<FarmingRegion> current = new HashSet<>(regions);
		if (!current.equals(lastRegions))
		{
			lastRegions = current;
			settle = SETTLE_TICKS;
		}
		if (settle > 0)
		{
			// Just arrived: the shared varbits may still describe the last area. Take a fresh baseline instead.
			settle--;
			for (FarmingRegion region : current)
			{
				for (FarmingPatch patch : region.getPatches())
				{
					lastPatch.put(patch.key(), patch.getImplementation().forVarbitValue(varbits.applyAsInt(patch.getVarbit())));
				}
			}
			return events;
		}

		Produce contract = null;
		int contractType = varbits.applyAsInt(VarbitID.FARMGUILD_CONTRACT_TYPE);
		if (contractType != 0)
		{
			contract = Produce.getByContractVarbitValue(contractType);
		}

		for (FarmingRegion region : current)
		{
			boolean guild = region == world.getFarmingGuildRegion();
			for (FarmingPatch patch : region.getPatches())
			{
				String key = patch.key();
				PatchState now0 = patch.getImplementation().forVarbitValue(varbits.applyAsInt(patch.getVarbit()));
				boolean seen = lastPatch.containsKey(key);
				PatchState before = lastPatch.get(key);
				lastPatch.put(key, now0);
				if (!seen || now0 == null || same(before, now0))
				{
					continue;
				}
				boolean contractPatch = guild && contract != null && patch.getImplementation() == contract.getPatchImplementation();
				boolean planted = isPlanted(now0) && !isPlanted(before);
				if (planted)
				{
					RunType type = runTypeOf(patch.getImplementation());
					long ready = now + growMillis(now0.getProduce());
					boolean contractCrop = contractPatch
						&& (now0.getProduce() == contract || contract == Produce.ANYHERB);
					if (type != null || contractCrop)
					{
						events.add(new Event(type, key, guild, ready, contractCrop, contractCrop ? ready : 0,
							growMillis(now0.getProduce())));
					}
				}
				else if (contractPatch && before != null && before.getCropState() == CropState.DEAD
					&& now0.getCropState() != CropState.DEAD)
				{
					// A dead contract plant cleared.
					events.add(new Event(null, key, true, 0, true, 0, 0));
				}
				else if (contractPatch && before != null && before.getCropState() == CropState.HARVESTABLE)
				{
					// B24: a grown contract plant harvested (herbs, allotments and other crops have no Check-health;
					// each pick changes the patch, and picks within 10 minutes count once).
					events.add(new Event(null, key, true, 0, true, 0, 0));
				}
			}
		}
		return events;
	}

	private static boolean same(PatchState a, PatchState b)
	{
		if (a == null || b == null)
		{
			return a == b;
		}
		return a.getProduce() == b.getProduce() && a.getCropState() == b.getCropState() && a.getStage() == b.getStage();
	}

	/**
	 * Read the four bird house spaces once a tick. A space counts when a built house gets its seeds;
	 * its birds are caught about 50 minutes later.
	 *
	 * @param varps reads a varp
	 */
	List<Event> observeBirdHouses(IntUnaryOperator varps, long now)
	{
		List<Event> events = new ArrayList<>();
		for (int varp : BIRD_HOUSE_VARPS)
		{
			int value = varps.applyAsInt(varp);
			Integer before = lastBirdHouse.put(varp, value);
			if (before == null || before == value)
			{
				continue;
			}
			// Only a built house getting its seeds counts. Values that jump from nothing (0) straight to seeded are the
			// game sending the houses' state when you arrive or log in, not you filling them (B23).
			if (seeded(value) && built(before))
			{
				events.add(new Event(RunType.BIRD_HOUSE, "birdhouse." + varp, false, now + BIRD_HOUSE_MILLIS, false, 0,
					BIRD_HOUSE_MILLIS));
			}
		}
		return events;
	}

	/**
	 * Same rule as RuneLite's BirdHouseState: any other value from 1 up is a house built but not seeded yet.
	 */
	static boolean built(int value)
	{
		return value > 0 && value <= 3 * BIRD_HOUSE_KINDS && value % 3 != 0;
	}

	/**
	 * Same rule as RuneLite's BirdHouseState: a positive multiple of 3 is a seeded house.
	 */
	static boolean seeded(int value)
	{
		return value > 0 && value <= 3 * BIRD_HOUSE_KINDS && value % 3 == 0;
	}
}
