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
import java.awt.BorderLayout;
import java.awt.Component;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/**
 * Asks for a new group name.
 */
final class GroupPicker
{
	private GroupPicker()
	{
	}

	/**
	 * Ask for a group name; returns null if cancelled. Refuses blanks and names already used.
	 */
	static String askName(Component parent, List<GoalGroup> groups, String current)
	{
		JTextField field = new JTextField(current == null ? "" : current, 16);
		JPanel panel = new JPanel(new BorderLayout(0, 4));
		JLabel caption = new JLabel("Group name");
		caption.setForeground(Modern.DIM_TEXT);
		panel.add(caption, BorderLayout.NORTH);
		panel.add(field, BorderLayout.CENTER);
		SwingUtilities.invokeLater(field::requestFocusInWindow);
		if (!Modern.ask(parent, current == null ? "New group" : "Rename group", panel, current == null ? "Add group" : "Rename"))
		{
			return null;
		}
		String name = field.getText().trim();
		if (name.isEmpty())
		{
			return null;
		}
		for (GoalGroup g : groups)
		{
			if (g.name.equalsIgnoreCase(name) && !name.equalsIgnoreCase(current == null ? "" : current))
			{
				Modern.message(parent, "Group name", "There's already a group called \"" + g.name + "\".");
				return null;
			}
		}
		return name;
	}
}
