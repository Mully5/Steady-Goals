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

import com.steadygoals.model.GoalGroup;
import java.awt.Component;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/**
 * Group pop-ups: pick a group from a list (with a search box when there are many), or type a group name.
 */
final class GroupPicker
{
	private static final int SEARCH_FROM = 9;

	private GroupPicker()
	{
	}

	/**
	 * @param groups the groups in the order to list them (A to Z)
	 * @param onPick gets the picked group's id
	 */
	static void show(JComponent anchor, List<GoalGroup> groups, Consumer<String> onPick)
	{
		JPopupMenu menu = new JPopupMenu();
		JPanel items = new JPanel();
		items.setLayout(new BoxLayout(items, BoxLayout.Y_AXIS));
		JTextField search = new HintTextField("Search groups");
		Runnable fill = () ->
		{
			items.removeAll();
			String text = search.getText().trim().toLowerCase(Locale.ROOT);
			for (GoalGroup g : groups)
			{
				if (!text.isEmpty() && !g.name.toLowerCase(Locale.ROOT).contains(text))
				{
					continue;
				}
				JMenuItem mi = new JMenuItem(g.name);
				mi.addActionListener(e ->
				{
					menu.setVisible(false);
					onPick.accept(g.id);
				});
				items.add(mi);
			}
			items.revalidate();
			menu.pack();
		};
		boolean searchable = groups.size() >= SEARCH_FROM;
		if (searchable)
		{
			Ui.onTextChange(search, fill);
			menu.add(search);
		}
		menu.add(items);
		fill.run();
		menu.show(anchor, 0, anchor.getHeight());
		if (searchable)
		{
			SwingUtilities.invokeLater(search::requestFocusInWindow);
		}
	}

	/**
	 * Ask for a group name; returns null if cancelled. Refuses blanks and names already used.
	 */
	static String askName(Component parent, List<GoalGroup> groups, String current)
	{
		Object input = JOptionPane.showInputDialog(parent, "Group name:", current == null ? "New group" : "Rename group",
			JOptionPane.PLAIN_MESSAGE, null, null, current == null ? "" : current);
		if (input == null)
		{
			return null;
		}
		String name = input.toString().trim();
		if (name.isEmpty())
		{
			return null;
		}
		for (GoalGroup g : groups)
		{
			if (g.name.equalsIgnoreCase(name) && !name.equalsIgnoreCase(current == null ? "" : current))
			{
				JOptionPane.showMessageDialog(parent, "There's already a group called \"" + g.name + "\".",
					"Group name", JOptionPane.WARNING_MESSAGE);
				return null;
			}
		}
		return name;
	}
}
