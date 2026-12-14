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
package com.steadygoals.ui;

import com.steadygoals.SteadyGoalsConfig;
import com.steadygoals.SteadyGoalsPlugin;
import com.steadygoals.model.Goal;
import com.steadygoals.model.GoalGroup;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.runelite.client.game.ItemManager;

/**
 * Everything a card needs besides its own goal: settings, the plugin, icons, and names of other goals and groups.
 */
final class CardContext
{
	final SteadyGoalsConfig config;
	final SteadyGoalsPlugin plugin;
	final GoalIcons icons;
	final ItemManager itemManager;
	/**
	 * All item names for the icon picker, or null (tradeable items only).
	 */
	ItemNames itemNames;
	/**
	 * Shows the add/edit form inside the side panel, or null for a pop-up window.
	 */
	FormHost formHost;
	/**
	 * Closes every opened card (S1), or null.
	 */
	Runnable collapseAll;
	final List<Goal> allGoals;
	final List<GoalGroup> groups;
	final Map<String, String> groupNames = new HashMap<>();
	final Map<String, Goal> goalsById = new HashMap<>();
	final Set<String> doneIds = new HashSet<>();

	CardContext(SteadyGoalsConfig config, SteadyGoalsPlugin plugin, GoalIcons icons, ItemManager itemManager,
		List<Goal> allGoals, List<GoalGroup> groups)
	{
		this.config = config;
		this.plugin = plugin;
		this.icons = icons;
		this.itemManager = itemManager;
		this.allGoals = allGoals == null ? new ArrayList<>() : allGoals;
		this.groups = groups == null ? new ArrayList<>() : groups;
		for (GoalGroup g : this.groups)
		{
			groupNames.put(g.id, g.name);
		}
		for (Goal g : this.allGoals)
		{
			goalsById.put(g.id, g);
			if (g.archived || g.isComplete())
			{
				doneIds.add(g.id);
			}
		}
	}

	/**
	 * Names of the goal's groups, A to Z, joined with commas; empty if none.
	 */
	String groupText(Goal goal)
	{
		List<String> names = new ArrayList<>();
		for (String id : goal.groupIds())
		{
			String name = groupNames.get(id);
			if (name != null)
			{
				names.add(name);
			}
		}
		names.sort(String.CASE_INSENSITIVE_ORDER);
		return String.join(", ", names);
	}

	/**
	 * Names of the goal's requirements that aren't done yet.
	 */
	List<String> missingRequirements(Goal goal)
	{
		List<String> names = new ArrayList<>();
		for (String id : goal.requiredIds())
		{
			Goal r = goalsById.get(id);
			if (r != null && !doneIds.contains(id))
			{
				names.add(r.name);
			}
		}
		return names;
	}
}
