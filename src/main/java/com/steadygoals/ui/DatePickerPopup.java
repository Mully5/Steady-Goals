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
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

/**
 * A small month calendar shown under a button. Days before {@code earliest} can't be picked.
 */
class DatePickerPopup extends JPopupMenu
{
	private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US);

	private final LocalDate earliest;
	private final LocalDate selected;
	private final Consumer<LocalDate> onPick;
	private final JPanel content = new JPanel(new BorderLayout(0, 4));
	private YearMonth showing;

	DatePickerPopup(LocalDate selected, LocalDate earliest, Consumer<LocalDate> onPick)
	{
		this.selected = selected;
		this.earliest = earliest;
		this.onPick = onPick;
		this.showing = YearMonth.from(selected != null ? selected : earliest);
		content.setBorder(new EmptyBorder(4, 4, 4, 4));
		add(content);
		build();
	}

	static void show(JComponent anchor, LocalDate selected, LocalDate earliest, Consumer<LocalDate> onPick)
	{
		new DatePickerPopup(selected, earliest, onPick).show(anchor, 0, anchor.getHeight());
	}

	private void build()
	{
		content.removeAll();

		JPanel header = new JPanel(new BorderLayout());
		JButton prev = small("<");
		prev.setEnabled(showing.isAfter(YearMonth.from(earliest)));
		prev.addActionListener(e ->
		{
			showing = showing.minusMonths(1);
			build();
		});
		JButton next = small(">");
		next.addActionListener(e ->
		{
			showing = showing.plusMonths(1);
			build();
		});
		JLabel title = new JLabel(MONTH.format(showing), SwingConstants.CENTER);
		header.add(prev, BorderLayout.WEST);
		header.add(title, BorderLayout.CENTER);
		header.add(next, BorderLayout.EAST);
		content.add(header, BorderLayout.NORTH);

		JPanel grid = new JPanel(new GridLayout(0, 7, 2, 2));
		DayOfWeek day = DayOfWeek.SUNDAY;
		for (int i = 0; i < 7; i++)
		{
			grid.add(new JLabel(day.getDisplayName(TextStyle.SHORT, Locale.US).substring(0, 2), SwingConstants.CENTER));
			day = day.plus(1);
		}
		int blanks = showing.atDay(1).getDayOfWeek().getValue() % 7; // Sunday first
		for (int i = 0; i < blanks; i++)
		{
			grid.add(new JLabel());
		}
		for (int d = 1; d <= showing.lengthOfMonth(); d++)
		{
			LocalDate date = showing.atDay(d);
			JButton b = small(Integer.toString(d));
			b.setEnabled(!date.isBefore(earliest));
			if (date.equals(selected))
			{
				b.setFont(b.getFont().deriveFont(Font.BOLD));
			}
			b.addActionListener(e ->
			{
				setVisible(false);
				onPick.accept(date);
			});
			grid.add(b);
		}
		content.add(grid, BorderLayout.CENTER);
		revalidate();
		repaint();
		pack();
	}

	private static JButton small(String text)
	{
		JButton b = new JButton(text);
		b.setMargin(new Insets(1, 2, 1, 2));
		b.setFocusPainted(false);
		return b;
	}
}
