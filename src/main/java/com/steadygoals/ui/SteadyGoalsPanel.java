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
import com.steadygoals.model.GoalGroup;
import com.steadygoals.model.HomeFilter;
import com.steadygoals.model.ResetClock;
import com.steadygoals.model.SourceType;
import com.steadygoals.model.TaskOrder;
import com.steadygoals.model.TogStatus;
import com.steadygoals.util.OsrsFormat;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import javax.inject.Inject;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import net.runelite.api.Skill;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.PluginErrorPanel;

/**
 * Side panel with four tabs: Home (every task, hand-arranged, with a filter and search), Groups (one group at a time),
 * Archive (Finished and Missed) and ToG (Tears of Guthix helper). Only touched on the Swing thread.
 * <p>
 * Tasks finished while the panel is closed stay where they were until it's opened; then they celebrate and move to
 * "Completed today". Only the on-screen move waits: the saved data is updated straight away.
 */
public class SteadyGoalsPanel extends PluginPanel
{
	private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("EEE MMM d", Locale.US);

	private enum Tab
	{
		HOME, GROUPS, ARCHIVE, TOG
	}

	private final SteadyGoalsConfig config;
	private final GoalIcons icons;
	private final ItemManager itemManager;
	private final CardList list = new CardList();
	private final JButton addButton = new JButton("+ Add goal");
	private final JToggleButton homeTab = new JToggleButton("Home");
	private final JToggleButton groupsTab = new JToggleButton("Groups");
	private final JToggleButton archiveTab = new JToggleButton("Archive");
	private final JToggleButton togTab = new JToggleButton("ToG");
	private final JPanel homeControls = new JPanel(new BorderLayout(4, 0));
	private final JTextField searchField = new HintTextField("Search");
	private final JButton filterButton = new JButton("All ▾");
	private final JPanel groupControls = new JPanel(new BorderLayout(4, 0));
	private final JButton groupButton = new JButton();
	private final JButton groupMenuButton = new JButton("...");
	private final JButton menuButton = new JButton("...");
	private final JPanel banner = new JPanel(new BorderLayout(0, 6));
	private final JLabel bannerText = new JLabel();
	private final JButton startFreshButton = new JButton("Start fresh");
	private final JButton dismissButton = new JButton("OK");
	private final JPanel bannerButtons = new JPanel(new GridLayout(1, 0, 4, 0));
	private final Timer celebrationTimer = new Timer(40, e -> tickCelebration());
	private SteadyGoalsPlugin plugin;

	/**
	 * Session-only UI state: expanded cards, collapsed sections ("tab:section") and the group being shown.
	 */
	private final Set<String> expanded = new HashSet<>();
	private final Set<String> collapsed = new HashSet<>();
	private String selectedGroup;

	/**
	 * Celebration state: tasks already shown as done, tasks held in place until they can celebrate,
	 * and when each running celebration started.
	 */
	private final Set<String> shownDone = new HashSet<>();
	private final Set<String> holdBack = new HashSet<>();
	private final Map<String, Long> celebrating = new HashMap<>();
	private final Map<String, GoalCard> cardsById = new HashMap<>();
	private boolean seenFirstLoad;
	private boolean active;

	private boolean lastLoaded;
	private List<Goal> lastGoals = new ArrayList<>();
	private List<String> lastOrder = new ArrayList<>();
	private List<GoalGroup> lastGroups = new ArrayList<>();
	private DataStatus lastStatus = DataStatus.OK;
	private TogStatus lastTog = new TogStatus();
	private CardContext ctx;

	@Inject
	SteadyGoalsPanel(SteadyGoalsConfig config, GoalIcons icons, ItemManager itemManager)
	{
		this.config = config;
		this.icons = icons;
		this.itemManager = itemManager;
		collapsed.add(key(Tab.HOME, TaskOrder.Section.DONE.name()));
		collapsed.add(key(Tab.GROUPS, TaskOrder.Section.DONE.name()));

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
			GoalEditor.Preset preset = null;
			if (currentTab() == Tab.GROUPS && selectedGroup != null)
			{
				preset = new GoalEditor.Preset();
				preset.groupId = selectedGroup;
			}
			openEditor(preset);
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

		JPanel tabs = new JPanel(new GridLayout(1, 4, 0, 0));
		tabs.setOpaque(false);
		ButtonGroup tabGroup = new ButtonGroup();
		for (JToggleButton tab : new JToggleButton[]{homeTab, groupsTab, archiveTab, togTab})
		{
			tabGroup.add(tab);
			tab.addActionListener(e -> redraw());
			tab.addItemListener(e -> styleTab(tab));
			tabs.add(tab);
		}
		homeTab.setSelected(true);
		for (JToggleButton tab : new JToggleButton[]{homeTab, groupsTab, archiveTab, togTab})
		{
			styleTab(tab);
		}
		homeTab.setToolTipText("Every task. Drag cards to arrange them.");
		groupsTab.setToolTipText("Your groups, one at a time");
		archiveTab.setToolTipText("Finished and missed goals, and daily tasks you stopped");
		togTab.setToolTipText("Tears of Guthix: which skill it will train, and when you can go next");
		addTopRow(top, tabs);

		homeControls.setOpaque(false);
		searchField.setToolTipText("Search by name or by what a task tracks (skill, boss, points...)");
		searchField.getDocument().addDocumentListener(new DocumentListener()
		{
			@Override
			public void insertUpdate(DocumentEvent e)
			{
				redraw();
			}

			@Override
			public void removeUpdate(DocumentEvent e)
			{
				redraw();
			}

			@Override
			public void changedUpdate(DocumentEvent e)
			{
				redraw();
			}
		});
		filterButton.setFocusPainted(false);
		filterButton.setMargin(new Insets(2, 6, 2, 6));
		filterButton.setToolTipText("Show only some tasks. Remembered after closing RuneLite.");
		filterButton.addActionListener(e -> showFilterMenu());
		homeControls.add(searchField, BorderLayout.CENTER);
		homeControls.add(filterButton, BorderLayout.EAST);
		addTopRow(top, homeControls);

		groupControls.setOpaque(false);
		groupButton.setFocusPainted(false);
		groupButton.setToolTipText("Pick a group to show");
		groupButton.addActionListener(e -> showGroupPicker(groupButton, id ->
		{
			selectedGroup = id;
			redraw();
		}));
		groupMenuButton.setFocusPainted(false);
		groupMenuButton.setMargin(new Insets(2, 4, 2, 4));
		groupMenuButton.setToolTipText("New, rename or delete a group");
		groupMenuButton.addActionListener(e -> showGroupMenu());
		groupControls.add(groupButton, BorderLayout.CENTER);
		groupControls.add(groupMenuButton, BorderLayout.EAST);
		addTopRow(top, groupControls);

		add(top, BorderLayout.NORTH);

		list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
		list.setOpaque(false);
		add(list, BorderLayout.CENTER);
	}

	public void setPlugin(SteadyGoalsPlugin plugin)
	{
		this.plugin = plugin;
	}

	@Override
	public void onActivate()
	{
		active = true;
		redraw();
	}

	@Override
	public void onDeactivate()
	{
		active = false;
	}

	public void rebuild(boolean loaded, List<Goal> goals, List<String> order, List<GoalGroup> groups, DataStatus status,
		TogStatus tog)
	{
		if (loaded != lastLoaded)
		{
			// New account or logged out: start the celebration state afresh.
			seenFirstLoad = false;
			shownDone.clear();
			holdBack.clear();
			celebrating.clear();
		}
		lastLoaded = loaded;
		lastGoals = goals == null ? new ArrayList<>() : goals;
		lastOrder = order == null ? new ArrayList<>() : order;
		lastGroups = groups == null ? new ArrayList<>() : groups;
		lastStatus = status == null ? DataStatus.OK : status;
		lastTog = tog == null ? new TogStatus() : tog;
		redraw();
	}

	/**
	 * Called from the Skills tab right-click: open the add form with that skill picked.
	 */
	public void addGoalFor(Skill skill)
	{
		if (!lastLoaded || lastStatus.readOnly)
		{
			return;
		}
		homeTab.setSelected(true);
		redraw();
		GoalEditor.Preset preset = new GoalEditor.Preset();
		preset.source = SourceType.SKILL_XP;
		preset.skill = skill;
		openEditor(preset);
	}

	private void openEditor(GoalEditor.Preset preset)
	{
		GoalDraft draft = GoalEditor.show(this, null, null, context(), preset);
		if (draft != null && plugin != null)
		{
			plugin.addGoal(draft);
		}
	}

	private Tab currentTab()
	{
		if (groupsTab.isSelected())
		{
			return Tab.GROUPS;
		}
		if (archiveTab.isSelected())
		{
			return Tab.ARCHIVE;
		}
		return togTab.isSelected() ? Tab.TOG : Tab.HOME;
	}

	private CardContext context()
	{
		if (ctx == null)
		{
			ctx = new CardContext(config, plugin, icons, itemManager, lastGoals, lastGroups);
		}
		return ctx;
	}

	private void redraw()
	{
		ctx = null;
		list.removeAll();
		list.slots.clear();
		cardsById.clear();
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
		Tab tab = currentTab();
		homeControls.setVisible(tab == Tab.HOME && lastLoaded);
		groupControls.setVisible(tab == Tab.GROUPS && lastLoaded);

		updateCelebrationState(tab);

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
		else if (tab == Tab.TOG)
		{
			drawTog();
		}
		else if (tab == Tab.ARCHIVE)
		{
			drawArchive(archived);
		}
		else if (tab == Tab.GROUPS)
		{
			drawGroups(active);
		}
		else if (active.isEmpty())
		{
			showMessage("No goals yet", "Click \"+ Add goal\" to plan a goal, or a task to do every day.");
		}
		else
		{
			drawHome(active);
		}

		list.revalidate();
		list.repaint();
	}

	// ---------------------------------------------------------------- celebration

	/**
	 * Work out which tasks just became done. They celebrate now if the panel is open on Home or Groups;
	 * otherwise they stay where they were until it is.
	 */
	private void updateCelebrationState(Tab tab)
	{
		if (!lastLoaded)
		{
			return;
		}
		Set<String> doneNow = new HashSet<>();
		for (Goal g : lastGoals)
		{
			if (!g.archived && TaskOrder.sectionOf(g, DailyPlan.of(g, GoalTracker.todayFor(g))) == TaskOrder.Section.DONE)
			{
				doneNow.add(g.id);
			}
		}
		if (!seenFirstLoad)
		{
			seenFirstLoad = true;
			shownDone.clear();
			shownDone.addAll(doneNow);
			return;
		}
		// Undone (a new day, or Undo): forget them.
		shownDone.retainAll(doneNow);
		holdBack.retainAll(doneNow);
		celebrating.keySet().retainAll(doneNow);
		for (String id : doneNow)
		{
			if (!shownDone.contains(id))
			{
				holdBack.add(id);
			}
		}
		boolean canCelebrate = active && isShowing() && (tab == Tab.HOME || tab == Tab.GROUPS);
		if (canCelebrate)
		{
			long now = System.currentTimeMillis();
			for (String id : holdBack)
			{
				celebrating.putIfAbsent(id, now);
			}
			if (!celebrating.isEmpty() && !celebrationTimer.isRunning())
			{
				celebrationTimer.start();
			}
		}
	}

	private void tickCelebration()
	{
		long now = System.currentTimeMillis();
		boolean finished = false;
		for (Map.Entry<String, Long> e : new ArrayList<>(celebrating.entrySet()))
		{
			if (now - e.getValue() > GoalCard.CELEBRATE_MS)
			{
				celebrating.remove(e.getKey());
				holdBack.remove(e.getKey());
				shownDone.add(e.getKey());
				finished = true;
			}
			else
			{
				GoalCard card = cardsById.get(e.getKey());
				if (card != null)
				{
					card.repaint();
				}
			}
		}
		if (celebrating.isEmpty())
		{
			celebrationTimer.stop();
		}
		if (finished)
		{
			redraw();
		}
	}

	// ---------------------------------------------------------------- home tab

	private List<TaskOrder.Entry> orderedEntries(List<Goal> goals)
	{
		List<DailyPlan> plans = new ArrayList<>();
		for (Goal g : goals)
		{
			plans.add(DailyPlan.of(g, GoalTracker.todayFor(g)));
		}
		return TaskOrder.order(goals, plans, lastOrder, holdBack);
	}

	private void drawHome(List<Goal> goals)
	{
		String filter = config.homeFilter();
		if (filter != null && filter.startsWith(HomeFilter.GROUP_PREFIX) && groupName(filter.substring(HomeFilter.GROUP_PREFIX.length())) == null)
		{
			filter = HomeFilter.ALL;
		}
		filterButton.setText(HomeFilter.label(filter, filter.startsWith(HomeFilter.GROUP_PREFIX)
			? groupName(filter.substring(HomeFilter.GROUP_PREFIX.length())) : null) + " ▾");
		List<TaskOrder.Entry> all = orderedEntries(goals);
		List<TaskOrder.Entry> shown = new ArrayList<>();
		long today = LocalDate.now().toEpochDay();
		for (TaskOrder.Entry e : all)
		{
			if (HomeFilter.matches(e.goal, filter, searchField.getText(), today, config.longTermDays()))
			{
				shown.add(e);
			}
		}
		if (shown.isEmpty())
		{
			showMessage("Nothing matches", "Try another filter, or clear the search.");
			return;
		}
		drawSections(Tab.HOME, all, shown);
	}

	/**
	 * Draw the visible entries in their sections (active tasks without a header, then Future, Locked and
	 * Completed today, each collapsible). Moves are worked out against the full order so hidden tasks keep their places.
	 */
	private void drawSections(Tab tab, List<TaskOrder.Entry> all, List<TaskOrder.Entry> shown)
	{
		Set<String> ids = new HashSet<>();
		for (TaskOrder.Entry e : all)
		{
			ids.add(e.goal.id);
		}
		expanded.retainAll(ids);

		TaskOrder.Section current = null;
		boolean open = true;
		for (TaskOrder.Entry e : shown)
		{
			if (e.section != current)
			{
				current = e.section;
				open = true;
				if (current != TaskOrder.Section.ACTIVE)
				{
					String k = key(tab, current.name());
					open = !collapsed.contains(k);
					addHeader(current + " (" + count(shown, current) + ")" + sectionNote(shown, current), k, open);
				}
			}
			if (!open)
			{
				continue;
			}
			String id = e.goal.id;
			TaskOrder.Section section = e.section;
			GoalCard.Hooks hooks = new GoalCard.Hooks();
			hooks.moveToEdge = top -> moveToEdge(all, shown, id, section, top);
			hooks.drag = new Dragger(all, shown);
			Long start = celebrating.get(id);
			hooks.celebrateStart = start == null ? 0 : start;
			GoalCard card = new GoalCard(e.goal, e.plan, context(), expanded.contains(id), () -> toggleExpanded(id), hooks);
			cardsById.put(id, card);
			addCard(card, section);
		}
	}

	private static int count(List<TaskOrder.Entry> entries, TaskOrder.Section section)
	{
		int n = 0;
		for (TaskOrder.Entry e : entries)
		{
			if (e.section == section)
			{
				n++;
			}
		}
		return n;
	}

	/**
	 * Future's header shows how far along its goals are overall.
	 */
	private static String sectionNote(List<TaskOrder.Entry> entries, TaskOrder.Section section)
	{
		if (section != TaskOrder.Section.FUTURE)
		{
			return "";
		}
		long percentSum = 0;
		int n = 0;
		for (TaskOrder.Entry e : entries)
		{
			Goal g = e.goal;
			if (e.section != section || !g.hasValue() || g.source == SourceType.COMPLETION)
			{
				continue;
			}
			long span = Math.max(1, g.target - g.startValue);
			percentSum += Math.max(0, Math.min(span, g.currentValue - g.startValue)) * 100 / span;
			n++;
		}
		return n == 0 ? "" : " · " + (percentSum / n) + "% overall";
	}

	private void moveToEdge(List<TaskOrder.Entry> all, List<TaskOrder.Entry> shown, String id, TaskOrder.Section section,
		boolean top)
	{
		List<TaskOrder.Entry> same = new ArrayList<>();
		for (TaskOrder.Entry e : shown)
		{
			if (e.section == section && !e.goal.id.equals(id))
			{
				same.add(e);
			}
		}
		if (same.isEmpty())
		{
			return;
		}
		String before = top ? same.get(0).goal.id : afterLast(all, same.get(same.size() - 1).goal.id);
		saveOrder(TaskOrder.moveBefore(all, id, before));
	}

	/**
	 * The id that follows the given one in the full order, or null if it's last.
	 */
	private static String afterLast(List<TaskOrder.Entry> all, String id)
	{
		for (int i = 0; i < all.size() - 1; i++)
		{
			if (all.get(i).goal.id.equals(id))
			{
				return all.get(i + 1).goal.id;
			}
		}
		return null;
	}

	private void saveOrder(List<String> ids)
	{
		if (ids != null && plugin != null)
		{
			plugin.setOrder(ids);
		}
	}

	private void addHeader(String text, String collapseKey, boolean open)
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
				if (!collapsed.remove(collapseKey))
				{
					collapsed.add(collapseKey);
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

	private static String key(Tab tab, String section)
	{
		return tab.name() + ":" + section;
	}

	private void showFilterMenu()
	{
		String current = config.homeFilter();
		JPopupMenu menu = new JPopupMenu();
		ButtonGroup group = new ButtonGroup();
		String[][] items = {
			{HomeFilter.ALL}, {HomeFilter.FAVORITES}, {HomeFilter.LONG_TERM}, null,
			{HomeFilter.SKILLS}, {HomeFilter.BOSSES}, {HomeFilter.POINTS}, {HomeFilter.GAME_DAILIES},
			{HomeFilter.MANUAL}, {HomeFilter.DAILY_TASKS},
		};
		for (String[] item : items)
		{
			if (item == null)
			{
				menu.addSeparator();
				continue;
			}
			String f = item[0];
			String label = HomeFilter.label(f, null);
			if (f.equals(HomeFilter.LONG_TERM))
			{
				label += " (due in more than " + config.longTermDays() + " d, or no date)";
			}
			JRadioButtonMenuItem mi = new JRadioButtonMenuItem(label, f.equals(current));
			mi.addActionListener(e -> setFilter(f));
			group.add(mi);
			menu.add(mi);
		}
		menu.addSeparator();
		JMenu groups = new JMenu("Group");
		if (lastGroups.isEmpty())
		{
			JMenuItem none = new JMenuItem("No groups yet");
			none.setEnabled(false);
			groups.add(none);
		}
		for (GoalGroup g : sortedGroups())
		{
			String f = HomeFilter.GROUP_PREFIX + g.id;
			JRadioButtonMenuItem mi = new JRadioButtonMenuItem(g.name, f.equals(current));
			mi.addActionListener(e -> setFilter(f));
			group.add(mi);
			groups.add(mi);
		}
		menu.add(groups);
		menu.show(filterButton, 0, filterButton.getHeight());
	}

	private void setFilter(String filter)
	{
		config.homeFilter(filter);
		redraw();
	}

	// ---------------------------------------------------------------- groups tab

	private List<GoalGroup> sortedGroups()
	{
		List<GoalGroup> sorted = new ArrayList<>(lastGroups);
		sorted.sort((a, b) -> a.name.compareToIgnoreCase(b.name));
		return sorted;
	}

	private String groupName(String id)
	{
		for (GoalGroup g : lastGroups)
		{
			if (g.id.equals(id))
			{
				return g.name;
			}
		}
		return null;
	}

	private void drawGroups(List<Goal> activeGoals)
	{
		List<GoalGroup> groups = sortedGroups();
		if (selectedGroup != null && groupName(selectedGroup) == null)
		{
			selectedGroup = null;
		}
		if (selectedGroup == null && !groups.isEmpty())
		{
			selectedGroup = groups.get(0).id;
		}
		groupButton.setText((selectedGroup == null ? "No groups" : groupName(selectedGroup)) + "  ▾");
		groupButton.setEnabled(!groups.isEmpty());
		if (selectedGroup == null)
		{
			showMessage("No groups yet", "Click \"...\" > New group, or choose groups when you add or edit a goal. "
				+ "A goal can be in more than one group.");
			return;
		}
		int total = 0;
		int done = 0;
		for (Goal g : lastGoals)
		{
			if (!g.groupIds().contains(selectedGroup))
			{
				continue;
			}
			total++;
			if (g.archived || g.isComplete()
				|| TaskOrder.sectionOf(g, DailyPlan.of(g, GoalTracker.todayFor(g))) == TaskOrder.Section.DONE)
			{
				done++;
			}
		}
		JLabel summary = new JLabel(done + " / " + total + " done");
		summary.setFont(FontManager.getRunescapeBoldFont());
		summary.setForeground(total > 0 && done == total ? config.aheadColour() : Color.WHITE);
		summary.setBorder(new EmptyBorder(0, 2, 6, 0));
		summary.setAlignmentX(Component.LEFT_ALIGNMENT);
		list.add(summary);

		List<TaskOrder.Entry> all = orderedEntries(activeGoals);
		List<TaskOrder.Entry> shown = new ArrayList<>();
		for (TaskOrder.Entry e : all)
		{
			if (e.goal.groupIds().contains(selectedGroup))
			{
				shown.add(e);
			}
		}
		if (shown.isEmpty())
		{
			showMessage(total > 0 ? "All archived" : "No goals in this group", total > 0
				? "Every goal in this group is in the Archive."
				: "Edit a goal and pick this group under \"Groups\", or click \"+ Add goal\".");
			return;
		}
		drawSections(Tab.GROUPS, all, shown);
	}

	/**
	 * A–Z list of groups to pick from, with a search box when there are many.
	 */
	private void showGroupPicker(JComponent anchor, Consumer<String> onPick)
	{
		JPopupMenu menu = new JPopupMenu();
		List<GoalGroup> groups = sortedGroups();
		JPanel items = new JPanel();
		items.setLayout(new BoxLayout(items, BoxLayout.Y_AXIS));
		Runnable[] fill = new Runnable[1];
		JTextField search = new HintTextField("Search groups");
		fill[0] = () ->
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
		if (groups.size() > 8)
		{
			search.getDocument().addDocumentListener(new DocumentListener()
			{
				@Override
				public void insertUpdate(DocumentEvent e)
				{
					fill[0].run();
				}

				@Override
				public void removeUpdate(DocumentEvent e)
				{
					fill[0].run();
				}

				@Override
				public void changedUpdate(DocumentEvent e)
				{
					fill[0].run();
				}
			});
			menu.add(search);
		}
		menu.add(items);
		fill[0].run();
		menu.show(anchor, 0, anchor.getHeight());
		if (groups.size() > 8)
		{
			SwingUtilities.invokeLater(search::requestFocusInWindow);
		}
	}

	private void showGroupMenu()
	{
		JPopupMenu menu = new JPopupMenu();
		JMenuItem add = new JMenuItem("New group...");
		add.addActionListener(e ->
		{
			String name = GoalEditor.askGroupName(this, lastGroups, null);
			if (name != null && plugin != null)
			{
				GoalGroup group = new GoalGroup(name);
				selectedGroup = group.id;
				plugin.addGroup(group);
			}
		});
		menu.add(add);
		String id = selectedGroup;
		String name = id == null ? null : groupName(id);
		JMenuItem rename = new JMenuItem("Rename group...");
		rename.setEnabled(name != null);
		rename.addActionListener(e ->
		{
			String newName = GoalEditor.askGroupName(this, lastGroups, name);
			if (newName != null && plugin != null)
			{
				plugin.renameGroup(id, newName);
			}
		});
		menu.add(rename);
		JMenuItem delete = new JMenuItem("Delete group...");
		delete.setEnabled(name != null);
		delete.addActionListener(e -> confirmDeleteGroup(id, name));
		menu.add(delete);
		menu.show(groupMenuButton, 0, groupMenuButton.getHeight());
	}

	private void confirmDeleteGroup(String id, String name)
	{
		int onlyHere = 0;
		int shared = 0;
		for (Goal g : lastGoals)
		{
			if (g.groupIds().contains(id))
			{
				if (g.groupIds().size() == 1)
				{
					onlyHere++;
				}
				else
				{
					shared++;
				}
			}
		}
		String message = "Delete the group \"" + name + "\"?";
		if (onlyHere > 0)
		{
			message += "\n\n" + onlyHere + (onlyHere == 1 ? " goal is" : " goals are") + " only in this group and will be "
				+ "deleted too, with their history (including archived ones).";
		}
		if (shared > 0)
		{
			message += "\n" + shared + (shared == 1 ? " goal is" : " goals are") + " also in other groups and will be kept.";
		}
		int answer = JOptionPane.showConfirmDialog(this, message, "Delete group", JOptionPane.YES_NO_OPTION,
			onlyHere > 0 ? JOptionPane.WARNING_MESSAGE : JOptionPane.QUESTION_MESSAGE);
		if (answer == JOptionPane.YES_OPTION && plugin != null)
		{
			selectedGroup = null;
			plugin.deleteGroup(id);
		}
	}

	// ---------------------------------------------------------------- archive tab

	private void drawArchive(List<Goal> archived)
	{
		if (archived.isEmpty())
		{
			showMessage("Nothing here yet", "Finished goals move here the day after they're completed. "
				+ "Goals you mark as missed, and daily tasks you stop repeating, move here too.");
			return;
		}
		archived.sort(Comparator.comparingLong((Goal g) -> g.archivedEpochDay).reversed());
		List<Goal> finished = new ArrayList<>();
		List<Goal> missed = new ArrayList<>();
		for (Goal g : archived)
		{
			(g.missed ? missed : finished).add(g);
		}
		drawArchiveSection("Finished", finished);
		drawArchiveSection("Missed", missed);
	}

	private void drawArchiveSection(String title, List<Goal> goals)
	{
		if (goals.isEmpty())
		{
			return;
		}
		String k = key(Tab.ARCHIVE, title);
		boolean open = !collapsed.contains(k);
		addHeader(title + " (" + goals.size() + ")", k, open);
		if (!open)
		{
			return;
		}
		for (Goal g : goals)
		{
			String id = g.id;
			DailyPlan plan = DailyPlan.of(g, g.dayEpochDay);
			addCard(new GoalCard(g, plan, context(), expanded.contains(id), () -> toggleExpanded(id), null), null);
		}
	}

	// ---------------------------------------------------------------- Tears of Guthix tab

	private void drawTog()
	{
		TogStatus tog = lastTog;
		JPanel box = new JPanel();
		box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
		box.setOpaque(false);
		box.setAlignmentX(Component.LEFT_ALIGNMENT);

		addTogRow(box, bold("Tears of Guthix"));
		addTogRow(box, small("Tears of Guthix gives XP in your lowest-XP skill. Pick the skill you want it to train "
			+ "and see what to do first."));

		JComboBox<SkillChoice> skillBox = new JComboBox<>();
		skillBox.addItem(new SkillChoice(null));
		SkillChoice selected = null;
		List<Skill> skills = new ArrayList<>(java.util.Arrays.asList(Skill.values()));
		skills.sort(Comparator.comparing(Skill::getName));
		for (Skill s : skills)
		{
			SkillChoice c = new SkillChoice(s);
			skillBox.addItem(c);
			if (s.name().equals(tog.skill))
			{
				selected = c;
			}
		}
		if (selected != null)
		{
			skillBox.setSelectedItem(selected);
		}
		skillBox.addActionListener(e ->
		{
			SkillChoice c = (SkillChoice) skillBox.getSelectedItem();
			if (plugin != null && c != null)
			{
				plugin.setTogSkill(c.skill == null ? null : c.skill.name());
			}
		});
		JPanel skillRow = new JPanel(new BorderLayout(6, 0));
		skillRow.setOpaque(false);
		skillRow.add(plain("Skill"), BorderLayout.WEST);
		skillRow.add(skillBox, BorderLayout.CENTER);
		addTogRow(box, skillRow);

		long today = LocalDate.now().toEpochDay();
		String visit = tog.lastVisit > 0 ? DAY_FORMAT.format(LocalDate.ofEpochDay(tog.lastVisit)) : "unknown";
		JButton setDate = new JButton("Set...");
		setDate.setMargin(new Insets(2, 4, 2, 4));
		setDate.setFocusPainted(false);
		setDate.setToolTipText("Visits are noticed automatically. Use this to type in a visit the plugin missed.");
		setDate.addActionListener(e -> DatePickerPopup.show(setDate,
			LocalDate.ofEpochDay(tog.lastVisit > 0 ? tog.lastVisit : today), LocalDate.now().minusDays(60), date ->
			{
				if (date.isAfter(LocalDate.now()))
				{
					JOptionPane.showMessageDialog(this, "The last visit can't be in the future.", "Tears of Guthix",
						JOptionPane.WARNING_MESSAGE);
				}
				else if (plugin != null)
				{
					plugin.setTogLastVisit(date.toEpochDay());
				}
			}));
		JPanel visitRow = new JPanel(new BorderLayout(6, 0));
		visitRow.setOpaque(false);
		visitRow.add(plain("Last visit: " + visit), BorderLayout.CENTER);
		visitRow.add(setDate, BorderLayout.EAST);
		addTogRow(box, visitRow);

		long next = tog.nextVisit();
		if (next > 0)
		{
			addTogRow(box, small(next <= today ? "You can go again now (if the condition below is met)."
				: "Next visit: " + DAY_FORMAT.format(LocalDate.ofEpochDay(next)) + " (" + (next - today) + " d)"));
		}
		if (!tog.loggedIn)
		{
			addTogRow(box, small("Log in to check your XP and quest points."));
		}
		else if (tog.xpOrQpKnown())
		{
			JLabel cond = small(tog.xpOrQpMet()
				? "✓ Condition met: 100k XP or 1 quest point since your last visit."
				: "Not yet: you need " + OsrsFormat.amount(TogStatus.XP_NEEDED - tog.xpSince, true)
				+ " more total XP, or 1 quest point, since your last visit.");
			if (!tog.xpOrQpMet())
			{
				cond.setForeground(config.behindColour());
			}
			addTogRow(box, cond);
		}
		else
		{
			addTogRow(box, small("XP and quest points since your last visit are unknown until the plugin sees a visit."));
		}

		if (tog.skill != null && tog.loggedIn)
		{
			addTogRow(box, Box.createRigidArea(new Dimension(0, 4)));
			if (tog.gaps.isEmpty())
			{
				JLabel ok = small("✓ " + tog.skillLabel + " has the lowest XP, so Tears of Guthix will train it.");
				ok.setForeground(config.aheadColour());
				addTogRow(box, ok);
			}
			else
			{
				addTogRow(box, small("These skills have less XP than " + tog.skillLabel + ". Get each one past it first:"));
				for (TogStatus.Gap gap : tog.gaps)
				{
					addTogRow(box, gapRow(gap, tog, today));
				}
			}
		}
		list.add(box);
	}

	private JComponent gapRow(TogStatus.Gap gap, TogStatus tog, long today)
	{
		JPanel row = new JPanel(new BorderLayout(6, 0));
		row.setOpaque(false);
		row.add(plain(gap.label + " +" + OsrsFormat.amount(gap.xp, true)), BorderLayout.CENTER);
		JButton create = new JButton("Create task?");
		create.setMargin(new Insets(2, 4, 2, 4));
		create.setFocusPainted(false);
		create.setToolTipText("Add a goal to gain this XP by the day before your next visit");
		create.setEnabled(lastLoaded && !lastStatus.readOnly);
		create.addActionListener(e ->
		{
			GoalEditor.Preset preset = new GoalEditor.Preset();
			preset.source = SourceType.SKILL_XP;
			try
			{
				preset.skill = Skill.valueOf(gap.skill);
			}
			catch (IllegalArgumentException ex)
			{
				return;
			}
			preset.target = gap.xp;
			// Due the day before Tears of Guthix is ready, so it's done in time.
			preset.endEpochDay = Math.max(tog.nextVisit() - 1, today);
			// Tears of Guthix runs on the game's weekly reset, so these tasks use the game reset.
			preset.resetClock = ResetClock.GAME_RESET;
			preset.name = gap.label + " +" + OsrsFormat.amount(gap.xp, true) + " XP";
			preset.tog = true;
			openEditor(preset);
		});
		row.add(create, BorderLayout.EAST);
		return row;
	}

	private static void addTogRow(JPanel box, Component c)
	{
		if (c instanceof JComponent)
		{
			((JComponent) c).setAlignmentX(Component.LEFT_ALIGNMENT);
		}
		box.add(c);
		box.add(Box.createRigidArea(new Dimension(0, 4)));
	}

	private JLabel small(String text)
	{
		JLabel label = new JLabel("<html><body style='width:155px'>" + escape(text) + "</body></html>");
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		return label;
	}

	private static JLabel plain(String text)
	{
		JLabel label = new JLabel(text);
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		return label;
	}

	private static JLabel bold(String text)
	{
		JLabel label = new JLabel(text);
		label.setFont(FontManager.getRunescapeBoldFont());
		label.setForeground(Color.WHITE);
		return label;
	}

	private static final class SkillChoice
	{
		final Skill skill;

		SkillChoice(Skill skill)
		{
			this.skill = skill;
		}

		@Override
		public String toString()
		{
			return skill == null ? "Choose a skill" : skill.getName();
		}
	}

	// ---------------------------------------------------------------- drag and drop

	/**
	 * Drags a card within its own section. Shows a line where it will land and scrolls near the edges.
	 */
	private final class Dragger implements GoalCard.DragListener
	{
		private final List<TaskOrder.Entry> all;
		private final List<TaskOrder.Entry> shown;

		Dragger(List<TaskOrder.Entry> all, List<TaskOrder.Entry> shown)
		{
			this.all = all;
			this.shown = shown;
		}

		@Override
		public void dragged(GoalCard card, MouseEvent e)
		{
			Point p = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), list);
			Drop drop = dropAt(card, p.y);
			list.indicatorY = drop == null ? -1 : drop.lineY;
			list.repaint();
			list.scrollRectToVisible(new Rectangle(0, p.y - 30, 1, 60));
		}

		@Override
		public void dropped(GoalCard card, MouseEvent e)
		{
			Point p = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), list);
			Drop drop = dropAt(card, p.y);
			list.indicatorY = -1;
			list.repaint();
			if (drop == null)
			{
				return;
			}
			String before = drop.beforeId;
			if (before == null)
			{
				// Dropped after the last visible task of the section: land just after it in the full order.
				before = afterLast(all, drop.afterId);
				if (card.goalId().equals(before))
				{
					return;
				}
			}
			if (card.goalId().equals(before))
			{
				return;
			}
			saveOrder(TaskOrder.moveBefore(all, card.goalId(), before));
		}

		private Drop dropAt(GoalCard card, int y)
		{
			Slot from = list.slotFor(card);
			if (from == null || from.section == null)
			{
				return null;
			}
			List<Slot> same = new ArrayList<>();
			for (Slot s : list.slots)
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
					return new Drop(s.id, null, r.y - 3);
				}
			}
			Slot last = same.get(same.size() - 1);
			Rectangle r = last.wrap.getBounds();
			return new Drop(null, last.id, r.y + r.height + 3);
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

	/**
	 * The list of cards; paints the drop line while dragging.
	 */
	private final class CardList extends JPanel
	{
		final List<Slot> slots = new ArrayList<>();
		int indicatorY = -1;

		Slot slotFor(GoalCard card)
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
				g2.setColor(config.goalColour());
				g2.setStroke(new BasicStroke(2f));
				g2.drawLine(2, indicatorY, getWidth() - 3, indicatorY);
				g2.dispose();
			}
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
	 * Flat tabs: the selected one is bright with a coloured underline, the others are dim.
	 */
	private void styleTab(JToggleButton tab)
	{
		boolean on = tab.isSelected();
		tab.setFocusPainted(false);
		tab.setContentAreaFilled(false);
		tab.setOpaque(false);
		tab.setMargin(new Insets(0, 0, 0, 0));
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

	private void addCard(GoalCard card, TaskOrder.Section section)
	{
		JPanel wrap = new JPanel(new BorderLayout());
		wrap.setOpaque(false);
		wrap.setAlignmentX(Component.LEFT_ALIGNMENT);
		wrap.add(card, BorderLayout.CENTER);
		wrap.setMaximumSize(new Dimension(Integer.MAX_VALUE, card.getPreferredSize().height));
		list.add(wrap);
		list.add(Box.createRigidArea(new Dimension(0, 6)));
		list.slots.add(new Slot(card, wrap, section));
	}

	private void showMessage(String title, String description)
	{
		PluginErrorPanel message = new PluginErrorPanel();
		message.setContent(title, description);
		message.setAlignmentX(Component.LEFT_ALIGNMENT);
		list.add(message);
	}

	/**
	 * A text field that shows grey hint text while empty.
	 */
	private static final class HintTextField extends JTextField
	{
		private final String hint;

		HintTextField(String hint)
		{
			this.hint = hint;
		}

		@Override
		protected void paintComponent(Graphics g)
		{
			super.paintComponent(g);
			if (getText().isEmpty() && !isFocusOwner())
			{
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setColor(ColorScheme.LIGHT_GRAY_COLOR.darker());
				Insets in = getInsets();
				g2.drawString(hint, in.left + 2, getHeight() / 2 + g2.getFontMetrics().getAscent() / 2 - 2);
				g2.dispose();
			}
		}
	}
}
