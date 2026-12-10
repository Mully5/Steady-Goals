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

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * A searchable list of tick boxes, A to Z, used to choose a goal's groups or requirements.
 */
final class ChecklistDialog
{
	/**
	 * One choice: an id and the name shown.
	 */
	static final class Choice
	{
		final String id;
		final String name;

		Choice(String id, String name)
		{
			this.id = id;
			this.name = name;
		}
	}

	private ChecklistDialog()
	{
	}

	/**
	 * Show the list. Returns the ticked ids, or null if cancelled.
	 *
	 * @param check   called when a box is ticked; returns an error message to refuse it, or null to allow it
	 * @param addNew  optional "New..." button: returns a new choice (ticked straight away) or null; may be null
	 */
	static List<String> show(Component parent, String title, String empty, List<Choice> choices, Set<String> ticked,
		Function<List<String>, String> check, Supplier<Choice> addNew)
	{
		List<Choice> sorted = new ArrayList<>(choices);
		sorted.sort((a, b) -> a.name.compareToIgnoreCase(b.name));
		Map<String, JCheckBox> boxes = new LinkedHashMap<>();
		JPanel list = new JPanel();
		list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
		JTextField search = new JTextField(14);
		search.setToolTipText("Type to search");

		Runnable[] refill = new Runnable[1];
		refill[0] = () ->
		{
			list.removeAll();
			String text = search.getText().trim().toLowerCase(Locale.ROOT);
			for (Choice c : sorted)
			{
				JCheckBox box = boxes.computeIfAbsent(c.id, id ->
				{
					JCheckBox b = new JCheckBox(c.name, ticked.contains(id));
					b.addActionListener(e ->
					{
						if (b.isSelected() && check != null)
						{
							String error = check.apply(tickedIds(boxes));
							if (error != null)
							{
								b.setSelected(false);
								JOptionPane.showMessageDialog(list, error, title, JOptionPane.WARNING_MESSAGE);
							}
						}
					});
					return b;
				});
				if (text.isEmpty() || c.name.toLowerCase(Locale.ROOT).contains(text))
				{
					box.setAlignmentX(Component.LEFT_ALIGNMENT);
					list.add(box);
				}
			}
			if (list.getComponentCount() == 0)
			{
				list.add(new JLabel(sorted.isEmpty() ? empty : "No matches"));
			}
			list.revalidate();
			list.repaint();
		};
		search.getDocument().addDocumentListener(new DocumentListener()
		{
			@Override
			public void insertUpdate(DocumentEvent e)
			{
				refill[0].run();
			}

			@Override
			public void removeUpdate(DocumentEvent e)
			{
				refill[0].run();
			}

			@Override
			public void changedUpdate(DocumentEvent e)
			{
				refill[0].run();
			}
		});
		refill[0].run();

		JPanel panel = new JPanel(new BorderLayout(0, 6));
		JPanel top = new JPanel(new BorderLayout(6, 0));
		top.add(new JLabel("Search"), BorderLayout.WEST);
		top.add(search, BorderLayout.CENTER);
		panel.add(top, BorderLayout.NORTH);
		JScrollPane scroll = new JScrollPane(list);
		scroll.setPreferredSize(new Dimension(240, 220));
		scroll.getVerticalScrollBar().setUnitIncrement(16);
		panel.add(scroll, BorderLayout.CENTER);
		if (addNew != null)
		{
			JButton newButton = new JButton("New group...");
			newButton.addActionListener(e ->
			{
				Choice c = addNew.get();
				if (c != null)
				{
					sorted.add(c);
					sorted.sort((a, b) -> a.name.compareToIgnoreCase(b.name));
					ticked.add(c.id);
					search.setText("");
					refill[0].run();
				}
			});
			panel.add(newButton, BorderLayout.SOUTH);
		}

		int answer = JOptionPane.showConfirmDialog(parent, panel, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
		return answer == JOptionPane.OK_OPTION ? tickedIds(boxes) : null;
	}

	private static List<String> tickedIds(Map<String, JCheckBox> boxes)
	{
		List<String> ids = new ArrayList<>();
		for (Map.Entry<String, JCheckBox> e : boxes.entrySet())
		{
			if (e.getValue().isSelected())
			{
				ids.add(e.getKey());
			}
		}
		return ids;
	}
}
