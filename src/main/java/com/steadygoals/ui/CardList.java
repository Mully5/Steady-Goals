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

import com.steadygoals.model.TaskOrder;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.components.PluginErrorPanel;

/**
 * The panel's list of cards, section headers and messages. Cards can be dragged within their own section:
 * a line shows where one will land, and the list scrolls near the edges.
 */
final class CardList extends JPanel
{
	private final Supplier<Color> lineColour;
	private final List<Slot> slots = new ArrayList<>();
	private int indicatorY = -1;

	/**
	 * @param lineColour colour of the drop line (the goal colour, which can change in the settings)
	 */
	CardList(Supplier<Color> lineColour)
	{
		this.lineColour = lineColour;
		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		setOpaque(false);
	}

	void clear()
	{
		removeAll();
		slots.clear();
		// Same gap above the top card as between cards, so the drop line there doesn't sit on its border (B5).
		add(Box.createRigidArea(new Dimension(0, 6)));
	}

	/**
	 * @param section the card's section, or null if it can't be dragged (Archive)
	 */
	void addCard(GoalCard card, TaskOrder.Section section)
	{
		JPanel wrap = new JPanel(new BorderLayout());
		wrap.setOpaque(false);
		wrap.setAlignmentX(Component.LEFT_ALIGNMENT);
		wrap.add(card, BorderLayout.CENTER);
		wrap.setMaximumSize(new Dimension(Integer.MAX_VALUE, card.getPreferredSize().height));
		add(wrap);
		add(Box.createRigidArea(new Dimension(0, 6)));
		slots.add(new Slot(card, wrap, section));
	}

	/**
	 * A collapsible section header ("▾ Future (3)"). Clicking it runs {@code onToggle}.
	 */
	void addHeader(String text, boolean open, Runnable onToggle)
	{
		JLabel heading = new JLabel((open ? "▾ " : "▸ ") + text);
		heading.setFont(FontManager.getRunescapeSmallFont());
		heading.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		heading.setBorder(new EmptyBorder(4, 0, 4, 0));
		heading.setAlignmentX(Component.LEFT_ALIGNMENT);
		heading.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		heading.setToolTipText(open ? "Collapse" : "Expand");
		heading.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseReleased(MouseEvent e)
			{
				onToggle.run();
			}
		});
		add(heading);
	}

	void addMessage(String title, String description)
	{
		PluginErrorPanel message = new PluginErrorPanel();
		message.setContent(title, description);
		message.setAlignmentX(Component.LEFT_ALIGNMENT);
		add(message);
	}

	/**
	 * Drag handling for cards drawn from {@code all} (the full order, hidden tasks included). A drop saves the new
	 * order through {@code saveOrder}.
	 */
	GoalCard.DragListener dragger(List<TaskOrder.Entry> all, Consumer<List<String>> saveOrder)
	{
		return new GoalCard.DragListener()
		{
			@Override
			public void dragged(GoalCard card, MouseEvent e)
			{
				Point p = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), CardList.this);
				Drop drop = dropAt(card, p.y);
				indicatorY = drop == null ? -1 : drop.lineY;
				repaint();
				scrollRectToVisible(new Rectangle(0, p.y - 30, 1, 60));
			}

			@Override
			public void dropped(GoalCard card, MouseEvent e)
			{
				Point p = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), CardList.this);
				Drop drop = dropAt(card, p.y);
				indicatorY = -1;
				repaint();
				if (drop == null)
				{
					return;
				}
				// Dropped after the last visible task of the section: land just after it in the full order.
				String before = drop.beforeId != null ? drop.beforeId : TaskOrder.idAfter(all, drop.afterId);
				if (!card.goalId().equals(before))
				{
					saveOrder.accept(TaskOrder.moveBefore(all, card.goalId(), before));
				}
			}
		};
	}

	private Drop dropAt(GoalCard card, int y)
	{
		Slot from = slotFor(card);
		if (from == null || from.section == null)
		{
			return null;
		}
		List<Slot> same = new ArrayList<>();
		for (Slot s : slots)
		{
			if (s.section == from.section)
			{
				same.add(s);
			}
		}
		for (Slot s : same)
		{
			Rectangle r = s.wrap.getBounds();
			if (y < r.y + r.height / 2)
			{
				// Middle of the gap above the card; the list starts with a gap too, so this works for the top card (B5).
				return new Drop(s.id, null, Math.max(1, r.y - 3));
			}
		}
		Slot last = same.get(same.size() - 1);
		Rectangle r = last.wrap.getBounds();
		return new Drop(null, last.id, r.y + r.height + 3);
	}

	private Slot slotFor(GoalCard card)
	{
		for (Slot s : slots)
		{
			if (s.card == card)
			{
				return s;
			}
		}
		return null;
	}

	@Override
	public void paint(Graphics g)
	{
		super.paint(g);
		if (indicatorY >= 0)
		{
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setColor(lineColour.get());
			g2.setStroke(new BasicStroke(2f));
			g2.drawLine(2, indicatorY, getWidth() - 3, indicatorY);
			g2.dispose();
		}
	}

	private static final class Drop
	{
		final String beforeId;
		final String afterId;
		final int lineY;

		Drop(String beforeId, String afterId, int lineY)
		{
			this.beforeId = beforeId;
			this.afterId = afterId;
			this.lineY = lineY;
		}
	}

	private static final class Slot
	{
		final GoalCard card;
		final JPanel wrap;
		final TaskOrder.Section section;
		final String id;

		Slot(GoalCard card, JPanel wrap, TaskOrder.Section section)
		{
			this.card = card;
			this.wrap = wrap;
			this.section = section;
			this.id = card.goalId();
		}
	}
}
