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
import com.steadygoals.model.Overdue;
import com.steadygoals.model.ResetClock;
import com.steadygoals.model.RunType;
import com.steadygoals.model.SourceType;
import com.steadygoals.overlay.PopupOverlay;
import com.steadygoals.quest.QuestData;
import com.steadygoals.quest.QuestPlanner;
import com.steadygoals.quest.QuestStates;
import com.steadygoals.ui.GoalIcons;
import com.steadygoals.util.CombatLevels;
import com.steadygoals.util.GoalText;
import com.steadygoals.util.KillCountParser;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.Experience;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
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
	 * Contract checks closer together than this are one visit and count once.
	 */
	static final long CONTRACT_CHECK_GAP = 10 * 60_000L;

	/**
	 * Config group and key format used by RuneLite's Chat Commands plugin to remember KC.
	 */
	static final String CHAT_COMMANDS_KC_GROUP = "killcount";

	/**
	 * Map regions of the Kingdom of Miscellania, where the game sends the current approval.
	 */
	private static final int[] KINGDOM_REGIONS = {10044, 10300};

	private final Client client;
	private final ConfigManager configManager;
	private final ChatMessageManager chatMessageManager;
	private final SteadyGoalsConfig config;
	private final GoalStore store;

	private final List<Goal> goals = new ArrayList<>();

	/**
	 * Pop-ups waiting to be shown (v1.4), taken by the plugin each tick.
	 */
	private final List<PopupOverlay.Popup> popups = new ArrayList<>();
	/**
	 * Ids of goals whose amount went up from the game since the last call (for the progress bars, 1.4.3).
	 */
	private final Set<String> progressed = new LinkedHashSet<>();

	/**
	 * The hand-arranged order of tasks and the custom groups.
	 */
	private DayOrder dayOrder = new DayOrder();
	private String profileKey;
	private boolean dirty;
	private boolean uiDirty;
	/**
	 * Goes up when an account's goals load and after the login check, so the panel doesn't celebrate tasks that
	 * were already done.
	 */
	private volatile Set<String> finishedQuests = Collections.emptySet();
	private int generation;

	/**
	 * B16: RuneLite only writes settings to disk every few minutes and when it closes normally, so a crash or a
	 * forced stop lost new goals. After your own changes (and at logout) the settings are written right away,
	 * at most every 10 seconds, off the client thread. Null in tests.
	 */
	@Inject
	private ScheduledExecutorService executor;
	private long lastFlush;
	private boolean flushPending;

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
		popups.clear();
		progressed.clear();
		GoalStore.Loaded loaded = store.load(profileKey, now());
		goals.clear();
		goals.addAll(loaded.goals);
		dayOrder = loaded.dayOrder;
		Links.update(goals);
		dirty = loaded.needsSave;
		uiDirty = true;
		generation++;
	}

	/**
	 * Quests, miniquests and diary tiers this account has finished (empty when logged out or not read yet).
	 * Used to hide them from the add-goal lists.
	 */
	public Set<String> finishedQuestKeys()
	{
		return finishedQuests;
	}

	/**
	 * Re-read which quests, miniquests and diary tiers are finished. Client thread only.
	 */
	private void refreshFinishedQuests()
	{
		Set<String> finished = new HashSet<>();
		for (QuestData.Entry e : QuestData.all())
		{
			if (QuestStates.read(client, e) == QuestStates.FINISHED)
			{
				finished.add(e.key);
			}
		}
		finishedQuests = Collections.unmodifiableSet(finished);
	}

	/**
	 * The account the notes belong to (S31), or null when logged out.
	 */
	public synchronized String notesAccount()
	{
		return profileKey;
	}

	public synchronized String notes()
	{
		return profileKey == null ? "" : store.loadNotes();
	}

	/**
	 * Save the Notes tab's text, only if it was typed for the account that is loaded now.
	 */
	public synchronized void setNotes(String account, String text)
	{
		if (profileKey == null || !profileKey.equals(account))
		{
			return;
		}
		store.saveNotes(text);
		flushToDisk();
	}

	public synchronized int generation()
	{
		return generation;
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
		saveChange();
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
		saveChange();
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

	/**
	 * Pop-ups for goals done for today or complete since the last call.
	 */
	public synchronized List<PopupOverlay.Popup> takePopups()
	{
		if (popups.isEmpty())
		{
			return Collections.emptyList();
		}
		List<PopupOverlay.Popup> out = new ArrayList<>(popups);
		popups.clear();
		return out;
	}

	/**
	 * Goals whose amount went up from the game since the last call, oldest first.
	 */
	public synchronized List<String> takeProgressed()
	{
		if (progressed.isEmpty())
		{
			return Collections.emptyList();
		}
		List<String> out = new ArrayList<>(progressed);
		progressed.clear();
		return out;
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

		if (g.source.isOneTimeOnly())
		{
			g.kind = GoalKind.DEADLINE;
		}

		if (g.source.isDailyOnly())
		{
			// Farming runs and contract checks are daily tasks (1.5.1).
			g.kind = GoalKind.DAILY;
		}
		applyRunSettings(g, draft);
		g.togPass = draft.tog ? draft.togPass : null;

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
		applyGroups(g, draft);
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
		if (g.targetIsGain)
		{
			applyGain(g, draft.target);
		}

		goals.add(g);
		if (g.source.isQuestLike() && draft.addRequirements)
		{
			if (loggedIn())
			{
				addRequirements(g);
			}
			else
			{
				// Can't see what's already done while logged out: add them at the next login.
				g.pendingRequirements = true;
			}
		}
		Links.update(goals);
		// Do not announce something that was already done before the goal existed.
		DailyPlan plan = DailyPlan.of(g, today);
		g.notifiedToday = plan.isDoneToday();
		g.notifiedComplete = plan.isComplete();
		saveChange();
	}

	/**
	 * Add a quest or diary goal's missing requirements as goals (logged in, client thread).
	 */
	private void addRequirements(Goal top)
	{
		top.pendingRequirements = false;
		Map<String, Integer> states = new HashMap<>();
		QuestPlanner.Facts facts = new QuestPlanner.Facts()
		{
			@Override
			public int realLevel(Skill skill)
			{
				return client.getRealSkillLevel(skill);
			}

			@Override
			public int questState(QuestData.Entry entry)
			{
				return states.computeIfAbsent(entry.key, k -> QuestStates.read(client, entry));
			}

			@Override
			public int questPoints()
			{
				return client.getVarpValue(VarPlayerID.QP);
			}

			@Override
			public int combatLevel()
			{
				Player player = client.getLocalPlayer();
				return player == null ? 0 : player.getCombatLevel();
			}
		};
		new QuestPlanner(goals, dayOrder.groupList(), facts, g -> initAdded(g, top)).plan(top);
	}

	/**
	 * Set up a goal the planner made: no due date, same day reset as the goal it was added for.
	 */
	private void initAdded(Goal g, Goal top)
	{
		g.resetClock = top.resetClock;
		long today = todayFor(g);
		g.startEpochDay = today;
		g.dayEpochDay = today;
		g.endEpochDay = 0;
		Long value = readCurrent(g, null);
		if (value != null)
		{
			g.currentValue = value;
			g.startValue = value;
			g.dayStartValue = value;
		}
		DailyPlan plan = DailyPlan.of(g, today);
		g.notifiedToday = plan.isDoneToday();
		g.notifiedComplete = plan.isComplete();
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
		applyRunSettings(g, draft);
		// Use the goal's own setting: older "total KC" goals keep a total target when edited.
		if (g.targetIsGain && g.kind == GoalKind.DEADLINE)
		{
			applyGain(g, draft.target);
		}
		applyGroups(g, draft);
		if (draft.requires != null && g.kind == GoalKind.DEADLINE && !Links.wouldLoop(goals, g.id, draft.requires))
		{
			g.requires = new ArrayList<>(draft.requires);
		}
		if (g.kind == GoalKind.DEADLINE)
		{
			long newEnd = draft.endEpochDay <= 0 ? 0 : Math.max(g.startEpochDay, draft.endEpochDay);
			if (Boolean.FALSE.equals(draft.keepProgress))
			{
				// "Reset goal" (1.4.3): start again from today with the new amount, e.g. 0 / 200k.
				rebuildFromToday(g, newEnd);
				if (g.targetIsGain && g.hasValue())
				{
					applyGain(g, draft.target);
				}
			}
			else if (Boolean.TRUE.equals(draft.keepProgress))
			{
				// "Change goal amount" (1.4.3): keep the start and the progress, only the amount and due date change.
				g.endEpochDay = newEnd;
				g.remindedOverdue = false;
				g.remindedDueDay = 0;
			}
			else if (newEnd != g.endEpochDay)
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
		saveChange();
	}

	public synchronized void setManualValue(String id, long value)
	{
		Goal g = find(id);
		if (g != null)
		{
			rollover(g, true);
			setTypedValue(g, value);
			notifyIfNeeded(g);
			saveChange();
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
			saveChange();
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
		rollover(g, loggedIn());
		boolean wasComplete = g.isComplete();
		g.manualComplete = complete;
		if (complete)
		{
			if (!wasComplete && config.popups().complete())
			{
				popups.add(new PopupOverlay.Popup(GoalIcons.iconFor(g), g.name, true));
			}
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
		rollover(g, loggedIn());
		rebuildFromToday(g, newEnd);
		saveChange();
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
			moveToArchive(g, true);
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
		saveChange();
	}

	public synchronized void renameGroup(String groupId, String name)
	{
		for (GoalGroup group : dayOrder.groupList())
		{
			if (group.id.equals(groupId))
			{
				group.name = name;
				saveChange();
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
		saveChange();
	}

	/**
	 * Put the goal in the groups picked in the form, creating any new ones.
	 */
	private void applyGroups(Goal goal, GoalDraft draft)
	{
		if (draft.newGroups != null)
		{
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
		if (draft.groups != null)
		{
			goal.groups = new ArrayList<>(draft.groups);
		}
	}

	public synchronized void setFavorite(String id, boolean favorite)
	{
		Goal g = find(id);
		if (g != null && g.favorite != favorite)
		{
			g.favorite = favorite;
			saveChange();
		}
	}

	/**
	 * The card's own overlay choices (v1.4): show (null = follow the setting) and keep once done.
	 */
	public synchronized void setOverlay(String id, Boolean show, boolean keepDone)
	{
		Goal g = find(id);
		if (g != null)
		{
			g.overlayShow = show;
			g.overlayKeepDone = keepDone;
			saveChange();
		}
	}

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
		rollover(g, loggedIn());
		g.manualDoneDay = done ? todayFor(g) : 0;
		if (done && !g.notifiedToday && config.popups().doneToday())
		{
			popups.add(new PopupOverlay.Popup(GoalIcons.iconFor(g), g.name, false));
		}
		g.notifiedToday = g.notifiedToday || done;
		saveChange();
	}

	/**
	 * Stop a daily task from repeating (or file a finished goal) without losing its history.
	 */
	public synchronized void archive(String id)
	{
		Goal g = find(id);
		if (g != null && !g.archived)
		{
			moveToArchive(g, false);
		}
	}

	private void moveToArchive(Goal g, boolean missed)
	{
		recordHistory(g);
		g.archived = true;
		g.missed = missed;
		g.archivedEpochDay = todayFor(g);
		saveChange();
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
		boolean wasMissed = g.missed && g.kind == GoalKind.DEADLINE;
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
		if (wasMissed)
		{
			// Try again: same length and amount as before, starting today.
			Overdue.restartMissed(g, today);
		}
		saveChange();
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
	 * A collection log page showed a KC (e.g. "Wintertodt kills: 12"): use it for matching boss goals (S33).
	 */
	public synchronized void onCollectionLogKc(String title, int kc)
	{
		onKnownKc(title, kc);
	}

	/**
	 * A KC the game told us without a kill just happening (collection log page, or a game value such as
	 * Doom of Mokhaiotl's, S56b): use it for matching boss goals, never lowering what they already have.
	 */
	public synchronized void onKnownKc(String boss, int kc)
	{
		String name = KillCountParser.normalise(boss);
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
	 * The hand-arranged order of tasks (goal ids, top first).
	 */
	public synchronized List<String> getOrder()
	{
		return new ArrayList<>(dayOrder.ids == null ? new ArrayList<>() : dayOrder.ids);
	}

	public synchronized void setOrder(List<String> ids)
	{
		dayOrder.day = LocalDate.now(clock).toEpochDay();
		dayOrder.ids = new ArrayList<>(ids);
		saveChange();
	}

	/**
	 * Chat reminders the day before a goal is due and when it becomes overdue. Call when logged in.
	 */
	public synchronized void sendReminders()
	{
		if (!loggedIn())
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
		if (!loggedIn())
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
			if (isKingdom(g))
			{
				applyValue(g, kingdomDone(g, client.getVarbitValue(VarbitID.MISC_APPROVAL)) ? 1 : 0);
				continue;
			}
			Long value = GameValues.read(client, g);
			if (value == null)
			{
				continue;
			}
			if (freshLogin && g.source == SourceType.GAME_DAILY && value == 0 && g.currentValue > 0
				&& g.dayEpochDay == todayFor(g))
			{
				// Right after login the game may not have sent this task's varbit yet. Keep today's "done" until a
				// real change arrives, so done tasks don't flicker back to not done.
				continue;
			}
			applyValue(g, value);
		}
		boolean added = false;
		for (Goal g : new ArrayList<>(goals))
		{
			if (!g.archived && g.pendingRequirements)
			{
				addRequirements(g);
				added = true;
			}
		}
		if (added)
		{
			saveChange();
		}
		if (freshLogin)
		{
			generation++;
			uiDirty = true;
		}
	}

	/**
	 * Re-read quest, diary, quest point and combat level goals (polled: the game has no single event for these).
	 * Call on a game tick or from the minute timer, not from inside another event.
	 */
	public synchronized void refreshQuests()
	{
		if (!loggedIn())
		{
			finishedQuests = Collections.emptySet();
			return;
		}
		refreshFinishedQuests();
		QuestData.Entry royalTrouble = QuestData.get("ROYAL_TROUBLE");
		for (Goal g : goals)
		{
			if (g.archived)
			{
				continue;
			}
			if (isKingdom(g) && royalTrouble != null)
			{
				boolean done = QuestStates.read(client, royalTrouble) == QuestStates.FINISHED;
				if (g.royalTrouble != done)
				{
					g.royalTrouble = done;
					changed();
				}
				continue;
			}
			if (g.source.isQuestLike() || g.source == SourceType.QUEST_POINTS || g.source == SourceType.COMBAT_LEVEL)
			{
				Long value = GameValues.read(client, g);
				if (value != null)
				{
					applyValue(g, value);
				}
				if (g.source == SourceType.COMBAT_LEVEL)
				{
					updateCombatHint(g);
				}
			}
		}
	}

	/**
	 * Which single skill raises would reach a combat level goal, from the real (unboosted) levels.
	 */
	private void updateCombatHint(Goal g)
	{
		String hint = CombatLevels.needed((int) g.target,
			client.getRealSkillLevel(Skill.ATTACK), client.getRealSkillLevel(Skill.STRENGTH),
			client.getRealSkillLevel(Skill.DEFENCE), client.getRealSkillLevel(Skill.HITPOINTS),
			client.getRealSkillLevel(Skill.PRAYER), client.getRealSkillLevel(Skill.RANGED),
			client.getRealSkillLevel(Skill.MAGIC));
		if (!hint.equals(g.combatHint))
		{
			g.combatHint = hint;
			markUiDirty();
		}
	}

	private static boolean isKingdom(Goal g)
	{
		return g.source == SourceType.GAME_DAILY && GameDaily.KINGDOM_APPROVAL.name().equals(g.sourceKey);
	}

	/**
	 * Miscellania approval only updates while you're in the kingdom, so the plugin remembers the value and the game
	 * day it last changed. It counts as done only if it reached 100% today; on other days the card shows an estimate.
	 */
	private boolean kingdomDone(Goal g, int raw)
	{
		long today = todayFor(g);
		boolean inKingdom = inKingdom();
		if (raw > 0 && (raw != g.seenValue || (inKingdom && g.seenEpochDay != today)))
		{
			// Outside the kingdom the first value seen is from an unknown day.
			boolean known = inKingdom || g.seenValue > 0;
			g.seenValue = raw;
			g.seenEpochDay = known ? today : 0;
			changed();
		}
		return GameDaily.KINGDOM_APPROVAL.isDone(g.seenValue) && g.seenEpochDay == today;
	}

	/**
	 * B14: standing in the kingdom confirms today's approval even when it hasn't changed (already 100% on arrival),
	 * since no varbit change is sent then. Called every minute.
	 */
	public synchronized void checkKingdom()
	{
		if (!loggedIn() || !inKingdom())
		{
			return;
		}
		int raw = client.getVarbitValue(VarbitID.MISC_APPROVAL);
		for (Goal g : goals)
		{
			if (!g.archived && isKingdom(g) && g.seenEpochDay != todayFor(g))
			{
				applyValue(g, kingdomDone(g, raw) ? 1 : 0);
			}
		}
	}

	private boolean inKingdom()
	{
		Player player = client.getLocalPlayer();
		if (player == null || player.getWorldLocation() == null)
		{
			return false;
		}
		int region = player.getWorldLocation().getRegionID();
		for (int r : KINGDOM_REGIONS)
		{
			if (r == region)
			{
				return true;
			}
		}
		return false;
	}

	public synchronized void onSkillXp(Skill skill, int xp)
	{
		for (Goal g : goals)
		{
			if (g.archived)
			{
				continue;
			}
			if (g.tog && g.source == SourceType.SKILL_XP && skill.name().equals(g.togPass) && !g.isComplete()
				&& xp + 1L > g.target)
			{
				// S50: the ToG skill gained XP, so this task needs more to still pass it (one XP more than it has).
				g.target = xp + 1L;
				changed();
			}
			if ((g.source == SourceType.SKILL_XP || g.source == SourceType.SKILL_LEVEL)
				&& skill.name().equals(g.sourceKey))
			{
				applyValue(g, xp);
			}
			else if (g.source == SourceType.COMBAT_LEVEL)
			{
				Long level = GameValues.read(client, g);
				if (level != null)
				{
					applyValue(g, level);
				}
				updateCombatHint(g);
			}
		}
	}

	public synchronized boolean watchesVarbit(int varbitId)
	{
		for (Goal g : goals)
		{
			if (!g.archived && GameValues.varbitFor(g) == varbitId)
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
			if (!g.archived && GameValues.varpFor(g) == varpId)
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
			if (!g.archived && GameValues.varpFor(g) == varpId)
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
			if (GameValues.varbitFor(g) != varbitId)
			{
				continue;
			}
			if (isKingdom(g))
			{
				g.staleUntilRelog = false;
				applyValue(g, kingdomDone(g, value) ? 1 : 0);
			}
			else if (g.source == SourceType.GAME_DAILY)
			{
				// A real change from the server, so the value is current again.
				g.staleUntilRelog = false;
				GameDaily daily = GameDaily.fromName(g.sourceKey);
				applyValue(g, daily != null && daily.isDone(value) ? 1 : 0);
			}
			else if (g.source.isQuestLike())
			{
				QuestData.Entry entry = QuestData.get(g.sourceKey);
				if (entry != null)
				{
					applyValue(g, QuestStates.fromVarbit(entry, value));
				}
			}
			else
			{
				applyValue(g, value);
			}
		}
	}

	/**
	 * Patches per run and the Farming Guild tick box (FARMING_RUN only). A run already in progress is
	 * judged by the new size from its next patch; runs finished today stay counted.
	 */
	private static void applyRunSettings(Goal g, GoalDraft draft)
	{
		if (g.source != SourceType.FARMING_RUN)
		{
			return;
		}
		RunType type = RunType.fromName(g.sourceKey);
		int max = type == null ? 20 : type.maxSize();
		int size = draft.runSize > 0 ? draft.runSize : type == null ? 1 : type.defaultSize();
		g.runSize = Math.max(1, Math.min(max, size));
		g.runCountGuild = draft.runCountGuild && type != RunType.BIRD_HOUSE;
	}

	/**
	 * A farming patch or bird house was planted (FarmingRuns). At least X different patches make a run; planting a
	 * patch already in the run in progress starts a new run (the unfinished one isn't counted). Once a run is
	 * counted, more different patches join it until its crops are grown or a patch repeats.
	 */
	public synchronized void onPatchPlanted(RunType type, String key, boolean inGuild, long readyAt)
	{
		for (Goal g : goals)
		{
			if (g.archived || g.source != SourceType.FARMING_RUN || !type.name().equals(g.sourceKey))
			{
				continue;
			}
			if (inGuild && !g.runCountGuild)
			{
				continue;
			}
			rollover(g, true);
			List<String> run = g.runPatchKeys();
			List<String> done = g.runDoneKeys();
			if (run.isEmpty() && !done.isEmpty() && !done.contains(key) && now() < g.runReadyAt)
			{
				// S55: the run size is a minimum. Another patch while the finished run's crops are still growing is
				// part of that run, not the start of the next one.
				done.add(key);
				g.runReadyAt = Math.max(g.runReadyAt, readyAt);
				changed();
				continue;
			}
			done.clear();
			if (run.contains(key))
			{
				run.clear();
				g.runPartReadyAt = 0;
			}
			run.add(key);
			g.runPartReadyAt = Math.max(g.runPartReadyAt, readyAt);
			if (run.size() >= Math.max(1, g.runSize))
			{
				done.addAll(run);
				run.clear();
				g.runReadyAt = g.runPartReadyAt;
				g.runPartReadyAt = 0;
				applyValue(g, Math.max(0, g.currentValue) + 1);
			}
			changed();
		}
	}

	/**
	 * The farming contract plant was checked, inspected, cleared or (re)planted. Checks within
	 * CONTRACT_CHECK_GAP of the last one are the same visit and count once.
	 *
	 * @param readyAt    when the contract plant will be ready again, or 0 if unknown from this event
	 * @param growMillis how long the contract crop takes to grow
	 */
	public synchronized void onContractCheck(long readyAt, long growMillis)
	{
		long now = now();
		for (Goal g : goals)
		{
			if (g.archived || g.source != SourceType.FARMING_CONTRACT)
			{
				continue;
			}
			if (readyAt > 0)
			{
				g.contractReadyAt = readyAt;
				g.contractGrowMillis = growMillis;
			}
			rollover(g, true);
			if (g.contractLastCheck > 0 && now - g.contractLastCheck < CONTRACT_CHECK_GAP)
			{
				changed();
				continue;
			}
			g.contractLastCheck = now;
			applyValue(g, Math.max(0, g.currentValue) + 1);
			updateContractCap(g);
			changed();
		}
	}

	/**
	 * Every minute: announce runs that just became ready, and cap contract days that can't reach their target.
	 */
	public synchronized void checkRuns()
	{
		long now = now();
		for (Goal g : goals)
		{
			if (g.archived)
			{
				continue;
			}
			if (g.source == SourceType.FARMING_RUN && g.runReady(now) && g.runReadyNotified != g.runReadyAt)
			{
				g.runReadyNotified = g.runReadyAt;
				dirty = true;
				uiDirty = true;
				DailyPlan plan = DailyPlan.of(g, todayFor(g));
				if (plan.isDoneToday() || !loggedIn())
				{
					continue;
				}
				if (config.notifyRunReady())
				{
					sendChat(g.name + " is ready: your crops are grown.");
				}
				if (config.runReadyPopup())
				{
					popups.add(PopupOverlay.Popup.runReady(GoalIcons.iconFor(g), g.name));
				}
			}
			if (g.source == SourceType.FARMING_RUN && (g.runReadyAt > now || !g.runPatchKeys().isEmpty()))
			{
				// "Next run ready in 52 min" counts down on the card.
				uiDirty = true;
			}
			if (g.source == SourceType.FARMING_CONTRACT)
			{
				if (g.contractReadyAt > now)
				{
					uiDirty = true;
				}
				long cap = g.capTarget;
				long day = g.capEpochDay;
				updateContractCap(g);
				if (cap != g.capTarget || day != g.capEpochDay)
				{
					dirty = true;
					uiDirty = true;
				}
			}
		}
	}

	/**
	 * How many contract checks today can still have: the plant can only be ready so often before the reset.
	 */
	private void updateContractCap(Goal g)
	{
		long today = todayFor(g);
		if (g.contractReadyAt <= 0)
		{
			g.capEpochDay = 0;
			return;
		}
		long now = now();
		long progress = g.dayEpochDay == today ? g.todayProgress() : 0;
		long reset = g.resetClock.nextReset(Instant.ofEpochMilli(now), clock.getZone()).toEpochMilli();
		long grow = Math.max(60_000L, g.contractGrowMillis);
		long possible = 0;
		if (g.contractReadyAt < reset)
		{
			possible = 1 + (reset - Math.max(now, g.contractReadyAt)) / grow;
		}
		g.capEpochDay = today;
		g.capTarget = Math.min(g.target, progress + possible);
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
		boolean loggedIn = loggedIn();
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
		if (!firstRead && value > g.currentValue && g.source.countsUp())
		{
			progressed.remove(g.id);
			progressed.add(g.id);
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
	private static void applyGain(Goal g, long gain)
	{
		if (g.hasValue())
		{
			g.target = g.startValue + Math.max(1, gain);
		}
		else
		{
			// The starting value isn't known yet: set the target once it is.
			g.pendingGain = Math.max(1, gain);
		}
	}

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
			announceComplete(g);
			return;
		}
		if (plan.isDoneToday() && !g.notifiedToday)
		{
			g.notifiedToday = true;
			if (config.notifyDoneToday())
			{
				sendChat(g.name + " is done for today.");
			}
			if (config.popups().doneToday())
			{
				popups.add(new PopupOverlay.Popup(GoalIcons.iconFor(g), g.name, false));
			}
		}
	}

	private void announceComplete(Goal g)
	{
		if (g.notifiedComplete)
		{
			return;
		}
		g.notifiedComplete = true;
		g.notifiedToday = true;
		if (config.notifyComplete())
		{
			sendChat("Goal complete: " + g.name + "!");
		}
		if (config.popups().complete())
		{
			popups.add(new PopupOverlay.Popup(GoalIcons.iconFor(g), g.name, true));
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
		else if (g.source.isQuestLike())
		{
			// Finished (2), or for "Start ..." goals, started (1).
			g.target = Math.max(QuestStates.STARTED, Math.min(QuestStates.FINISHED, target));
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
		if (g.source == SourceType.MANUAL || g.source.isFarming())
		{
			// Counted by the plugin from here on (runs finished, contract checks).
			return 0L;
		}
		if (!loggedIn())
		{
			return null;
		}
		if (isKingdom(g))
		{
			return kingdomDone(g, client.getVarbitValue(VarbitID.MISC_APPROVAL)) ? 1L : 0L;
		}
		return GameValues.read(client, g);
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

	private boolean loggedIn()
	{
		return client.getGameState() == GameState.LOGGED_IN;
	}

	/**
	 * A change made from the panel: save it straight away.
	 */
	private void saveChange()
	{
		changed();
		save();
		flushToDisk();
	}

	/**
	 * Write RuneLite's settings file now (B16), so your changes survive a crash. Throttled; never on the client thread.
	 */
	public synchronized void flushToDisk()
	{
		if (executor == null || flushPending)
		{
			return;
		}
		// B17: a change within 10 seconds of the last write is written when the 10 seconds are up, not dropped.
		long wait = Math.max(0, lastFlush + 10_000 - System.currentTimeMillis());
		flushPending = true;
		executor.schedule(() ->
		{
			synchronized (this)
			{
				flushPending = false;
				lastFlush = System.currentTimeMillis();
			}
			configManager.sendConfig();
		}, wait, TimeUnit.MILLISECONDS);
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
				if (g.isComplete())
				{
					announceComplete(g);
				}
				else
				{
					g.notifiedComplete = false;
				}
			}
		}
	}
}
