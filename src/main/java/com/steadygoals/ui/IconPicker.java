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

import com.steadygoals.util.Search;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import net.runelite.api.Skill;
import net.runelite.client.game.ItemManager;
import net.runelite.client.hiscore.HiscoreSkill;
import net.runelite.client.ui.ColorScheme;
import net.runelite.http.api.item.ItemPrice;

/**
 * Pick a goal's icon: a skill, a boss, or an item found by name.
 */
final class IconPicker
{
	/**
	 * Returned when the player chooses "Use default".
	 */
	static final String DEFAULT = "";

	private static final int COLUMNS = 6;
	private static final int MAX_ITEM_RESULTS = 60;

	private final GoalIcons icons;
	private final ItemManager itemManager;
	private final ItemNames itemNames;
	private final String current;
	private String chosen;
	private JLabel preview;

	private IconPicker(GoalIcons icons, ItemManager itemManager, ItemNames itemNames, String current)
	{
		this.icons = icons;
		this.itemManager = itemManager;
		this.itemNames = itemNames;
		this.current = current;
	}

	/**
	 * @param itemNames all item names (untradeables too), or null to search tradeable items only
	 * @return the chosen icon, {@link #DEFAULT} for the default, or null if cancelled
	 */
	private static final Skill[] SKILLS_TAB_ORDER = {
		Skill.ATTACK, Skill.HITPOINTS, Skill.MINING,
		Skill.STRENGTH, Skill.AGILITY, Skill.SMITHING,
		Skill.DEFENCE, Skill.HERBLORE, Skill.FISHING,
		Skill.RANGED, Skill.THIEVING, Skill.COOKING,
		Skill.PRAYER, Skill.CRAFTING, Skill.FIREMAKING,
		Skill.MAGIC, Skill.FLETCHING, Skill.WOODCUTTING,
		Skill.RUNECRAFT, Skill.SLAYER, Skill.FARMING,
		Skill.CONSTRUCTION, Skill.HUNTER, Skill.SAILING,
	};

	static String show(Component parent, GoalIcons icons, ItemManager itemManager, ItemNames itemNames, String current)
	{
		return new IconPicker(icons, itemManager, itemNames, current).show(parent);
	}

	private String show(Component parent)
	{
		chosen = current;

		JTabbedPane tabs = new JTabbedPane();
		// Same layout as the in-game skills tab: 3 columns, read across (S4).
		JPanel skills = new JPanel(new GridLayout(0, 3, 4, 4));
		for (Skill s : SKILLS_TAB_ORDER)
		{
			skills.add(choice(GoalIcons.skill(s), s.getName()));
		}
		skills.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
		// Keep the 3 columns at icon size instead of stretching across the window.
		JPanel skillsHolder = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		skillsHolder.add(skills);
		tabs.addTab("Skills", scroll(skillsHolder));

		tabs.addTab("Bosses", bossTab());
		tabs.addTab("Items", itemTab());
		JPanel game = grid();
		for (GoalIcons.GameIcon icon : GoalIcons.GameIcon.values())
		{
			game.add(choice(GoalIcons.sprite(icon), icon.toString()));
		}
		tabs.addTab("Icons", scroll(game));

		preview = new JLabel("Selected");
		preview.setIconTextGap(8);
		icons.apply(preview, current, false);
		JPanel top = new JPanel(new BorderLayout());
		top.add(preview, BorderLayout.WEST);

		JPanel content = new JPanel(new BorderLayout(0, 8));
		content.add(top, BorderLayout.NORTH);
		content.add(tabs, BorderLayout.CENTER);
		// Tall enough for all 8 rows of skills without scrolling (B11); about 48 px for the tab strip and borders.
		int needed = top.getPreferredSize().height + 8 + 48 + skillsHolder.getPreferredSize().height;
		content.setPreferredSize(new Dimension(300, Math.max(330, needed)));

		Object[] options = {"OK", "Use default", "Cancel"};
		int result = JOptionPane.showOptionDialog(parent, content, "Choose icon", JOptionPane.DEFAULT_OPTION,
			JOptionPane.PLAIN_MESSAGE, null, options, options[0]);
		if (result == 0)
		{
			return chosen;
		}
		if (result == 1)
		{
			return DEFAULT;
		}
		return null;
	}

	/**
	 * Every hiscore boss, with a box to search them by name.
	 */
	private JPanel bossTab()
	{
		JPanel bosses = grid();
		Map<String, JButton> buttons = new LinkedHashMap<>();
		for (HiscoreSkill b : GoalIcons.bosses())
		{
			JButton button = choice(GoalIcons.boss(b), b.getName());
			buttons.put(b.getName(), button);
			bosses.add(button);
		}
		JTextField search = new JTextField();
		search.setToolTipText("Type part of a boss name");
		Runnable filter = () ->
		{
			String text = search.getText().trim().toLowerCase(Locale.ROOT);
			bosses.removeAll();
			for (Map.Entry<String, JButton> e : buttons.entrySet())
			{
				if (Search.matches(e.getKey(), text))
				{
					bosses.add(e.getValue());
				}
			}
			bosses.revalidate();
			bosses.repaint();
		};
		Ui.onTextChange(search, filter);
		JPanel panel = new JPanel(new BorderLayout(0, 6));
		panel.add(search, BorderLayout.NORTH);
		panel.add(scroll(bosses), BorderLayout.CENTER);
		return panel;
	}

	private JPanel itemTab()
	{
		JTextField search = new JTextField();
		search.setToolTipText(itemNames == null ? "Type part of an item name (tradeable items)"
			: "Type part of an item name (all items, untradeables too)");
		JPanel results = grid();
		JLabel hint = new JLabel("Type an item name, e.g. \"rune\".");
		results.add(hint);

		Timer debounce = new Timer(250, e -> fillItems(results, search.getText().trim()));
		debounce.setRepeats(false);
		Ui.onTextChange(search, debounce::restart);

		JPanel panel = new JPanel(new BorderLayout(0, 6));
		panel.add(search, BorderLayout.NORTH);
		panel.add(scroll(results), BorderLayout.CENTER);
		return panel;
	}

	private void fillItems(JPanel results, String text)
	{
		if (itemNames != null && text.length() >= 2)
		{
			itemNames.search(text, MAX_ITEM_RESULTS, found ->
			{
				if (found.isEmpty())
				{
					// The game hasn't loaded its items yet: fall back to RuneLite's tradeable item search.
					fillTradeable(results, text);
					return;
				}
				results.removeAll();
				for (ItemNames.Item item : found)
				{
					results.add(choice(GoalIcons.item(item.id), item.name));
				}
				results.revalidate();
				results.repaint();
			});
			return;
		}
		fillTradeable(results, text);
	}

	private void fillTradeable(JPanel results, String text)
	{
		results.removeAll();
		if (text.length() >= 2)
		{
			List<ItemPrice> found = itemManager.search(text);
			found.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
			int shown = 0;
			for (ItemPrice item : found)
			{
				if (shown++ >= MAX_ITEM_RESULTS)
				{
					break;
				}
				results.add(choice(GoalIcons.item(item.getId()), item.getName()));
			}
			if (found.isEmpty())
			{
				results.add(new JLabel("No items found."));
			}
		}
		results.revalidate();
		results.repaint();
	}

	private static final Color HOVER = new Color(70, 70, 70);

	private JButton choice(String ref, String name)
	{
		JButton b = new JButton();
		b.setToolTipText(name);
		b.setFocusPainted(false);
		b.setPreferredSize(new Dimension(GoalIcons.SIZE + 12, GoalIcons.SIZE + 12));
		b.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		Color border = ref.equals(current) ? Color.WHITE : ColorScheme.DARK_GRAY_COLOR;
		b.setBorder(BorderFactory.createLineBorder(border));
		// S26: a light highlight under the mouse.
		b.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseEntered(MouseEvent e)
			{
				b.setBackground(HOVER);
				b.setBorder(BorderFactory.createLineBorder(ref.equals(current) ? Color.WHITE : ColorScheme.LIGHT_GRAY_COLOR));
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				b.setBackground(ColorScheme.DARKER_GRAY_COLOR);
				b.setBorder(BorderFactory.createLineBorder(border));
			}
		});
		JLabel holder = new JLabel();
		icons.apply(holder, ref, false);
		b.setIcon(holder.getIcon());
		// Icons that load later land on the holder label; copy them across when they do.
		holder.addPropertyChangeListener("icon", e -> SwingUtilities.invokeLater(() -> b.setIcon(holder.getIcon())));
		b.addActionListener(e ->
		{
			chosen = ref;
			preview.setText(name);
			preview.setIcon(b.getIcon());
		});
		return b;
	}

	private static JPanel grid()
	{
		JPanel p = new JPanel(new GridLayout(0, COLUMNS, 4, 4));
		p.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
		return p;
	}

	private static JScrollPane scroll(JPanel content)
	{
		JPanel wrap = new JPanel(new BorderLayout());
		wrap.add(content, BorderLayout.NORTH);
		JScrollPane sp = new JScrollPane(wrap, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
			ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		sp.getVerticalScrollBar().setUnitIncrement(16);
		return sp;
	}
}
