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

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.api.ItemComposition;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.game.ItemManager;

/**
 * Item names for the icon picker, untradeable items included (RuneLite's own item search only has tradeable ones).
 * The list is made once, on the client thread, the first time it's needed; searches then run on the Swing thread.
 */
@Singleton
public class ItemNames
{
	/**
	 * One item that can be picked as an icon.
	 */
	static final class Item
	{
		final int id;
		final String name;
		final String lower;

		Item(int id, String name)
		{
			this.id = id;
			this.name = name;
			this.lower = name.toLowerCase(Locale.ROOT);
		}
	}

	private final Client client;
	private final ClientThread clientThread;
	private final ItemManager itemManager;
	private volatile List<Item> all;
	private boolean building;

	@Inject
	ItemNames(Client client, ClientThread clientThread, ItemManager itemManager)
	{
		this.client = client;
		this.clientThread = clientThread;
		this.itemManager = itemManager;
	}

	/**
	 * Items whose name contains {@code text}, A to Z, at most {@code max}. {@code done} runs on the Swing thread,
	 * with an empty list if the game isn't loaded yet.
	 */
	void search(String text, int max, Consumer<List<Item>> done)
	{
		List<Item> list = all;
		if (list != null)
		{
			done.accept(filter(list, text, max));
			return;
		}
		clientThread.invokeLater(() ->
		{
			if (all == null && !building && client.getItemCount() > 0)
			{
				building = true;
				all = build();
				building = false;
			}
			List<Item> ready = all;
			List<Item> found = ready == null ? Collections.emptyList() : filter(ready, text, max);
			SwingUtilities.invokeLater(() -> done.accept(found));
		});
	}

	private List<Item> build()
	{
		List<Item> list = new ArrayList<>();
		Set<String> seen = new HashSet<>();
		for (int id = 0; id < client.getItemCount(); id++)
		{
			ItemComposition c = itemManager.getItemComposition(id);
			// Skip noted copies, bank placeholders, unnamed items and repeats of the same name.
			if (c == null || c.getNote() != -1 || c.getPlaceholderTemplateId() != -1)
			{
				continue;
			}
			String name = c.getName();
			if (name == null || name.isEmpty() || name.equalsIgnoreCase("null") || !seen.add(name.toLowerCase(Locale.ROOT)))
			{
				continue;
			}
			list.add(new Item(id, name));
		}
		list.sort((a, b) -> a.name.compareToIgnoreCase(b.name));
		return list;
	}

	private static List<Item> filter(List<Item> list, String text, int max)
	{
		String needle = text.trim().toLowerCase(Locale.ROOT);
		List<Item> found = new ArrayList<>();
		for (Item item : list)
		{
			if (item.lower.contains(needle))
			{
				found.add(item);
				if (found.size() >= max)
				{
					break;
				}
			}
		}
		return found;
	}
}
