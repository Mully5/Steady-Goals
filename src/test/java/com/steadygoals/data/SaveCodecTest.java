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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.steadygoals.model.DayOrder;
import com.steadygoals.model.Goal;
import com.steadygoals.model.GoalKind;
import com.steadygoals.model.SourceType;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class SaveCodecTest
{
	private final Gson gson = new Gson();

	/**
	 * Goals exactly as plugin 1.1.1 saved them. Keep this file: every release must still load it.
	 */
	private String previousVersionSave() throws IOException
	{
		try (InputStream in = getClass().getResourceAsStream("save-v0-plugin-1.1.1.json"))
		{
			byte[] bytes = new byte[64 * 1024];
			int n = 0;
			int r;
			while ((r = in.read(bytes, n, bytes.length - n)) > 0)
			{
				n += r;
			}
			return new String(bytes, 0, n, StandardCharsets.UTF_8);
		}
	}

	@Test
	public void loadsSavesFromPlugin111()
	{
		SaveCodec.GoalsResult r;
		try
		{
			r = SaveCodec.readGoals(gson, previousVersionSave());
		}
		catch (IOException e)
		{
			throw new AssertionError(e);
		}
		assertFalse(r.unreadable);
		assertEquals(0, r.skipped);
		assertEquals(3, r.goals.size());
		Goal mining = r.goals.get(0);
		assertEquals("Mining", mining.name);
		assertEquals(SourceType.SKILL_XP, mining.source);
		assertEquals(1_200_000, mining.target);
		assertTrue(mining.favourite);
		assertEquals(1, mining.history.size());
		assertTrue(r.goals.get(2).archived);
	}

	@Test
	public void keepsReadableGoalsWhenSomeAreDamaged()
	{
		String json = "[{\"id\":\"a\",\"name\":\"Good\",\"kind\":\"DAILY\",\"source\":\"MANUAL\",\"resetClock\":\"LOCAL_MIDNIGHT\",\"target\":3},"
			+ "{\"id\":\"b\",\"name\":\"From the future\",\"kind\":\"WEEKLY\",\"source\":\"MANUAL\",\"resetClock\":\"LOCAL_MIDNIGHT\"},"
			+ "{\"id\":\"c\",\"name\":\"Bad number\",\"kind\":\"DAILY\",\"source\":\"MANUAL\",\"resetClock\":\"LOCAL_MIDNIGHT\",\"target\":\"lots\"},"
			+ "null, 42,"
			+ "{\"id\":\"d\",\"name\":\"Also good\",\"kind\":\"DEADLINE\",\"source\":\"SKILL_XP\",\"sourceKey\":\"MINING\",\"resetClock\":\"LOCAL_MIDNIGHT\"}]";
		SaveCodec.GoalsResult r = SaveCodec.readGoals(gson, json);
		assertFalse(r.unreadable);
		assertEquals(2, r.goals.size());
		assertEquals("a", r.goals.get(0).id);
		assertEquals("d", r.goals.get(1).id);
		assertEquals(4, r.skipped);
	}

	@Test
	public void ignoresUnknownFieldsAndFillsMissingOnes()
	{
		String json = "[{\"id\":\"a\",\"kind\":\"DAILY\",\"source\":\"MANUAL\",\"resetClock\":\"LOCAL_MIDNIGHT\","
			+ "\"someNewField\":{\"x\":1},\"history\":null,\"name\":null}]";
		SaveCodec.GoalsResult r = SaveCodec.readGoals(gson, json);
		assertEquals(1, r.goals.size());
		Goal g = r.goals.get(0);
		assertEquals("", g.name);
		assertEquals("", g.sourceKey);
		assertTrue(g.history.isEmpty());
		assertEquals(-1, g.currentValue);
	}

	@Test
	public void flagsTextThatCantBeReadAtAll()
	{
		for (String bad : Arrays.asList("[{\"id\":", "not json at all {", "{\"goals\":1}", "\"hello\""))
		{
			assertTrue(bad, SaveCodec.readGoals(gson, bad).unreadable);
		}
		assertFalse(SaveCodec.readGoals(gson, "").unreadable);
		assertFalse(SaveCodec.readGoals(gson, null).unreadable);
	}

	@Test
	public void exportRoundTrip()
	{
		Goal g = goal("x1", "Slayer");
		DayOrder order = new DayOrder();
		order.day = 20431;
		order.ids = new ArrayList<>(Arrays.asList("x1"));
		String json = SaveCodec.write(gson, Arrays.asList(g), order, 1234L);

		JsonObject obj = gson.fromJson(json, JsonObject.class);
		assertEquals("steady-goals", obj.get("plugin").getAsString());
		assertEquals(SaveCodec.CURRENT_VERSION, obj.get("version").getAsInt());

		SaveCodec.SaveData back = SaveCodec.read(gson, json);
		assertEquals(1, back.goals.size());
		assertEquals("Slayer", back.goals.get(0).name);
		assertEquals(1234L, back.savedAt);
		assertEquals(20431, back.dayOrder.day);
		assertEquals(Arrays.asList("x1"), back.dayOrder.ids);
	}

	@Test
	public void importAcceptsAPlainGoalList() throws IOException
	{
		SaveCodec.SaveData data = SaveCodec.read(gson, previousVersionSave());
		assertEquals(3, data.goals.size());
		assertEquals(SaveCodec.CURRENT_VERSION, data.version);
	}

	@Test
	public void importRefusesNewerVersionsAndOtherFiles()
	{
		expectRefused("{\"plugin\":\"steady-goals\",\"version\":" + (SaveCodec.CURRENT_VERSION + 1) + ",\"goals\":[]}");
		expectRefused("{\"something\":\"else\"}");
		expectRefused("{\"goals\":[],\"version\":\"abc\"}");
		expectRefused("this is a shopping list");
		expectRefused("");
	}

	@Test
	public void wrapRawKeepsTheOriginalUntouched() throws IOException
	{
		String original = "[{\"id\":\"a\",\"kind\":\"DAILY\",\"source\":\"MANUAL\",\"resetClock\":\"LOCAL_MIDNIGHT\",\"futureField\":7}]";
		JsonObject wrapped = gson.fromJson(SaveCodec.wrapRaw(gson, original, 0, 99L), JsonObject.class);
		assertEquals(gson.fromJson(original, JsonElement.class), wrapped.get("goals"));
		assertEquals(0, wrapped.get("version").getAsInt());

		JsonObject damaged = gson.fromJson(SaveCodec.wrapRaw(gson, "[{broken", 0, 99L), JsonObject.class);
		assertEquals("[{broken", damaged.get("original").getAsString());
		assertEquals(0, damaged.getAsJsonArray("goals").size());
	}

	@Test
	public void upgradeFromVersionZeroKeepsGoals() throws IOException
	{
		List<Goal> goals = SaveCodec.readGoals(gson, previousVersionSave()).goals;
		SaveCodec.upgrade(goals, 0);
		assertEquals(3, goals.size());
	}

	private void expectRefused(String json)
	{
		try
		{
			SaveCodec.read(gson, json);
			fail("Should refuse: " + json);
		}
		catch (IllegalArgumentException expected)
		{
			assertFalse(expected.getMessage().isEmpty());
		}
	}

	private static Goal goal(String id, String name)
	{
		Goal g = new Goal();
		g.id = id;
		g.name = name;
		g.kind = GoalKind.DAILY;
		return g;
	}
}
