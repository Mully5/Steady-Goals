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

import com.steadygoals.GoalTracker;
import com.steadygoals.SteadyGoalsConfig;
import com.steadygoals.SteadyGoalsPlugin;
import com.steadygoals.data.DataStatus;
import com.steadygoals.model.DailyPlan;
import com.steadygoals.model.Goal;
import com.steadygoals.model.GoalDraft;
import com.steadygoals.model.SortMode;
import com.steadygoals.model.TaskOrder;
import com.steadygoals.model.ViewMode;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.inject.Inject;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JToggleButton;
import javax.swing.border.EmptyBorder;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.PluginErrorPanel;

/**
 * Side panel with two tabs: Goals (active tasks) and Finished Archive.
 * Goals can be shown "By group" (collapsible groups) or "Unlocked" (one freely ordered list,
 * with done tasks collapsed at the bottom). Only touched on the Swing thread.
 */
public class SteadyGoalsPanel extends PluginPanel
{
	private final SteadyGoalsConfig config;
	private final GoalIcons icons;
	private final ItemManager itemManager;
	private final JPanel list = new JPanel();
	private final JButton addButton = new JButton("+ Add goal");
	private final JToggleButton goalsTab = new JToggleButton("Goals");
	private final JToggleButton archiveTab = new JToggleButton("Archive");
	private final JComboBox<ViewMode> viewBox = new JComboBox<>(ViewMode.values());
	private final JButton sortButton = new JButton("Sort ▾");
	private final JPanel controls = new JPanel(new BorderLayout(4, 0));
	private final JButton menuButton = new JButton("...");
	private final JPanel banner = new JPanel(new BorderLayout(0, 6));
	private final JLabel bannerText = new JLabel();
	private final JButton startFreshButton = new JButton("Start fresh");
	private final JButton dismissButton = new JButton("OK");
	private final JPanel bannerButtons = new JPanel(new GridLayout(1, 0, 4, 0));
	private SteadyGoalsPlugin plugin;

	/**
	 * Session-only UI state: expanded cards and collapsed groups. "Completed today" starts collapsed.
	 */
	private final Set<String> expanded = new HashSet<>();
	private final Set<TaskOrder.Group> collapsed = EnumSet.of(TaskOrder.Group.DONE);

	private boolean lastLoaded;
	private List<Goal> lastGoals = new ArrayList<>();
	private List<String> lastOrder = new ArrayList<>();
	private DataStatus lastStatus = DataStatus.OK;
	private boolean updatingControls;


	@Inject
	SteadyGoalsPanel(SteadyGoalsConfig config, GoalIcons icons, ItemManager itemManager)
	{
		this.config = config;
		this.icons = icons;
		this.itemManager = itemManager;

		setLayout(new BorderLayout(0, 8));
		setBorder(new EmptyBorder(10, 10, 10, 10));
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		JPanel top = new JPanel();
		top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
		top.setOpaque(false);

		JPanel header = new JPanel(new BorderLayout());
		header.setOpaque(false);
		JLabel title = new JLabel("Steady Goals");
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(Color.WHITE);
		header.add(title, BorderLayout.WEST);
		addButton.setFocusPainted(false);
		addButton.addActionListener(e ->
		{
			GoalDraft draft = GoalEditor.show(this, null, null, icons, itemManager);
			if (draft != null && plugin != null)
			{
				plugin.addGoal(draft);
			}
		});
		menuButton.setFocusPainted(false);
		menuButton.setMargin(new Insets(2, 4, 2, 4));
		addButton.setMargin(new Insets(2, 6, 2, 6));
		menuButton.setToolTipText("Export, import or restore your goals");
		menuButton.addActionListener(e -> showDataMenu());
		JPanel headerButtons = new JPanel(new BorderLayout(4, 0));
		headerButtons.setOpaque(false);
		headerButtons.add(addButton, BorderLayout.CENTER);
		headerButtons.add(menuButton, BorderLayout.EAST);
		header.add(headerButtons, BorderLayout.EAST);
		addTopRow(top, header);

		banner.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		banner.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createLineBorder(new Color(229, 57, 53)),
			new EmptyBorder(6, 6, 6, 6)));
		bannerText.setForeground(Color.WHITE);
		bannerText.setFont(FontManager.getRunescapeSmallFont());
		banner.add(bannerText, BorderLayout.CENTER);
		bannerButtons.setOpaque(false);
		startFreshButton.setFocusPainted(false);
		startFreshButton.setToolTipText("Start with an empty list. The unreadable data is kept as a backup.");
		startFreshButton.addActionListener(e -> confirmStartFresh());
		dismissButton.setFocusPainted(false);
		dismissButton.addActionListener(e ->
		{
			if (plugin != null)
			{
				plugin.dismissDataWarning();
			}
		});
		banner.add(bannerButtons, BorderLayout.SOUTH);
		banner.setVisible(false);
		addTopRow(top, banner);

		JPanel tabs = new JPanel(new GridLayout(1, 2, 0, 0));
		tabs.setOpaque(false);
		ButtonGroup tabGroup = new ButtonGroup();
		tabGroup.add(goalsTab);
		tabGroup.add(archiveTab);
		goalsTab.setSelected(true);
		styleTab(goalsTab);
		styleTab(archiveTab);
		archiveTab.setToolTipText("Finished Archive: completed goals and daily tasks you stopped");
		goalsTab.addActionListener(e -> redraw());
		archiveTab.addActionListener(e -> redraw());
		goalsTab.addItemListener(e -> styleTab(goalsTab));
		archiveTab.addItemListener(e -> styleTab(archiveTab));
		tabs.add(goalsTab);
		tabs.add(archiveTab);
		addTopRow(top, tabs);

		controls.setOpaque(false);
		viewBox.setToolTipText("By group: collapsible groups. Unlocked: move tasks anywhere.");
		viewBox.addActionListener(e ->
		{
			if (!updatingControls)
			{
				config.viewMode((ViewMode) viewBox.getSelectedItem());
				redraw();
			}
		});
		sortButton.setFocusPainted(false);
		sortButton.setToolTipText("Choose how tasks are ordered at the start of each day");
		sortButton.addActionListener(e -> showSortMenu());
		controls.add(viewBox, BorderLayout.CENTER);
		controls.add(sortButton, BorderLayout.EAST);
		addTopRow(top, controls);

		add(top, BorderLayout.NORTH);

		list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
		list.setOpaque(false);
		add(list, BorderLayout.CENTER);
	}

	public void setPlugin(SteadyGoalsPlugin plugin)
	{
		this.plugin = plugin;
	}

	public void rebuild(boolean loaded, List<Goal> goals, List<String> dayOrder, DataStatus status)
	{
		lastLoaded = loaded;
		lastGoals = goals;
		lastOrder = dayOrder;
		lastStatus = status == null ? DataStatus.OK : status;
		redraw();
	}

	private void redraw()
	{
		updatingControls = true;
		viewBox.setSelectedItem(config.viewMode());
		updatingControls = false;

		list.removeAll();
		addButton.setEnabled(lastLoaded && !lastStatus.readOnly);
		menuButton.setEnabled(lastLoaded);
		boolean showBanner = lastLoaded && lastStatus.warning != null;
		banner.setVisible(showBanner);
		if (showBanner)
		{
			bannerText.setText("<html><body style='width:150px'>" + escape(lastStatus.warning) + "</body></html>");
			// GridLayout counts hidden buttons, so add only the ones that apply.
			bannerButtons.removeAll();
			if (lastStatus.unreadable)
			{
				bannerButtons.add(startFreshButton);
			}
			if (!lastStatus.readOnly)
			{
				bannerButtons.add(dismissButton);
			}
			bannerButtons.setVisible(bannerButtons.getComponentCount() > 0);
		}
		boolean archiveView = archiveTab.isSelected();
		controls.setVisible(!archiveView);

		List<Goal> active = new ArrayList<>();
		List<Goal> archived = new ArrayList<>();
		for (Goal g : lastGoals)
		{
			(g.archived ? archived : active).add(g);
		}

		if (!lastLoaded)
		{
			showMessage("Log in to see your goals", "Goals are saved separately for each account.");
		}
		else if (lastStatus.unreadable)
		{
			// The banner explains; there's nothing to list.
		}
		else if (archiveView)
		{
			drawArchive(archived);
		}
		else if (active.isEmpty())
		{
			showMessage("No goals yet", "Click \"+ Add goal\" to plan a goal with a due date, or a task to do every day.");
		}
		else
		{
			drawGoals(active);
		}

		list.revalidate();
		list.repaint();
	}

	// ---------------------------------------------------------------- goals tab

	private void drawGoals(List<Goal> goals)
	{
		ViewMode view = config.viewMode();
		List<DailyPlan> plans = new ArrayList<>();
		for (Goal g : goals)
		{
			plans.add(DailyPlan.of(g, GoalTracker.todayFor(g)));
		}
		List<TaskOrder.Entry> ordered = TaskOrder.sort(goals, plans, lastOrder, view, config.sortMode(),
			LocalDate.now().toEpochDay());

		Set<String> ids = new HashSet<>();
		for (TaskOrder.Entry e : ordered)
		{
			ids.add(e.goal.id);
		}
		expanded.retainAll(ids);

		TaskOrder.Group currentHeader = null;
		boolean headerOpen = true;
		for (TaskOrder.Entry e : ordered)
		{
			// By group: a header for every group. Unlocked: only "Completed today" gets a header.
			TaskOrder.Group headerFor = view == ViewMode.BY_GROUP ? e.group : e.isDone() ? TaskOrder.Group.DONE : null;
			if (headerFor != null && headerFor != currentHeader)
			{
				currentHeader = headerFor;
				headerOpen = !collapsed.contains(headerFor);
				addGroupHeader(headerFor, count(ordered, headerFor, view), headerOpen);
			}
			if (headerFor != null && !headerOpen)
			{
				continue;
			}
			String id = e.goal.id;
			addCard(new GoalCard(e.goal, e.plan, config, plugin, icons, itemManager, expanded.contains(id),
				() -> toggleExpanded(id),
				delta -> move(ordered, id, delta, view)));
		}
	}

	private static int count(List<TaskOrder.Entry> ordered, TaskOrder.Group group, ViewMode view)
	{
		int n = 0;
		for (TaskOrder.Entry e : ordered)
		{
			if (view == ViewMode.BY_GROUP ? e.group == group : e.isDone() == (group == TaskOrder.Group.DONE))
			{
				n++;
			}
		}
		return n;
	}

	private void addGroupHeader(TaskOrder.Group group, int count, boolean open)
	{
		JLabel heading = new JLabel((open ? "▾ " : "▸ ") + group + " (" + count + ")");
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
				if (!collapsed.remove(group))
				{
					collapsed.add(group);
				}
				redraw();
			}
		});
		list.add(heading);
	}

	private void toggleExpanded(String id)
	{
		if (!expanded.remove(id))
		{
			expanded.add(id);
		}
		redraw();
	}

	private void move(List<TaskOrder.Entry> ordered, String id, int delta, ViewMode view)
	{
		List<String> ids = TaskOrder.move(ordered, id, delta, view);
		if (ids != null && plugin != null)
		{
			plugin.setDayOrder(ids);
		}
	}

	private void showSortMenu()
	{
		JPopupMenu menu = new JPopupMenu();
		ButtonGroup group = new ButtonGroup();
		for (SortMode mode : SortMode.values())
		{
			JRadioButtonMenuItem item = new JRadioButtonMenuItem(mode.toString(), mode == config.sortMode());
			item.addActionListener(e -> changeSort(mode));
			group.add(item);
			menu.add(item);
		}
		menu.show(sortButton, 0, sortButton.getHeight());
	}

	private void changeSort(SortMode mode)
	{
		if (mode == config.sortMode())
		{
			return;
		}
		if (!lastOrder.isEmpty())
		{
			int answer = JOptionPane.showConfirmDialog(this,
				"Changing the sort order will undo the moves you made with the arrows today.\nContinue?",
				"Change sort order", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
			if (answer != JOptionPane.OK_OPTION)
			{
				return;
			}
		}
		config.sortMode(mode);
		if (plugin != null)
		{
			plugin.clearDayOrder();
		}
		redraw();
	}

	// ---------------------------------------------------------------- archive tab

	private void drawArchive(List<Goal> archived)
	{
		if (archived.isEmpty())
		{
			showMessage("Nothing here yet", "Finished goals move here the day after they're completed. "
				+ "Daily tasks move here when you right-click them and choose \"Archive (stop repeating)\".");
			return;
		}
		archived.sort(Comparator.comparingLong((Goal g) -> g.archivedEpochDay).reversed());
		for (Goal g : archived)
		{
			String id = g.id;
			DailyPlan plan = DailyPlan.of(g, g.dayEpochDay);
			addCard(new GoalCard(g, plan, config, plugin, icons, itemManager, expanded.contains(id), () -> toggleExpanded(id), delta -> { }));
		}
	}

	// ---------------------------------------------------------------- data safety

	private void showDataMenu()
	{
		if (plugin != null)
		{
			DataMenu.show(menuButton, this, plugin);
		}
	}

	private void confirmStartFresh()
	{
		if (plugin != null)
		{
			DataMenu.confirmStartFresh(this, plugin);
		}
	}

	/**
	 * Flat tabs: the selected one is bright with a coloured underline, the other is dim.
	 */
	private void styleTab(JToggleButton tab)
	{
		boolean on = tab.isSelected();
		tab.setFocusPainted(false);
		tab.setContentAreaFilled(false);
		tab.setOpaque(false);
		tab.setFont(on ? FontManager.getRunescapeBoldFont() : FontManager.getRunescapeFont());
		tab.setForeground(on ? Color.WHITE : ColorScheme.LIGHT_GRAY_COLOR.darker());
		tab.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createMatteBorder(0, 0, on ? 2 : 1, 0, on ? config.goalColour() : ColorScheme.MEDIUM_GRAY_COLOR),
			new EmptyBorder(4, 0, on ? 3 : 4, 0)));
		tab.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
	}

	private static String escape(String text)
	{
		return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
	}

	// ---------------------------------------------------------------- helpers

	private static void addTopRow(JPanel top, JComponent row)
	{
		if (top.getComponentCount() > 0)
		{
			top.add(Box.createRigidArea(new Dimension(0, 6)));
		}
		row.setAlignmentX(Component.LEFT_ALIGNMENT);
		top.add(row);
	}

	private void addCard(Component card)
	{
		JPanel wrap = new JPanel(new BorderLayout());
		wrap.setOpaque(false);
		wrap.setAlignmentX(Component.LEFT_ALIGNMENT);
		wrap.add(card, BorderLayout.CENTER);
		wrap.setMaximumSize(new Dimension(Integer.MAX_VALUE, card.getPreferredSize().height));
		list.add(wrap);
		list.add(Box.createRigidArea(new Dimension(0, 6)));
	}

	private void showMessage(String title, String description)
	{
		PluginErrorPanel message = new PluginErrorPanel();
		message.setContent(title, description);
		message.setAlignmentX(Component.LEFT_ALIGNMENT);
		list.add(message);
	}
}
