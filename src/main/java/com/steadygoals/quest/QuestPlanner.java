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
package com.steadygoals.quest;

import com.steadygoals.model.Goal;
import com.steadygoals.model.GoalGroup;
import com.steadygoals.model.GoalKind;
import com.steadygoals.model.Links;
import com.steadygoals.model.SourceType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.runelite.api.Experience;
import net.runelite.api.Skill;

/**
 * Adds the missing requirements of a quest or diary goal as goals of their own, the whole chain down:
 * skill levels, other quests (and their requirements), quest points and combat level. Requirements already met
 * aren't added; an identical requirement that already has a goal reuses it.
 * <p>
 * The quest and everything added for it go in a group named after the quest. A required quest that needs more
 * goals of its own also gets its own group (e.g. Desert Treasure II adds a "Desert Treasure I" group).
 */
public final class QuestPlanner
{
	/**
	 * What the player has already done.
	 */
	public interface Facts
	{
		/**
		 * Real (unboosted) level, or 0 if unknown.
		 */
		int realLevel(Skill skill);

		/**
		 * {@link QuestStates#NOT_STARTED}, {@link QuestStates#STARTED} or {@link QuestStates#FINISHED}.
		 */
		int questState(QuestData.Entry entry);

		int questPoints();

		int combatLevel();
	}

	private final List<Goal> goals;
	private final List<GoalGroup> groups;
	private final Facts facts;
	private final Consumer<Goal> init;
	private final List<Goal> added = new ArrayList<>();
	private String madeFor;

	/**
	 * @param goals  every goal; new goals are added to it
	 * @param groups every group; new groups are added to it
	 * @param init   sets up a new goal's dates and starting value (called before it is added)
	 */
	public QuestPlanner(List<Goal> goals, List<GoalGroup> groups, Facts facts, Consumer<Goal> init)
	{
		this.goals = goals;
		this.groups = groups;
		this.facts = facts;
		this.init = init;
	}

	/**
	 * Add the missing requirements of {@code top} (a quest or diary goal already in the list).
	 *
	 * @return the goals that were added
	 */
	public List<Goal> plan(Goal top)
	{
		QuestData.Entry entry = QuestData.get(top.sourceKey);
		if (entry == null)
		{
			return Collections.emptyList();
		}
		madeFor = top.source == SourceType.DIARY ? "DIARY" : "QUEST";
		Set<String> visiting = new HashSet<>();
		visiting.add(entry.key);
		List<Goal> under = expand(entry, top, visiting);
		if (!under.isEmpty())
		{
			GoalGroup group = groupNamed(groupName(entry));
			join(top, group);
			for (Goal g : under)
			{
				join(g, group);
			}
		}
		return added;
	}

	private List<Goal> expand(QuestData.Entry entry, Goal owner, Set<String> visiting)
	{
		List<Goal> under = new ArrayList<>();
		for (QuestData.Requirement r : entry.requirements)
		{
			if (isMet(r))
			{
				continue;
			}
			Goal goal = existing(r);
			boolean isNew = goal == null;
			if (isNew)
			{
				goal = make(r);
				if (goal == null)
				{
					continue;
				}
				goal.madeFor = madeFor;
				init.accept(goal);
				goals.add(goal);
				added.add(goal);
			}
			link(owner, goal);
			under.add(goal);
			if (isNew && r.kind == QuestData.Requirement.Kind.QUEST)
			{
				QuestData.Entry sub = QuestData.get(r.key);
				if (sub != null && visiting.add(sub.key))
				{
					List<Goal> subUnder = expand(sub, goal, visiting);
					if (!subUnder.isEmpty())
					{
						GoalGroup group = groupNamed(groupName(sub));
						join(goal, group);
						for (Goal g : subUnder)
						{
							join(g, group);
						}
					}
					under.addAll(subUnder);
				}
			}
		}
		return under;
	}

	private boolean isMet(QuestData.Requirement r)
	{
		switch (r.kind)
		{
			case SKILL:
			{
				Skill skill = skill(r.key);
				return skill == null || facts.realLevel(skill) >= r.amount;
			}
			case QUEST:
			{
				QuestData.Entry e = QuestData.get(r.key);
				return e == null || facts.questState(e) >= r.amount;
			}
			case QUEST_POINTS:
				return facts.questPoints() >= r.amount;
			case COMBAT_LEVEL:
				return facts.combatLevel() >= r.amount;
			default:
				return true;
		}
	}

	/**
	 * A goal (not archived) that already asks for the same thing, or null.
	 */
	private Goal existing(QuestData.Requirement r)
	{
		for (Goal g : goals)
		{
			if (g.archived || g.kind != GoalKind.DEADLINE)
			{
				continue;
			}
			switch (r.kind)
			{
				case SKILL:
					if (g.source == SourceType.SKILL_LEVEL && r.key.equals(g.sourceKey) && g.targetLevel == r.amount)
					{
						return g;
					}
					break;
				case QUEST:
					// A goal to finish a quest also covers "started".
					if (g.source == SourceType.QUEST && r.key.equals(g.sourceKey) && g.target >= r.amount)
					{
						return g;
					}
					break;
				case QUEST_POINTS:
					if (g.source == SourceType.QUEST_POINTS && g.target == r.amount)
					{
						return g;
					}
					break;
				case COMBAT_LEVEL:
					if (g.source == SourceType.COMBAT_LEVEL && g.target == r.amount)
					{
						return g;
					}
					break;
				default:
					break;
			}
		}
		return null;
	}

	private static Goal make(QuestData.Requirement r)
	{
		Goal g = new Goal();
		g.kind = GoalKind.DEADLINE;
		switch (r.kind)
		{
			case SKILL:
			{
				Skill skill = skill(r.key);
				if (skill == null)
				{
					return null;
				}
				g.source = SourceType.SKILL_LEVEL;
				g.sourceKey = skill.name();
				g.targetLevel = r.amount;
				g.target = Experience.getXpForLevel(Math.max(2, Math.min(Experience.MAX_REAL_LEVEL, r.amount)));
				g.boostable = r.boostable;
				g.name = skill.getName() + " level " + r.amount;
				return g;
			}
			case QUEST:
			{
				QuestData.Entry e = QuestData.get(r.key);
				if (e == null)
				{
					return null;
				}
				g.source = SourceType.QUEST;
				g.sourceKey = e.key;
				g.target = r.amount;
				g.name = r.amount < QuestStates.FINISHED ? "Start " + e.name : e.name;
				return g;
			}
			case QUEST_POINTS:
				g.source = SourceType.QUEST_POINTS;
				g.target = r.amount;
				g.name = r.amount + " quest points";
				return g;
			case COMBAT_LEVEL:
				g.source = SourceType.COMBAT_LEVEL;
				g.target = r.amount;
				g.name = "Combat level " + r.amount;
				return g;
			default:
				return null;
		}
	}

	private void link(Goal owner, Goal required)
	{
		if (owner.requiredIds().contains(required.id)
			|| Links.wouldLoop(goals, owner.id, Collections.singletonList(required.id)))
		{
			return;
		}
		owner.requiredIds().add(required.id);
	}

	private static void join(Goal g, GoalGroup group)
	{
		if (!g.groupIds().contains(group.id))
		{
			g.groupIds().add(group.id);
		}
	}

	/**
	 * The group with this name, made if there isn't one yet.
	 */
	private GoalGroup groupNamed(String name)
	{
		for (GoalGroup g : groups)
		{
			if (g.name.equalsIgnoreCase(name))
			{
				return g;
			}
		}
		GoalGroup group = new GoalGroup(name);
		groups.add(group);
		return group;
	}

	static String groupName(QuestData.Entry e)
	{
		return e.type == QuestData.Type.DIARY ? e.name + " diary" : e.name;
	}

	private static Skill skill(String key)
	{
		try
		{
			return Skill.valueOf(key);
		}
		catch (IllegalArgumentException e)
		{
			return null;
		}
	}
}
