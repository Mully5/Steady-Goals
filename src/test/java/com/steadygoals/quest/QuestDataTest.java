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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.Test;

public class QuestDataTest
{
	@Test
	public void everyRowParsesAndEveryQuestReferenceResolves()
	{
		List<QuestData.Entry> all = new ArrayList<>(QuestData.list(false));
		all.addAll(QuestData.list(true));
		int count = 0;
		for (QuestData.Entry e : all)
		{
			count++;
			for (QuestData.Requirement r : e.requirements)
			{
				if (r.kind == QuestData.Requirement.Kind.QUEST)
				{
					assertNotNull(e.key + " needs unknown " + r.key, QuestData.get(r.key));
				}
				assertTrue(e.key, r.amount > 0);
			}
			assertTrue(e.key, e.questId >= 0 || e.varbit > 0);
		}
		assertEquals(QuestTable.ROWS.length, count);
	}

	@Test
	public void diariesAreAToZThenEasyToElite()
	{
		List<QuestData.Entry> d = QuestData.list(true);
		assertEquals("Ardougne Easy", d.get(0).name);
		assertEquals("Ardougne Medium", d.get(1).name);
		assertEquals("Ardougne Hard", d.get(2).name);
		assertEquals("Ardougne Elite", d.get(3).name);
		assertEquals("Desert Easy", d.get(4).name);
	}

	@Test
	public void diaryRightClickListsUnfinishedTiers()
	{
		Set<String> finished = new HashSet<>(Arrays.asList("ARDOUGNE_EASY", "ARDOUGNE_MEDIUM"));
		List<QuestData.Entry> ardy = QuestData.unfinishedDiaryTiers("Ardougne", finished);
		assertEquals(2, ardy.size());
		assertEquals("ARDOUGNE_HARD", ardy.get(0).key);
		assertEquals("ARDOUGNE_ELITE", ardy.get(1).key);
		assertEquals(4, QuestData.unfinishedDiaryTiers("Lumbridge & Draynor", finished).size());
		assertTrue(QuestData.unfinishedDiaryTiers("Not a region", finished).isEmpty());
	}

	@Test
	public void newestQuestsAreIncluded()
	{
		assertEquals(13730, QuestData.byName("Rag and Bone Man III").questId);
		assertNotNull(QuestData.get("THE_GRAVEYARD"));
	}

	@Test
	public void findsByNameIgnoringCase()
	{
		assertEquals("DRAGON_SLAYER_II", QuestData.byName("dragon slayer ii").key);
	}
}
