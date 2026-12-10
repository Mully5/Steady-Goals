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

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.steadygoals.model.DayOrder;
import com.steadygoals.model.Goal;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads and writes saved goals safely.
 * <ul>
 *   <li>Every save carries a format version ({@link #CURRENT_VERSION}). Older saves are upgraded step by step
 *   in {@link #upgrade}; saves from a newer version are never overwritten.</li>
 *   <li>Goals are read one at a time, so one damaged goal doesn't lose the others.</li>
 *   <li>The same format is used for automatic backups and for export/import files.</li>
 * </ul>
 */
public final class SaveCodec
{
	/**
	 * Bump this whenever the saved goal format changes, and add a matching step to {@link #upgrade}.
	 * Version 0 = saves from before versioning existed (plugin 1.1 / 1.1.1); same goal format as 1.
	 */
	public static final int CURRENT_VERSION = 1;

	static final String PLUGIN_TAG = "steady-goals";

	private SaveCodec()
	{
	}

	/**
	 * Everything that is saved for one account. Also the shape of backups and export files.
	 */
	public static class SaveData
	{
		public String plugin = PLUGIN_TAG;
		public int version = CURRENT_VERSION;
		public long savedAt;
		public List<Goal> goals = new ArrayList<>();
		public DayOrder dayOrder = new DayOrder();
	}

	public static final class GoalsResult
	{
		public final List<Goal> goals = new ArrayList<>();
		/**
		 * Goals that were present but couldn't be read.
		 */
		public int skipped;
		/**
		 * True when the text couldn't be read at all.
		 */
		public boolean unreadable;
	}

	/**
	 * Read a saved goal list, keeping every goal that can be read.
	 */
	public static GoalsResult readGoals(Gson gson, String json)
	{
		GoalsResult result = new GoalsResult();
		if (json == null || json.trim().isEmpty())
		{
			return result;
		}
		JsonArray array;
		try
		{
			JsonElement root = gson.fromJson(json, JsonElement.class);
			if (root == null || !root.isJsonArray())
			{
				result.unreadable = true;
				return result;
			}
			array = root.getAsJsonArray();
		}
		catch (JsonParseException | IllegalStateException e)
		{
			result.unreadable = true;
			return result;
		}
		for (JsonElement element : array)
		{
			try
			{
				Goal g = gson.fromJson(element, Goal.class);
				if (isValid(g))
				{
					repair(g);
					result.goals.add(g);
				}
				else
				{
					result.skipped++;
				}
			}
			catch (JsonParseException | IllegalStateException | NumberFormatException e)
			{
				result.skipped++;
			}
		}
		return result;
	}

	/**
	 * A goal is usable if it has an id and the fields that decide how it's tracked.
	 * (Unknown enum values, e.g. from a newer version, read as null and fail here.)
	 */
	static boolean isValid(Goal g)
	{
		return g != null && g.id != null && !g.id.isEmpty()
			&& g.kind != null && g.source != null && g.resetClock != null;
	}

	/**
	 * Fill in anything an older save didn't have.
	 */
	private static void repair(Goal g)
	{
		if (g.name == null)
		{
			g.name = "";
		}
		if (g.sourceKey == null)
		{
			g.sourceKey = "";
		}
		if (g.history == null)
		{
			g.history = new ArrayList<>();
		}
		g.history.removeIf(r -> r == null);
	}

	/**
	 * Upgrade goals saved by an older version, one version step at a time.
	 * Add a {@code case} here (falling through) whenever {@link #CURRENT_VERSION} goes up.
	 */
	public static void upgrade(List<Goal> goals, int fromVersion)
	{
		switch (fromVersion)
		{
			case 0:
				// 0 -> 1: no change to the goal format; versioning starts here.
			default:
				break;
		}
	}

	public static String write(Gson gson, List<Goal> goals, DayOrder dayOrder, long now)
	{
		SaveData data = new SaveData();
		data.savedAt = now;
		data.goals = goals;
		data.dayOrder = dayOrder == null ? new DayOrder() : dayOrder;
		return gson.toJson(data);
	}

	/**
	 * Wrap a goal list exactly as it was stored in settings into the backup format, without
	 * re-reading the goals, so nothing in it is lost. The text must be a readable JSON array.
	 */
	public static String wrapRaw(Gson gson, String goalsJson, int version, long now)
	{
		JsonObject obj = new JsonObject();
		obj.addProperty("plugin", PLUGIN_TAG);
		obj.addProperty("version", version);
		obj.addProperty("savedAt", now);
		JsonElement goals;
		try
		{
			goals = gson.fromJson(goalsJson, JsonElement.class);
		}
		catch (JsonParseException e)
		{
			goals = null;
		}
		if (goals != null && goals.isJsonArray())
		{
			obj.add("goals", goals);
		}
		else
		{
			// Unreadable: keep the original text as a string so it's still in the file.
			obj.add("goals", new JsonArray());
			obj.addProperty("original", goalsJson);
		}
		return obj.toString();
	}

	/**
	 * Read a backup or export file.
	 *
	 * @throws IllegalArgumentException with a message for the player if it can't be used
	 */
	public static SaveData read(Gson gson, String json)
	{
		JsonElement root;
		try
		{
			root = gson.fromJson(json, JsonElement.class);
		}
		catch (JsonParseException e)
		{
			throw new IllegalArgumentException("That file isn't a Steady Goals backup (it couldn't be read).");
		}

		if (root == null)
		{
			throw new IllegalArgumentException("That file is empty.");
		}
		SaveData data = new SaveData();
		JsonElement goalsElement;
		if (root.isJsonArray())
		{
			// A bare goal list, as stored in settings by 1.1 / 1.1.1.
			data.version = 0;
			goalsElement = root;
		}
		else if (root.isJsonObject())
		{
			JsonObject obj = root.getAsJsonObject();
			if (!obj.has("goals") || !obj.get("goals").isJsonArray())
			{
				throw new IllegalArgumentException("That file isn't a Steady Goals backup (no goals in it).");
			}
			try
			{
				data.version = obj.has("version") ? obj.get("version").getAsInt() : 0;
				data.savedAt = obj.has("savedAt") ? obj.get("savedAt").getAsLong() : 0;
			}
			catch (RuntimeException e)
			{
				throw new IllegalArgumentException("That file isn't a Steady Goals backup (its version can't be read).");
			}
			goalsElement = obj.get("goals");
			if (obj.has("dayOrder") && obj.get("dayOrder").isJsonObject())
			{
				try
				{
					DayOrder order = gson.fromJson(obj.get("dayOrder"), DayOrder.class);
					if (order != null && order.ids != null)
					{
						data.dayOrder = order;
					}
				}
				catch (JsonParseException | IllegalStateException e)
				{
					// Unreadable order and groups are skipped, so the goals themselves still import.
				}
			}
		}
		else
		{
			throw new IllegalArgumentException("That file isn't a Steady Goals backup.");
		}

		if (data.version > CURRENT_VERSION)
		{
			throw new IllegalArgumentException("That backup was made by a newer version of Steady Goals. Update the plugin first.");
		}
		GoalsResult goals = readGoals(gson, goalsElement.toString());
		upgrade(goals.goals, data.version);
		data.goals = goals.goals;
		data.version = CURRENT_VERSION;
		return data;
	}
}
