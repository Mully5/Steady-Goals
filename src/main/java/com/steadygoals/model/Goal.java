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

import com.google.gson.annotations.SerializedName;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * One tracked goal. Plain fields so it serialises cleanly with RuneLite's Gson.
 * Dates are stored as epoch days (LocalDate.toEpochDay) to avoid needing a Gson adapter.
 * <p>
 * Progress values are always "higher is better" longs: XP for skills (level goals are
 * converted to the XP for that level), KC for bosses, point balance for minigame points,
 * 0/1 for game dailies, and a free number for manual goals.
 */
public class Goal
{
	public String id = UUID.randomUUID().toString();
	public String name = "";
	public GoalKind kind = GoalKind.DEADLINE;
	public SourceType source = SourceType.MANUAL;

	/**
	 * Skill name (net.runelite.api.Skill#name), boss name, GameDaily#name or PointSystem#name depending on source.
	 */
	public String sourceKey = "";

	/**
	 * For SKILL_LEVEL goals, the level the player chose. The target below is the XP for it.
	 */
	public int targetLevel;

	public ResetClock resetClock = ResetClock.LOCAL_MIDNIGHT;

	/**
	 * DEADLINE: the value to reach. DAILY: the amount to gain each day.
	 */
	public long target;

	/**
	 * "Gain X XP" goals created before the starting XP was known: added to the start value on first read.
	 */
	public long pendingGain;

	/**
	 * Value when the goal was created (or when its parameters were last re-based).
	 */
	public long startValue;
	public long startEpochDay;

	/**
	 * Last day (inclusive) of a DEADLINE goal. Unused for DAILY goals.
	 */
	public long endEpochDay;

	/**
	 * Latest known value. -1 until the plugin has read it at least once.
	 */
	public long currentValue = -1;

	/**
	 * Value at the start of the current day, and which day that is.
	 */
	public long dayStartValue;
	public long dayEpochDay;

	/**
	 * GAME_DAILY only: set when the game reset passed while logged in. The game does not clear
	 * these varbits until the next login, so the old "claimed" value must be ignored until then.
	 */
	public boolean staleUntilRelog;

	/**
	 * True once the "done for today" chat message has been sent for dayEpochDay.
	 */
	public boolean notifiedToday;

	/**
	 * True once the "goal complete" chat message has been sent.
	 */
	public boolean notifiedComplete;

	/**
	 * Favorites sit at the top of the list with a gold outline.
	 */
	// Saved under its original British spelling so existing saves keep their favorites.
	@SerializedName("favourite")
	public boolean favorite;

	/**
	 * Made from the Tears of Guthix tab: the card shows a small stone bowl under its icon.
	 */
	public boolean tog;

	/**
	 * Added automatically as a requirement of a quest ("QUEST") or diary tier ("DIARY"): the card takes that colour.
	 * Null for goals made by hand. A requirement shared by several keeps the first one.
	 */
	public String madeFor;

	/**
	 * One entry per finished day (most recent last), capped at about a year.
	 */
	public List<DayRecord> history = new ArrayList<>();

	/**
	 * True for "gain X" goals (e.g. gain 500k XP): the target moves with the start value
	 * when a "start tomorrow" goal begins.
	 */
	public boolean targetIsGain;

	/**
	 * Finished goals and stopped daily tasks live in the Finished Archive. History is kept.
	 */
	public boolean archived;
	public long archivedEpochDay;

	/**
	 * Icon chosen by the player, e.g. "skill:MINING", "boss:VORKATH" or "item:1391".
	 * Null means the default icon for what the goal tracks. (Added in 1.1.3; older saves have none.)
	 */
	public String icon;

	/**
	 * Daily tasks: the day the player marked it complete by hand (0 = never). Counts as done for that day only.
	 * (Added in 1.1.6.)
	 */
	public long manualDoneDay;

	/**
	 * A due-date goal marked complete by hand (right-click Mark complete).
	 */
	public boolean manualComplete;

	/**
	 * Archived as missed (overdue goal given up on) rather than finished.
	 */
	public boolean missed;

	/**
	 * Ids of the custom groups this goal is in. A goal can be in several groups.
	 */
	public List<String> groups = new ArrayList<>();

	/**
	 * The card's own "Show on overlay" choice: null follows the overlay setting (v1.4).
	 */
	public Boolean overlayShow;

	/**
	 * Keep this goal on the overlay once it's done for today or complete. Off (the default) hides it then (1.4.2).
	 */
	public boolean overlayKeepDone;

	/**
	 * Ids of the goals that must be done before this one unlocks.
	 */
	public List<String> requires = new ArrayList<>();

	/**
	 * Skill level goals added as a quest or diary requirement that can be met with a boost.
	 */
	public boolean boostable;

	/**
	 * A quest or diary goal whose missing requirements are added as goals at the next login (it was made while
	 * logged out, when the plugin can't see what's already done).
	 */
	public boolean pendingRequirements;

	/**
	 * Game dailies that follow a slowly changing number (Miscellania approval): the last value seen change, and the
	 * game day it changed (0 = not seen change yet).
	 */
	public int seenValue;
	public long seenEpochDay;

	/**
	 * Miscellania approval only: Royal Trouble is finished, so approval drops more slowly.
	 */
	public boolean royalTrouble;

	/**
	 * Day the "due tomorrow" reminder was sent, and whether the overdue reminder was sent.
	 */
	public long remindedDueDay;
	public boolean remindedOverdue;

	/**
	 * FARMING_RUN: different patches (or bird houses) planted that make one run.
	 */
	public int runSize;

	/**
	 * FARMING_RUN: whether Farming Guild patches count (off by default: they are for contracts).
	 */
	public boolean runCountGuild;

	/**
	 * FARMING_RUN: the patches planted so far in the run in progress (RuneLite Time Tracking keys).
	 */
	public List<String> runPatches = new ArrayList<>();

	/**
	 * FARMING_RUN: when the crops of the run in progress will all be grown (epoch millis, 0 = unknown).
	 */
	public long runPartReadyAt;

	/**
	 * FARMING_RUN: the patches of the last finished run (S55). The run size is a minimum, so more different patches
	 * planted before its crops are grown join that run instead of starting the next one.
	 */
	public List<String> runDonePatches = new ArrayList<>();

	/**
	 * FARMING_RUN: when the last finished run's crops are grown, so the next run is ready (epoch millis, 0 = none).
	 */
	public long runReadyAt;

	/**
	 * FARMING_RUN: the runReadyAt already announced, so "run ready" only pops up once.
	 */
	public long runReadyNotified;

	/**
	 * FARMING_CONTRACT: when the contract plant will be ready to check (epoch millis, 0 = unknown).
	 */
	public long contractReadyAt;

	/**
	 * FARMING_CONTRACT: when the last check was counted (checks a few minutes apart count once).
	 */
	public long contractLastCheck;

	/**
	 * FARMING_CONTRACT: on day capEpochDay, at most capTarget checks are possible (the plant can't be ready more often).
	 */
	public long capEpochDay;
	public long capTarget;

	/**
	 * ToG task (S50): the chosen ToG skill this task has to pass. When that skill gains XP the target rises with it.
	 */
	public String togPass;

	/**
	 * FARMING_CONTRACT: how long the contract crop takes to grow (millis), learned when it's planted.
	 */
	public long contractGrowMillis;

	/**
	 * Worked out by the tracker from the other goals each time something changes; never saved.
	 * {@code locked}: something it requires isn't done yet. {@code requirementsDone}: everything it requires is done.
	 */
	public transient boolean locked;
	public transient boolean requirementsDone;
	public transient int requiresDoneCount;
	public transient int requiresCount;
	/**
	 * Combat level goals: what it takes to get there (S20), filled in while logged in.
	 */
	public transient String combatHint;

	public boolean hasValue()
	{
		return currentValue >= 0;
	}

	public long todayProgress()
	{
		if (!hasValue())
		{
			return 0;
		}
		return Math.max(0, currentValue - dayStartValue);
	}

	/**
	 * How much this goal is about from its starting point (e.g. 250k XP to gain), at least 1.
	 */
	public long overallSpan()
	{
		return Math.max(1, target - startValue);
	}

	/**
	 * How much of {@link #overallSpan()} has been done so far, from 0 to the span.
	 */
	public long overallGained()
	{
		return Math.max(0, Math.min(overallSpan(), currentValue - startValue));
	}

	public boolean isComplete()
	{
		if (kind != GoalKind.DEADLINE)
		{
			return false;
		}
		if (manualComplete)
		{
			return true;
		}
		if (source == SourceType.COMPLETION)
		{
			return requirementsDone;
		}
		return hasValue() && currentValue >= target;
	}

	/**
	 * A due-date goal with no due date yet (shown in Future).
	 */
	public boolean isUndated()
	{
		return kind == GoalKind.DEADLINE && endEpochDay <= 0;
	}

	/**
	 * Group ids, never null (older saves don't have the field).
	 */
	public List<String> groupIds()
	{
		if (groups == null)
		{
			groups = new ArrayList<>();
		}
		return groups;
	}

	/**
	 * The last finished run's patches, never null (older saves don't have the field).
	 */
	public List<String> runDoneKeys()
	{
		if (runDonePatches == null)
		{
			runDonePatches = new ArrayList<>();
		}
		return runDonePatches;
	}

	/**
	 * Required goal ids, never null (older saves don't have the field).
	 */
	public List<String> runPatchKeys()
	{
		if (runPatches == null)
		{
			runPatches = new ArrayList<>();
		}
		return runPatches;
	}

	/**
	 * FARMING_RUN: the next run's crops are grown and no new run has been started yet.
	 */
	public boolean runReady(long nowMillis)
	{
		return source == SourceType.FARMING_RUN && runReadyAt > 0 && nowMillis >= runReadyAt && runPatchKeys().isEmpty();
	}

	/**
	 * Today's target for a daily goal: lower on days the farming contract plant can't be ready that often.
	 */
	public long dailyTarget(long today)
	{
		if (source == SourceType.FARMING_CONTRACT && capEpochDay == today && capTarget < target)
		{
			return Math.max(0, capTarget);
		}
		return target;
	}

	public List<String> requiredIds()
	{
		if (requires == null)
		{
			requires = new ArrayList<>();
		}
		return requires;
	}

	/**
	 * A due-date goal created with "start tomorrow" that hasn't begun yet.
	 */
	public boolean notStartedOn(long today)
	{
		return kind == GoalKind.DEADLINE && today < startEpochDay;
	}

	public Goal copy()
	{
		Goal g = new Goal();
		g.id = id;
		g.combatHint = combatHint;
		g.name = name;
		g.kind = kind;
		g.source = source;
		g.sourceKey = sourceKey;
		g.targetLevel = targetLevel;
		g.resetClock = resetClock;
		g.target = target;
		g.pendingGain = pendingGain;
		g.startValue = startValue;
		g.startEpochDay = startEpochDay;
		g.endEpochDay = endEpochDay;
		g.currentValue = currentValue;
		g.dayStartValue = dayStartValue;
		g.dayEpochDay = dayEpochDay;
		g.staleUntilRelog = staleUntilRelog;
		g.notifiedToday = notifiedToday;
		g.notifiedComplete = notifiedComplete;
		g.favorite = favorite;
		g.tog = tog;
		g.madeFor = madeFor;
		g.targetIsGain = targetIsGain;
		g.archived = archived;
		g.archivedEpochDay = archivedEpochDay;
		g.icon = icon;
		g.manualDoneDay = manualDoneDay;
		g.manualComplete = manualComplete;
		g.missed = missed;
		g.overlayShow = overlayShow;
		g.overlayKeepDone = overlayKeepDone;
		g.groups = new ArrayList<>(groupIds());
		g.requires = new ArrayList<>(requiredIds());
		g.remindedDueDay = remindedDueDay;
		g.remindedOverdue = remindedOverdue;
		g.runSize = runSize;
		g.runCountGuild = runCountGuild;
		g.runPatches = new ArrayList<>(runPatchKeys());
		g.runDonePatches = new ArrayList<>(runDoneKeys());
		g.runPartReadyAt = runPartReadyAt;
		g.runReadyAt = runReadyAt;
		g.runReadyNotified = runReadyNotified;
		g.contractReadyAt = contractReadyAt;
		g.contractLastCheck = contractLastCheck;
		g.capEpochDay = capEpochDay;
		g.capTarget = capTarget;
		g.togPass = togPass;
		g.contractGrowMillis = contractGrowMillis;
		g.boostable = boostable;
		g.pendingRequirements = pendingRequirements;
		g.seenValue = seenValue;
		g.seenEpochDay = seenEpochDay;
		g.royalTrouble = royalTrouble;
		g.locked = locked;
		g.requirementsDone = requirementsDone;
		g.requiresDoneCount = requiresDoneCount;
		g.requiresCount = requiresCount;
		g.history = new ArrayList<>();
		if (history != null)
		{
			for (DayRecord r : history)
			{
				g.history.add(r.copy());
			}
		}
		return g;
	}
}
