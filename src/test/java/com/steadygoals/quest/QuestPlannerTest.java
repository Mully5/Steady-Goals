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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import com.steadygoals.model.Goal;
import com.steadygoals.model.GoalGroup;
import com.steadygoals.model.GoalKind;
import com.steadygoals.model.SourceType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.Skill;
import org.junit.Test;

public class QuestPlannerTest
{
	private final Map<Skill, Integer> levels = new HashMap<>();
	private final Map<String, Integer> quests = new HashMap<>();
	private final List<Goal> goals = new ArrayList<>();
	private final List<GoalGroup> groups = new ArrayList<>();

	private final QuestPlanner.Facts facts = new QuestPlanner.Facts()
	{
		@Override
		public int realLevel(Skill skill)
		{
			return levels.getOrDefault(skill, 1);
		}

		@Override
		public int questState(QuestData.Entry entry)
		{
			return quests.getOrDefault(entry.key, QuestStates.NOT_STARTED);
		}

		@Override
		public int questPoints()
		{
			return 0;
		}

		@Override
		public int combatLevel()
		{
			return 3;
		}
	};

	private Goal top(String key)
	{
		Goal g = new Goal();
		g.kind = GoalKind.DEADLINE;
		g.source = QuestData.get(key).type == QuestData.Type.DIARY ? SourceType.DIARY : SourceType.QUEST;
		g.sourceKey = key;
		g.target = QuestStates.FINISHED;
		g.name = QuestData.get(key).name;
		goals.add(g);
		return g;
	}

	private List<Goal> plan(Goal top)
	{
		return new QuestPlanner(goals, groups, facts, g -> { }).plan(top);
	}

	private Goal named(String name)
	{
		for (Goal g : goals)
		{
			if (g.name.equals(name))
			{
				return g;
			}
		}
		return null;
	}

	private String groupId(String name)
	{
		for (GoalGroup g : groups)
		{
			if (g.name.equals(name))
			{
				return g.id;
			}
		}
		return null;
	}

	@Test
	public void addsTheWholeChainInNestedGroups()
	{
		Goal mm1 = top("MONKEY_MADNESS_I");
		List<Goal> added = plan(mm1);
		// The Grand Tree, its Agility 25, and Tree Gnome Village.
		assertEquals(3, added.size());
		Goal grandTree = named("The Grand Tree");
		Goal agility = named("Agility level 25");
		assertNotNull(grandTree);
		assertNotNull(agility);
		assertTrue(agility.boostable);
		assertEquals("QUEST", agility.madeFor);
		assertTrue(mm1.requiredIds().contains(grandTree.id));
		assertTrue(grandTree.requiredIds().contains(agility.id));
		String top = groupId("Monkey Madness I");
		String sub = groupId("The Grand Tree");
		assertTrue(mm1.groupIds().contains(top));
		assertTrue(agility.groupIds().contains(top));
		assertTrue(agility.groupIds().contains(sub));
		assertTrue(grandTree.groupIds().contains(sub));
	}

	@Test
	public void skipsWhatIsAlreadyDone()
	{
		levels.put(Skill.AGILITY, 30);
		quests.put("TREE_GNOME_VILLAGE", QuestStates.FINISHED);
		List<Goal> added = plan(top("MONKEY_MADNESS_I"));
		assertEquals(1, added.size());
		assertEquals("The Grand Tree", added.get(0).name);
	}

	@Test
	public void reusesAnIdenticalGoal()
	{
		Goal mine = new Goal();
		mine.kind = GoalKind.DEADLINE;
		mine.source = SourceType.SKILL_LEVEL;
		mine.sourceKey = "THIEVING";
		mine.targetLevel = 5;
		mine.name = "My thieving";
		goals.add(mine);
		quests.put("BIOHAZARD", QuestStates.FINISHED);
		quests.put("RUNE_MYSTERIES", QuestStates.FINISHED);
		Goal diary = top("ARDOUGNE_EASY");
		List<Goal> added = plan(diary);
		assertTrue(added.isEmpty());
		assertTrue(diary.requiredIds().contains(mine.id));
		assertTrue(mine.groupIds().contains(groupId("Ardougne Easy diary")));
	}

	@Test
	public void diaryRequirementsAreMarkedForTheDiaryColour()
	{
		List<Goal> added = plan(top("ARDOUGNE_EASY"));
		assertTrue(!added.isEmpty());
		for (Goal g : added)
		{
			assertEquals(g.name, "DIARY", g.madeFor);
		}
	}

	@Test
	public void nothingMissingMeansNoGroup()
	{
		quests.put("THE_GRAND_TREE", QuestStates.FINISHED);
		quests.put("TREE_GNOME_VILLAGE", QuestStates.FINISHED);
		assertTrue(plan(top("MONKEY_MADNESS_I")).isEmpty());
		assertTrue(groups.isEmpty());
	}

	@Test
	public void everyQuestAndDiaryPlansWithoutError()
	{
		List<QuestData.Entry> all = new ArrayList<>(QuestData.list(false));
		all.addAll(QuestData.list(true));
		for (QuestData.Entry e : all)
		{
			goals.clear();
			groups.clear();
			plan(top(e.key));
		}
	}
}
