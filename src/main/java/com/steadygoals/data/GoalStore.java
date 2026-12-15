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
package com.steadygoals.data;

import com.google.common.base.Strings;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.steadygoals.SteadyGoalsConfig;
import com.steadygoals.model.DayOrder;
import com.steadygoals.model.Goal;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.client.config.ConfigManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Saves and loads one account's goals in RuneLite's settings, safely.
 * <ul>
 *   <li>Saves from an older version are copied to a backup, then upgraded.</li>
 *   <li>Saves from a newer version are shown but never overwritten (read-only).</li>
 *   <li>If some goals can't be read, the original text is kept in a backup and the player is warned.</li>
 *   <li>If nothing can be read, nothing is ever saved over it until the player chooses what to do.</li>
 *   <li>Before the first save of each day, and before an import or restore, the previous goals are backed up.</li>
 * </ul>
 * Not thread-safe on its own: {@code GoalTracker} calls it while holding its own lock.
 */
@Singleton
public class GoalStore
{
	private static final Logger log = LoggerFactory.getLogger(GoalStore.class);

	static final String DATA_KEY = "goals";
	static final String ORDER_KEY = "dayOrder";
	/**
	 * Format version of the saved goals (missing = version 0, plugin 1.1 / 1.1.1).
	 */
	static final String VERSION_KEY = "dataVersion";
	static final String BACKUP_DAILY_KEY = "backupDaily";
	static final String NOTES_KEY = "notes";
	/**
	 * Longest note kept (S31), so one typed-in essay can't bloat RuneLite's settings file.
	 */
	public static final int MAX_NOTES = 20_000;
	static final String BACKUP_DAILY_DAY_KEY = "backupDailyDay";
	static final String BACKUP_IMPORT_KEY = "backupBeforeImport";
	static final String BACKUP_UPGRADE_KEY = "backupBeforeUpgrade";
	static final String BACKUP_UNREADABLE_KEY = "backupUnreadable";

	private final ConfigManager configManager;
	private final Gson gson;

	private String profileKey;
	/**
	 * Saved data is protected: unreadable, or from a newer version. Nothing is saved while true.
	 */
	private boolean readOnly;
	private String warning;
	/**
	 * The saved text, when it couldn't be read at all.
	 */
	private String unreadableRaw;
	/**
	 * The saved goals in backup format, when they came from a newer version (exported untouched).
	 */
	private String newerRaw;

	@Inject
	public GoalStore(ConfigManager configManager, Gson gson)
	{
		this.configManager = configManager;
		this.gson = gson;
	}

	/**
	 * What was loaded for an account.
	 */
	public static final class Loaded
	{
		public final List<Goal> goals = new ArrayList<>();
		public DayOrder dayOrder = new DayOrder();
		/**
		 * True when the goals were upgraded and should be saved.
		 */
		public boolean needsSave;
	}

	/**
	 * A backup that can be restored.
	 */
	public static final class BackupInfo
	{
		public final String key;
		public final String label;
		public final long savedAt;
		public final int goalCount;

		BackupInfo(String key, String label, long savedAt, int goalCount)
		{
			this.key = key;
			this.label = label;
			this.savedAt = savedAt;
			this.goalCount = goalCount;
		}
	}

	// ---------------------------------------------------------------- load and save

	/**
	 * Load an account's goals. {@code profileKey} may be null (logged out): loads nothing.
	 *
	 * @param now current time in epoch millis, recorded in any backup made
	 */
	public Loaded load(String profileKey, long now)
	{
		this.profileKey = profileKey;
		readOnly = false;
		warning = null;
		unreadableRaw = null;
		newerRaw = null;

		Loaded loaded = new Loaded();
		if (profileKey == null)
		{
			return loaded;
		}

		String orderJson = get(ORDER_KEY);
		if (!Strings.isNullOrEmpty(orderJson))
		{
			try
			{
				DayOrder order = gson.fromJson(orderJson, DayOrder.class);
				if (order != null && order.ids != null)
				{
					loaded.dayOrder = order;
				}
			}
			catch (JsonParseException e)
			{
				log.debug("Ignoring unreadable saved order", e);
			}
		}

		String json = get(DATA_KEY);
		if (Strings.isNullOrEmpty(json))
		{
			return loaded;
		}

		int version = savedVersion();
		SaveCodec.GoalsResult result = SaveCodec.readGoals(gson, json);

		if (result.unreadable)
		{
			log.warn("Saved goals for this account could not be read; keeping them untouched");
			set(BACKUP_UNREADABLE_KEY, SaveCodec.wrapRaw(gson, json, version, now));
			unreadableRaw = json;
			readOnly = true;
			warning = "Your saved goals couldn't be read, so nothing will be saved over them. "
				+ "Use the ... button to export a copy or restore a backup, or Start fresh (a copy is kept).";
			return loaded;
		}

		loaded.goals.addAll(result.goals);

		if (version > SaveCodec.CURRENT_VERSION)
		{
			newerRaw = SaveCodec.wrapRaw(gson, json, version, now);
			readOnly = true;
			warning = "These goals were saved by a newer version of Steady Goals. "
				+ "They're shown read-only so nothing is lost. Update the plugin to make changes.";
			return loaded;
		}

		if (result.skipped > 0)
		{
			log.warn("{} saved goal(s) could not be read and were left out", result.skipped);
			set(BACKUP_UNREADABLE_KEY, SaveCodec.wrapRaw(gson, json, version, now));
			warning = result.skipped + (result.skipped == 1 ? " goal" : " goals")
				+ " couldn't be read and " + (result.skipped == 1 ? "was" : "were")
				+ " left out. The original was kept. If something's missing, try ... > Restore a backup.";
		}

		if (version < SaveCodec.CURRENT_VERSION)
		{
			set(BACKUP_UPGRADE_KEY, SaveCodec.wrapRaw(gson, json, version, now));
			SaveCodec.upgrade(loaded.goals, version);
			loaded.needsSave = true;
		}
		return loaded;
	}

	/**
	 * Save to the account that was loaded. Never saves over protected data.
	 *
	 * @param today current local epoch day, for the once-a-day backup
	 * @return true if saved
	 */
	public boolean save(List<Goal> goals, DayOrder dayOrder, long today, long now)
	{
		if (profileKey == null)
		{
			return false;
		}
		if (readOnly)
		{
			log.debug("Not saving: saved data is protected (unreadable or from a newer version)");
			return false;
		}
		takeDailyBackup(today, now);
		set(DATA_KEY, gson.toJson(goals));
		set(ORDER_KEY, gson.toJson(dayOrder));
		set(VERSION_KEY, Integer.toString(SaveCodec.CURRENT_VERSION));
		return true;
	}

	/**
	 * Before the first save of each local day, keep a copy of what was saved before.
	 */
	private void takeDailyBackup(long today, long now)
	{
		if (Long.toString(today).equals(get(BACKUP_DAILY_DAY_KEY)))
		{
			return;
		}
		String previous = get(DATA_KEY);
		if (!Strings.isNullOrEmpty(previous) && !SaveCodec.readGoals(gson, previous).unreadable)
		{
			set(BACKUP_DAILY_KEY, SaveCodec.wrapRaw(gson, previous, savedVersion(), now));
		}
		set(BACKUP_DAILY_DAY_KEY, Long.toString(today));
	}

	private int savedVersion()
	{
		String v = get(VERSION_KEY);
		if (Strings.isNullOrEmpty(v))
		{
			return 0;
		}
		try
		{
			return Integer.parseInt(v.trim());
		}
		catch (NumberFormatException e)
		{
			// Treat as newer than us, so nothing gets overwritten.
			return Integer.MAX_VALUE;
		}
	}

	/**
	 * The Notes tab's text for this account (S31), or "" when logged out or empty.
	 */
	public String loadNotes()
	{
		if (profileKey == null)
		{
			return "";
		}
		String notes = get(NOTES_KEY);
		return notes == null ? "" : notes;
	}

	public void saveNotes(String notes)
	{
		if (profileKey == null || readOnly)
		{
			return;
		}
		String text = notes == null ? "" : notes;
		set(NOTES_KEY, text.length() > MAX_NOTES ? text.substring(0, MAX_NOTES) : text);
	}

	private String get(String key)
	{
		return configManager.getConfiguration(SteadyGoalsConfig.GROUP, profileKey, key);
	}

	private void set(String key, String value)
	{
		configManager.setConfiguration(SteadyGoalsConfig.GROUP, profileKey, key, value);
	}

	// ---------------------------------------------------------------- status

	public DataStatus status()
	{
		if (warning == null && !readOnly)
		{
			return DataStatus.OK;
		}
		return new DataStatus(warning, readOnly, unreadableRaw != null);
	}

	public boolean isReadOnly()
	{
		return readOnly;
	}

	/**
	 * Hide a warning that needs no decision (e.g. some goals were left out).
	 */
	public void dismissWarning()
	{
		if (!readOnly)
		{
			warning = null;
		}
	}

	/**
	 * Saving is allowed again (after an import, restore or Start fresh). Any protected data is already backed up.
	 */
	public void unprotect()
	{
		readOnly = false;
		unreadableRaw = null;
		newerRaw = null;
		warning = null;
	}

	// ---------------------------------------------------------------- export, import, backups

	/**
	 * Text for an export file. Protected data is exported exactly as it was saved.
	 */
	public String exportJson(List<Goal> goals, DayOrder dayOrder, long now)
	{
		if (unreadableRaw != null)
		{
			return unreadableRaw;
		}
		if (newerRaw != null)
		{
			return newerRaw;
		}
		return SaveCodec.write(gson, goals, dayOrder, now);
	}

	/**
	 * Read an export or backup file.
	 *
	 * @throws IllegalArgumentException with a message for the player if it can't be used
	 */
	public SaveCodec.SaveData parse(String text)
	{
		return SaveCodec.read(gson, text);
	}

	/**
	 * Keep the current goals before an import or restore replaces or adds to them.
	 * (Unreadable data is already kept in its own backup.)
	 */
	public void backupBeforeImport(List<Goal> goals, DayOrder dayOrder, long now)
	{
		if (profileKey == null)
		{
			return;
		}
		if (newerRaw != null)
		{
			set(BACKUP_IMPORT_KEY, newerRaw);
		}
		else if (unreadableRaw == null && !goals.isEmpty())
		{
			set(BACKUP_IMPORT_KEY, SaveCodec.write(gson, goals, dayOrder, now));
		}
	}

	public List<BackupInfo> listBackups()
	{
		List<BackupInfo> list = new ArrayList<>();
		if (profileKey == null)
		{
			return list;
		}
		addBackup(list, BACKUP_DAILY_KEY, "Start of day");
		addBackup(list, BACKUP_IMPORT_KEY, "Before last import/restore");
		addBackup(list, BACKUP_UPGRADE_KEY, "Before plugin update");
		// BACKUP_UNREADABLE_KEY isn't offered: only its readable part could be restored, which is what's loaded.
		// It stays in settings so the original text is never lost.
		return list;
	}

	private void addBackup(List<BackupInfo> list, String key, String label)
	{
		String json = get(key);
		if (Strings.isNullOrEmpty(json))
		{
			return;
		}
		try
		{
			SaveCodec.SaveData data = SaveCodec.read(gson, json);
			if (!data.goals.isEmpty())
			{
				list.add(new BackupInfo(key, label, data.savedAt, data.goals.size()));
			}
		}
		catch (IllegalArgumentException | JsonParseException | IllegalStateException e)
		{
			log.debug("Backup {} can't be read", key, e);
		}
	}

	/**
	 * @throws IllegalArgumentException if the backup is missing or can't be read
	 */
	public SaveCodec.SaveData readBackup(String key)
	{
		String json = profileKey == null ? null : get(key);
		if (Strings.isNullOrEmpty(json))
		{
			throw new IllegalArgumentException("That backup is empty.");
		}
		return SaveCodec.read(gson, json);
	}
}
