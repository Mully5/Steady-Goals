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

import com.steadygoals.data.DataStatus;
import com.steadygoals.data.GoalStore;
import com.steadygoals.data.SaveCodec;
import com.steadygoals.model.DailyPlan;
import com.steadygoals.model.DayOrder;
import com.steadygoals.model.DayRecord;
import com.steadygoals.model.Goal;
import com.steadygoals.model.GoalDraft;
import com.steadygoals.model.GoalGroup;
import com.steadygoals.model.GoalKind;
import com.steadygoals.model.Links;
import com.steadygoals.model.ResetClock;
import com.steadygoals.model.SourceType;
import com.steadygoals.util.GoalText;
import com.steadygoals.util.KillCountParser;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.Experience;
import net.runelite.api.GameState;
import net.runelite.api.Skill;
import net.runelite.client.chat.ChatColorType;
import net.runelite.client.chat.ChatMessageBuilder;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.client.config.ConfigManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Owns the goal list for the logged-in account and keeps it up to date from game data.
 * <p>
 * Threading: every method that reads the game must be called on the client thread.
 * Methods are synchronized so the Swing panel can take a snapshot safely at any time.
 * Goals are stored per RuneScape account (RS profile), so alts keep separate lists.
 */
@Singleton
public class GoalTracker
{
	private static final Logger log = LoggerFactory.getLogger(GoalTracker.class);

	/**
	 * Keep about a year of daily history per goal.
	 */
	private static final int HISTORY_DAYS = 366;

	/**
	 * Config group and key format used by RuneLite's Chat Commands plugin to remember KC.
	 */
	static final String CHAT_COMMANDS_KC_GROUP = "killcount";

	private final Client client;
	private final ConfigManager configManager;
	private final ChatMessageManager chatMessageManager;
	private final SteadyGoalsConfig config;
	private final GoalStore store;

	private final List<Goal> goals = new ArrayList<>();

	/**
	 * Today's manual order from the up/down arrows (goal ids). Resets at local midnight.
	 */
	private DayOrder dayOrder = new DayOrder();
	private String profileKey;
	private boolean dirty;
	private boolean uiDirty;
	@Inject
	GoalTracker(Client client, ConfigManager configManager, ChatMessageManager chatMessageManager,
		SteadyGoalsConfig config, GoalStore store)
	{
		this.client = client;
		this.configManager = configManager;
		this.chatMessageManager = chatMessageManager;
		this.config = config;
		this.store = store;
	}

	// ---------------------------------------------------------------- storage (see GoalStore for the safety rules)

	/**
	 * Load the goals for the current RS profile. Safe to call when logged out (loads nothing).
	 */
	public synchronized void load()
	{
		profileKey = configManager.getRSProfileKey();
		GoalStore.Loaded loaded = store.load(profileKey, now());
		goals.clear();
		goals.addAll(loaded.goals);
		dayOrder = loaded.dayOrder;
		Links.update(goals);
		dirty = loaded.needsSave;
		uiDirty = true;
	}

	/**
	 * Write the goals back to the profile they were loaded from, if anything changed.
	 * Saving to the remembered key (not the current one) means switching accounts can
	 * never copy one account's goals onto another.
	 */
	public synchronized void save()
	{
		if (dirty && store.save(goals, dayOrder, LocalDate.now(clock).toEpochDay(), now()))
		{
			dirty = false;
		}
	}

	private long now()
	{
		return Instant.now(clock).toEpochMilli();
	}

	public synchronized DataStatus dataStatus()
	{
		return store.status();
	}

	/**
	 * True while the saved data is protected and changes won't be saved.
	 */
	public synchronized boolean isReadOnly()
	{
		return store.isReadOnly();
	}

	public synchronized void dismissWarning()
	{
		store.dismissWarning();
		uiDirty = true;
	}

	/**
	 * Read an export or backup file.
	 *
	 * @throws IllegalArgumentException with a message for the player if it can't be used
	 */
	public SaveCodec.SaveData parseImport(String text)
	{
		return store.parse(text);
	}

	public synchronized String exportJson()
	{
		return store.exportJson(goals, dayOrder, now());
	}

	/**
	 * Replace the goals with {@code data}, or add the goals that aren't already in the list.
	 * The current goals are backed up first, so this can be undone with Restore backup.
	 *
	 * @return how many goals were added
	 */
	public synchronized int importData(SaveCodec.SaveData data, boolean replace)
	{
		if (profileKey == null)
		{
			return 0;
		}
		store.backupBeforeImport(goals, dayOrder, now());
		int added = 0;
		if (replace)
		{
			goals.clear();
			goals.addAll(data.goals);
			dayOrder = data.dayOrder == null ? new DayOrder() : data.dayOrder;
			added = data.goals.size();
		}
		else
		{
			Set<String> ids = new HashSet<>();
			for (Goal g : goals)
			{
				ids.add(g.id);
			}
			for (Goal g : data.goals)
			{
				if (ids.add(g.id))
				{
					goals.add(g);
					added++;
				}
			}
			if (data.dayOrder != null)
			{
				Set<String> groupIds = new HashSet<>();
				for (GoalGroup group : dayOrder.groupList())
				{
					groupIds.add(group.id);
				}
				for (GoalGroup group : data.dayOrder.groupList())
				{
					if (groupIds.add(group.id))
					{
						dayOrder.groupList().add(group.copy());
					}
				}
			}
		}
		store.unprotect();
		changed();
		save();
		return added;
	}

	/**
	 * Drop data that couldn't be read and start with an empty list. A copy is already kept as a backup.
	 */
	public synchronized void startFresh()
	{
		if (profileKey == null)
		{
			return;
		}
		goals.clear();
		dayOrder = new DayOrder();
		store.unprotect();
		changed();
		save();
	}

	public synchronized List<GoalStore.BackupInfo> listBackups()
	{
		return store.listBackups();
	}

	/**
	 * Replace the goals with a backup. The current goals are backed up first.
	 *
	 * @throws IllegalArgumentException if the backup can't be read
	 */
	public synchronized int restoreBackup(String key)
	{
		return importData(store.readBackup(key), true);
	}

	public synchronized void unload()
	{
		save();
		goals.clear();
		profileKey = null;
		uiDirty = true;
	}

	public synchronized boolean isLoaded()
	{
		return profileKey != null;
	}

	public synchronized List<Goal> snapshot()
	{
		List<Goal> copy = new ArrayList<>(goals.size());
		for (Goal g : goals)
		{
			copy.add(g.copy());
		}
		return copy;
	}

	/**
	 * @return true if the panel needs redrawing since the last call
	 */
	public synchronized boolean consumeUiDirty()
	{
		boolean was = uiDirty;
		uiDirty = false;
		return was;
	}

	public synchronized void markUiDirty()
	{
		uiDirty = true;
	}

	/**
	 * Replaceable in tests to simulate the day changing.
	 */
	static Clock clock = Clock.systemDefaultZone();

	public static long todayFor(Goal goal)
	{
		return goal.resetClock.dayOf(Instant.now(clock), clock.getZone()).toEpochDay();
	}

	// ---------------------------------------------------------------- edits (client thread)

	public synchronized void add(GoalDraft draft)
	{
		Goal g = new Goal();
		g.name = draft.name;
		g.icon = draft.icon;
		g.tog = draft.tog;
		g.source = draft.source;
		g.sourceKey = draft.sourceKey;
		g.kind = draft.kind;
		g.resetClock = draft.resetClock;

		if (g.source == SourceType.GAME_DAILY)
		{
			// The game resets these itself, so they are always daily and follow the game clock.
			g.kind = GoalKind.DAILY;
			g.resetClock = ResetClock.GAME_RESET;
		}

		if (g.source == SourceType.SKILL_LEVEL && g.kind == GoalKind.DAILY)
		{
			// "Levels per day" does not make sense; a daily skill goal is XP per day.
			g.source = SourceType.SKILL_XP;
		}

		applyTarget(g, draft.target);
		long today = todayFor(g);
		boolean undated = g.kind == GoalKind.DEADLINE && draft.endEpochDay <= 0;
		g.startEpochDay = draft.startTomorrow && g.kind == GoalKind.DEADLINE && !undated ? today + 1 : today;
		g.dayEpochDay = today;
		g.endEpochDay = undated ? 0 : Math.max(g.startEpochDay, draft.endEpochDay);
		addNewGroups(draft);
		if (draft.groups != null)
		{
			g.groups = new ArrayList<>(draft.groups);
		}
		if (draft.requires != null && g.kind == GoalKind.DEADLINE)
		{
			g.requires = new ArrayList<>(draft.requires);
		}
		g.targetIsGain = draft.targetIsGain && g.kind == GoalKind.DEADLINE;

		Long value = readCurrent(g, draft.knownValue);
		if (value != null)
		{
			g.currentValue = value;
			g.startValue = g.source == SourceType.GAME_DAILY ? 0 : value;
			g.dayStartValue = g.startValue;
		}
		if (draft.targetIsGain && g.kind == GoalKind.DEADLINE)
		{
			if (value != null)
			{
				g.target = g.startValue + Math.max(1, draft.target);
			}
			else
			{
				g.pendingGain = Math.max(1, draft.target);
			}
		}

		goals.add(g);
		Links.update(goals);
		// Do not announce something that was already done before the goal existed.
		DailyPlan plan = DailyPlan.of(g, today);
		g.notifiedToday = plan.isDoneToday();
		g.notifiedComplete = plan.isComplete();
		changed();
		save();
	}

	/**
	 * Change a goal's name, target, end date, reset time or typed-in value.
	 * The tracked source is fixed once created; delete and re-add to change it.
	 */
	public synchronized void update(String id, GoalDraft draft)
	{
		Goal g = find(id);
		if (g == null)
		{
			return;
		}
		g.name = draft.name;
		g.icon = draft.icon;
		applyTarget(g, draft.target);
		// Use the goal's own setting: older "total KC" goals keep a total target when edited.
		if (g.targetIsGain && g.kind == GoalKind.DEADLINE)
		{
			if (g.hasValue())
			{
				g.target = g.startValue + Math.max(1, draft.target);
			}
			else
			{
				g.pendingGain = Math.max(1, draft.target);
			}
		}
		addNewGroups(draft);
		if (draft.groups != null)
		{
			g.groups = new ArrayList<>(draft.groups);
		}
		if (draft.requires != null && g.kind == GoalKind.DEADLINE && !Links.wouldLoop(goals, g.id, draft.requires))
		{
			g.requires = new ArrayList<>(draft.requires);
		}
		if (g.kind == GoalKind.DEADLINE)
		{
			long newEnd = draft.endEpochDay <= 0 ? 0 : Math.max(g.startEpochDay, draft.endEpochDay);
			if (newEnd != g.endEpochDay)
			{
				// A new or removed due date makes what's left the new goal, counted from today.
				rebuildFromToday(g, newEnd);
			}
		}
		if (g.source != SourceType.GAME_DAILY && draft.resetClock != null && draft.resetClock != g.resetClock)
		{
			g.resetClock = draft.resetClock;
			g.dayEpochDay = todayFor(g);
		}
		if (draft.knownValue != null)
		{
			setTypedValue(g, draft.knownValue);
		}
		g.notifiedComplete = g.notifiedComplete && g.isComplete();
		changed();
		save();
	}

	public synchronized void setManualValue(String id, long value)
	{
		Goal g = find(id);
		if (g != null)
		{
			rollover(g, true);
			setTypedValue(g, value);
			notifyIfNeeded(g);
			changed();
			save();
		}
	}

	public synchronized void remove(String id)
	{
		if (goals.removeIf(g -> g.id.equals(id)))
		{
			for (Goal g : goals)
			{
				g.requiredIds().remove(id);
			}
			dayOrder.ids.remove(id);
			changed();
			save();
		}
	}

	/**
	 * Mark a due-date goal complete by hand, or undo that.
	 */
	public synchronized void setComplete(String id, boolean complete)
	{
		Goal g = find(id);
		if (g == null || g.kind != GoalKind.DEADLINE || g.archived)
		{
			return;
		}
		rollover(g, client.getGameState() == GameState.LOGGED_IN);
		g.manualComplete = complete;
		if (complete)
		{
			g.notifiedComplete = true;
			g.notifiedToday = true;
		}
		changed();
		g.notifiedComplete = g.isComplete();
		save();
	}

	/**
	 * Give a goal a new due date (0 = no due date), making what's left the new goal from today.
	 * Used by Due tomorrow, Suggested extension and Rebuild.
	 */
	public synchronized void rebuild(String id, long newEnd)
	{
		Goal g = find(id);
		if (g == null || g.kind != GoalKind.DEADLINE || g.archived)
		{
			return;
		}
		rollover(g, client.getGameState() == GameState.LOGGED_IN);
		rebuildFromToday(g, newEnd);
		changed();
		save();
	}

	private void rebuildFromToday(Goal g, long newEnd)
	{
		long today = todayFor(g);
		g.startEpochDay = today;
		g.endEpochDay = newEnd <= 0 ? 0 : Math.max(today, newEnd);
		if (g.hasValue())
		{
			// Targets are totals underneath (XP, KC, points), so only the starting point moves.
			g.startValue = g.currentValue;
			g.dayStartValue = g.currentValue;
		}
		g.remindedOverdue = false;
		g.remindedDueDay = 0;
		g.notifiedToday = false;
	}

	/**
	 * Give up on an overdue goal: it moves to the Archive's Missed section.
	 */
	public synchronized void markMissed(String id)
	{
		Goal g = find(id);
		if (g != null && !g.archived && g.kind == GoalKind.DEADLINE)
		{
			recordHistory(g);
			g.archived = true;
			g.missed = true;
			g.archivedEpochDay = todayFor(g);
			changed();
			save();
		}
	}

	// ---------------------------------------------------------------- custom groups

	public synchronized List<GoalGroup> getGroups()
	{
		List<GoalGroup> copy = new ArrayList<>();
		for (GoalGroup group : dayOrder.groupList())
		{
			copy.add(group.copy());
		}
		return copy;
	}

	public synchronized void addGroup(GoalGroup group)
	{
		dayOrder.groupList().add(group.copy());
		changed();
		save();
	}

	public synchronized void renameGroup(String groupId, String name)
	{
		for (GoalGroup group : dayOrder.groupList())
		{
			if (group.id.equals(groupId))
			{
				group.name = name;
				changed();
				save();
			}
		}
	}

	/**
	 * Delete a group and the goals that are only in that group. Goals also in another group just leave it.
	 */
	public synchronized void deleteGroup(String groupId)
	{
		dayOrder.groupList().removeIf(group -> group.id.equals(groupId));
		List<String> removed = new ArrayList<>();
		for (Goal g : goals)
		{
			if (g.groupIds().remove(groupId) && g.groupIds().isEmpty())
			{
				removed.add(g.id);
			}
		}
		goals.removeIf(g -> removed.contains(g.id));
		for (Goal g : goals)
		{
			g.requiredIds().removeAll(removed);
		}
		dayOrder.ids.removeAll(removed);
		changed();
		save();
	}

	private void addNewGroups(GoalDraft draft)
	{
		if (draft.newGroups == null)
		{
			return;
		}
		for (GoalGroup group : draft.newGroups)
		{
			boolean exists = false;
			for (GoalGroup g : dayOrder.groupList())
			{
				exists |= g.id.equals(group.id);
			}
			if (!exists)
			{
				dayOrder.groupList().add(group.copy());
			}
		}
	}


	public synchronized void setFavorite(String id, boolean favorite)
	{
		Goal g = find(id);
		if (g != null && g.favorite != favorite)
		{
			g.favorite = favorite;
			changed();
			save();
		}
	}

	/**
	 * Stop a daily task from repeating (or file a finished goal) without losing its history.
	 */
	/**
	 * Daily tasks: count it as done today even if the plugin couldn't see it (or undo that). Resets tomorrow.
	 */
	public synchronized void setDoneToday(String id, boolean done)
	{
		Goal g = find(id);
		if (g == null || g.kind != GoalKind.DAILY)
		{
			return;
		}
		rollover(g, client.getGameState() == GameState.LOGGED_IN);
		g.manualDoneDay = done ? todayFor(g) : 0;
		g.notifiedToday = g.notifiedToday || done;
		changed();
		save();
	}

	public synchronized void archive(String id)
	{
		Goal g = find(id);
		if (g != null && !g.archived)
		{
			recordHistory(g);
			g.archived = true;
			g.archivedEpochDay = todayFor(g);
			changed();
			save();
		}
	}

	/**
	 * Bring a goal back from the Finished Archive. Daily tasks start repeating again from today.
	 */
	public synchronized void restore(String id)
	{
		Goal g = find(id);
		if (g == null || !g.archived)
		{
			return;
		}
		g.archived = false;
		g.missed = false;
		g.manualComplete = false;
		g.notifiedComplete = false;
		long today = todayFor(g);
		if (g.dayEpochDay != today)
		{
			g.dayEpochDay = today;
			g.notifiedToday = false;
			g.dayStartValue = g.source == SourceType.GAME_DAILY ? 0 : Math.max(0, g.currentValue);
			if (g.source == SourceType.GAME_DAILY && g.hasValue())
			{
				g.currentValue = 0;
			}
		}
		if (g.history != null)
		{
			// Avoid a duplicate entry for today if it was archived and restored on the same day.
			g.history.removeIf(r -> r.day == today);
		}
		changed();
		save();
	}

	/**
	 * RuneLite's Chat Commands plugin remembers KC from kill messages, the in-game boss kill log and
	 * the "!kc" command. When it learns a new value, use it for matching boss goals.
	 */
	public synchronized void onRememberedKc(String bossKey, int kc)
	{
		if (!config.useChatCommandsKc())
		{
			return;
		}
		String name = KillCountParser.normalise(bossKey);
		for (Goal g : goals)
		{
			if (!g.archived && g.source == SourceType.BOSS_KC && KillCountParser.normalise(g.sourceKey).equals(name))
			{
				applyRememberedKc(g, kc);
			}
		}
	}

	/**
	 * Use a KC that RuneLite remembers: the first known value for a goal, or a newer, higher one.
	 */
	private void applyRememberedKc(Goal g, int kc)
	{
		if (!g.hasValue())
		{
			rollover(g, true);
			setTypedValue(g, kc);
			changed();
		}
		else if (kc > g.currentValue)
		{
			applyValue(g, kc);
		}
	}

	/**
	 * The KC RuneLite's Chat Commands plugin remembers for a boss, or null. Safe from any thread.
	 */
	public Integer rememberedKc(String boss)
	{
		for (String key : KillCountParser.chatCommandsKeys(boss))
		{
			Integer kc = configManager.getRSProfileConfiguration(CHAT_COMMANDS_KC_GROUP, key, Integer.class);
			if (kc != null)
			{
				return kc;
			}
		}
		return null;
	}

	public synchronized String profileKey()
	{
		return profileKey;
	}

	/**
	 * Today's manual order (goal ids, top first). Empty once local midnight has passed.
	 */
	public synchronized List<String> getOrder()
	{
		return new ArrayList<>(dayOrder.ids == null ? new ArrayList<>() : dayOrder.ids);
	}

	public synchronized void setOrder(List<String> ids)
	{
		dayOrder.day = LocalDate.now(clock).toEpochDay();
		dayOrder.ids = new ArrayList<>(ids);
		changed();
		save();
	}

	/**
	 * Chat reminders the day before a goal is due and when it becomes overdue. Call when logged in.
	 */
	public synchronized void sendReminders()
	{
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}
		for (Goal g : goals)
		{
			if (g.archived || g.kind != GoalKind.DEADLINE || g.isUndated() || g.locked || g.isComplete())
			{
				continue;
			}
			long today = todayFor(g);
			long left = Math.max(0, g.target - Math.max(0, g.currentValue));
			String leftText = g.hasValue() ? ": " + GoalText.amount(g.source, left, true) + GoalText.unit(g.source) + " left" : "";
			if (today == g.endEpochDay - 1 && g.remindedDueDay != today)
			{
				g.remindedDueDay = today;
				dirty = true;
				if (config.notifyDueTomorrow())
				{
					sendChat(g.name + " is due tomorrow" + leftText + ".");
				}
			}
			else if (today > g.endEpochDay && !g.remindedOverdue)
			{
				g.remindedOverdue = true;
				dirty = true;
				if (config.notifyOverdue())
				{
					sendChat(g.name + " is overdue" + leftText + ". Right-click it for options.");
				}
			}
		}
	}


	// ---------------------------------------------------------------- game data (client thread)

	/**
	 * Re-read every automatically tracked value. Called on the first game tick after login.
	 *
	 * @param freshLogin true right after logging in, when the game has re-sent daily varbits
	 */
	public synchronized void refreshFromClient(boolean freshLogin)
	{
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}
		for (Goal g : goals)
		{
			if (g.archived)
			{
				continue;
			}
			if (freshLogin)
			{
				g.staleUntilRelog = false;
			}
			if (g.source == SourceType.BOSS_KC)
			{
				// Pick up KC RuneLite learned while this goal was waiting (e.g. from !kc or the Boss Kill Log).
				Integer kc = config.useChatCommandsKc() ? rememberedKc(g.sourceKey) : null;
				if (kc != null)
				{
					applyRememberedKc(g, kc);
				}
				continue;
			}
			Long value = readFromGame(g);
			if (value != null)
			{
				applyValue(g, value);
			}
		}
	}

	public synchronized void onSkillXp(Skill skill, int xp)
	{
		for (Goal g : goals)
		{
			if (g.archived)
			{
				continue;
			}
			if ((g.source == SourceType.SKILL_XP || g.source == SourceType.SKILL_LEVEL)
				&& skill.name().equals(g.sourceKey))
			{
				applyValue(g, xp);
			}
		}
	}

	public synchronized boolean watchesVarbit(int varbitId)
	{
		for (Goal g : goals)
		{
			if (varbitFor(g) == varbitId)
			{
				return true;
			}
		}
		return false;
	}

	public synchronized boolean watchesVarp(int varpId)
	{
		for (Goal g : goals)
		{
			if (g.archived)
			{
				continue;
			}
			if (varpFor(g) == varpId)
			{
				return true;
			}
		}
		return false;
	}

	public synchronized void onVarpChanged(int varpId, int value)
	{
		for (Goal g : goals)
		{
			if (varpFor(g) == varpId)
			{
				applyValue(g, value);
			}
		}
	}

	public synchronized void onVarbitChanged(int varbitId, int value)
	{
		for (Goal g : goals)
		{
			if (g.archived)
			{
				continue;
			}
			if (varbitFor(g) != varbitId)
			{
				continue;
			}
			if (g.source == SourceType.GAME_DAILY)
			{
				// A real change from the server, so the value is current again.
				g.staleUntilRelog = false;
				GameDaily daily = GameDaily.fromName(g.sourceKey);
				applyValue(g, daily != null && daily.isDone(value) ? 1 : 0);
			}
			else
			{
				applyValue(g, value);
			}
		}
	}

	public synchronized void onKillCount(String boss, int kc)
	{
		String name = KillCountParser.normalise(boss);
		for (Goal g : goals)
		{
			if (g.archived)
			{
				continue;
			}
			if (g.source != SourceType.BOSS_KC || !KillCountParser.normalise(g.sourceKey).equals(name))
			{
				continue;
			}
			if (!g.hasValue())
			{
				// First KC we have seen: count the kill that produced this message.
				rollover(g, true);
				g.currentValue = kc - 1;
				g.dayStartValue = kc - 1;
				if (g.startEpochDay == g.dayEpochDay)
				{
					g.startValue = kc - 1;
				}
				resolvePendingGain(g);
			}
			applyValue(g, kc);
		}
	}

	/**
	 * Move goals onto a new day when their reset time has passed. Called every minute.
	 */
	public synchronized void rolloverAll()
	{
		boolean loggedIn = client.getGameState() == GameState.LOGGED_IN;
		for (Goal g : goals)
		{
			if (!g.archived)
			{
				rollover(g, loggedIn);
			}
		}
	}

	// ---------------------------------------------------------------- internals

	private void rollover(Goal g, boolean loggedIn)
	{
		long today = todayFor(g);
		if (g.dayEpochDay == today)
		{
			return;
		}
		recordHistory(g);
		if (g.isComplete())
		{
			// Finished on an earlier day: move it to the Finished Archive.
			g.archived = true;
			g.archivedEpochDay = g.dayEpochDay;
			changed();
			return;
		}
		boolean starting = g.kind == GoalKind.DEADLINE && g.dayEpochDay < g.startEpochDay && today >= g.startEpochDay;
		g.dayEpochDay = today;
		g.notifiedToday = false;
		if (starting && g.hasValue())
		{
			// A "start tomorrow" goal begins now: count from today's value.
			if (g.targetIsGain)
			{
				g.target = g.currentValue + (g.target - g.startValue);
			}
			g.startValue = g.currentValue;
		}
		if (g.source == SourceType.GAME_DAILY)
		{
			g.dayStartValue = 0;
			if (g.hasValue())
			{
				g.currentValue = 0;
			}
			// The game only clears these varbits on the next login.
			g.staleUntilRelog = loggedIn;
		}
		else if (g.hasValue())
		{
			g.dayStartValue = g.currentValue;
		}
		changed();
	}

	/**
	 * Store how the day that is ending went, for the history chart.
	 */
	private void recordHistory(Goal g)
	{
		boolean markedDone = g.manualDoneDay != 0 && g.manualDoneDay == g.dayEpochDay;
		if ((!g.hasValue() && !markedDone) || g.dayEpochDay <= 0)
		{
			return;
		}
		if (g.history == null)
		{
			g.history = new ArrayList<>();
		}
		DailyPlan plan = DailyPlan.of(g, g.dayEpochDay);
		g.history.add(new DayRecord(g.dayEpochDay, plan.getTodayProgress(), plan.getDoneTarget(), plan.isDoneToday()));
		long oldest = g.dayEpochDay - HISTORY_DAYS;
		g.history.removeIf(r -> r.day <= oldest);
	}

	private void applyValue(Goal g, long value)
	{
		rollover(g, true);
		if (g.source == SourceType.GAME_DAILY && g.staleUntilRelog)
		{
			return;
		}

		boolean firstRead = !g.hasValue();
		if (firstRead)
		{
			g.dayStartValue = g.source == SourceType.GAME_DAILY ? 0 : value;
			if (g.startEpochDay == g.dayEpochDay && g.source != SourceType.GAME_DAILY)
			{
				g.startValue = value;
			}
			resolvePendingGain(g);
		}
		if (g.currentValue == value)
		{
			return;
		}
		g.currentValue = value;
		if (value < g.dayStartValue)
		{
			// e.g. Tithe Farm points spent: count today's gains from the new balance.
			g.dayStartValue = value;
		}
		changed();

		if (firstRead)
		{
			DailyPlan plan = DailyPlan.of(g, g.dayEpochDay);
			g.notifiedToday = plan.isDoneToday();
			g.notifiedComplete = plan.isComplete();
		}
		else
		{
			notifyIfNeeded(g);
		}
	}

	/**
	 * A "gain" goal created before its starting value was known: now that it is, fix the target.
	 */
	private static void resolvePendingGain(Goal g)
	{
		if (g.pendingGain > 0)
		{
			g.target = g.startValue + g.pendingGain;
			g.pendingGain = 0;
		}
	}

	private void setTypedValue(Goal g, long value)
	{
		if (!g.hasValue())
		{
			g.dayStartValue = value;
			if (g.startEpochDay == g.dayEpochDay)
			{
				g.startValue = value;
			}
			resolvePendingGain(g);
		}
		g.currentValue = value;
		g.dayStartValue = Math.min(g.dayStartValue, value);
	}

	private void notifyIfNeeded(Goal g)
	{
		if (g.locked)
		{
			return;
		}
		DailyPlan plan = DailyPlan.of(g, g.dayEpochDay);
		if (plan.isComplete())
		{
			if (!g.notifiedComplete)
			{
				g.notifiedComplete = true;
				g.notifiedToday = true;
				if (config.notifyComplete())
				{
					sendChat("Goal complete: " + g.name + "!");
				}
			}
			return;
		}
		if (plan.isDoneToday() && !g.notifiedToday)
		{
			g.notifiedToday = true;
			if (config.notifyDoneToday())
			{
				sendChat(g.name + " is done for today.");
			}
		}
	}

	private void sendChat(String text)
	{
		String message = new ChatMessageBuilder()
			.append(ChatColorType.HIGHLIGHT)
			.append("Steady Goals: ")
			.append(ChatColorType.NORMAL)
			.append(text)
			.build();
		chatMessageManager.queue(QueuedMessage.builder()
			.type(ChatMessageType.CONSOLE)
			.runeLiteFormattedMessage(message)
			.build());
	}

	private void applyTarget(Goal g, long target)
	{
		if (g.source == SourceType.GAME_DAILY || g.source == SourceType.COMPLETION)
		{
			g.target = 1;
		}
		else if (g.source == SourceType.SKILL_LEVEL && g.kind == GoalKind.DEADLINE)
		{
			int level = (int) Math.max(2, Math.min(Experience.MAX_REAL_LEVEL, target));
			g.targetLevel = level;
			g.target = Experience.getXpForLevel(level);
		}
		else
		{
			g.target = Math.max(1, target);
		}
	}

	/**
	 * Starting value for a new goal: typed value first, then the game, then Chat Commands' remembered KC.
	 */
	private Long readCurrent(Goal g, Long typed)
	{
		if (typed != null)
		{
			return typed;
		}
		if (g.source == SourceType.BOSS_KC)
		{
			if (!config.useChatCommandsKc())
			{
				return null;
			}
			Integer kc = rememberedKc(g.sourceKey);
			return kc == null ? null : (long) kc;
		}
		if (g.source == SourceType.MANUAL)
		{
			return 0L;
		}
		return client.getGameState() == GameState.LOGGED_IN ? readFromGame(g) : null;
	}

	private Long readFromGame(Goal g)
	{
		switch (g.source)
		{
			case SKILL_XP:
			case SKILL_LEVEL:
			{
				Skill skill = skillOf(g);
				if (skill == null)
				{
					return null;
				}
				// Hitpoints never has 0 XP on a real account, so 0 means stats have not arrived yet.
				if (client.getSkillExperience(Skill.HITPOINTS) == 0)
				{
					return null;
				}
				return (long) client.getSkillExperience(skill);
			}
			case POINTS:
			{
				PointSystem points = PointSystem.fromName(g.sourceKey);
				if (points == null)
				{
					return null;
				}
				return (long) (points.isVarp() ? client.getVarpValue(points.getId()) : client.getVarbitValue(points.getId()));
			}
			case GAME_DAILY:
			{
				GameDaily daily = GameDaily.fromName(g.sourceKey);
				if (daily == null)
				{
					return null;
				}
				return daily.isDone(client.getVarbitValue(daily.getVarbitId())) ? 1L : 0L;
			}
			default:
				return null;
		}
	}

	private static int varpFor(Goal g)
	{
		if (g.source == SourceType.POINTS)
		{
			PointSystem points = PointSystem.fromName(g.sourceKey);
			return points != null && points.isVarp() ? points.getId() : -1;
		}
		return -1;
	}

	private static int varbitFor(Goal g)
	{
		if (g.source == SourceType.POINTS)
		{
			PointSystem points = PointSystem.fromName(g.sourceKey);
			return points != null && !points.isVarp() ? points.getId() : -1;
		}
		if (g.source == SourceType.GAME_DAILY)
		{
			GameDaily daily = GameDaily.fromName(g.sourceKey);
			return daily == null ? -1 : daily.getVarbitId();
		}
		return -1;
	}

	private static Skill skillOf(Goal g)
	{
		try
		{
			return Skill.valueOf(g.sourceKey);
		}
		catch (IllegalArgumentException e)
		{
			return null;
		}
	}

	private Goal find(String id)
	{
		for (Goal g : goals)
		{
			if (g.id.equals(id))
			{
				return g;
			}
		}
		return null;
	}

	private void changed()
	{
		dirty = true;
		uiDirty = true;
		relink();
	}

	/**
	 * Recompute locks and completion goals after any change. Locked goals make no progress: their starting point
	 * follows the current value, so a "+500k XP" goal counts from the day it unlocks.
	 */
	private void relink()
	{
		Links.update(goals);
		for (Goal g : goals)
		{
			if (g.archived)
			{
				continue;
			}
			if (g.locked && g.kind == GoalKind.DEADLINE && g.hasValue())
			{
				long today = todayFor(g);
				if (g.startValue != g.currentValue || g.startEpochDay != today || g.dayStartValue != g.currentValue)
				{
					if (g.targetIsGain)
					{
						g.target = g.currentValue + Math.max(1, g.target - g.startValue);
					}
					g.startValue = g.currentValue;
					g.dayStartValue = g.currentValue;
					g.startEpochDay = today;
				}
			}
			if (g.source == SourceType.COMPLETION)
			{
				if (g.isComplete() && !g.notifiedComplete)
				{
					g.notifiedComplete = true;
					g.notifiedToday = true;
					if (config.notifyComplete())
					{
						sendChat("Goal complete: " + g.name + "!");
					}
				}
				else if (!g.isComplete())
				{
					g.notifiedComplete = false;
				}
			}
		}
	}


	/**
	 * Saved form of today's manual order.
	 */
}
