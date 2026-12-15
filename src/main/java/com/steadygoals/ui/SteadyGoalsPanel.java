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
import com.steadygoals.model.GoalGroup;
import com.steadygoals.model.GoalKind;
import com.steadygoals.model.HomeFilter;
import com.steadygoals.model.SourceType;
import com.steadygoals.model.TaskOrder;
import com.steadygoals.model.TogStatus;
import com.steadygoals.quest.QuestData;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import javax.inject.Inject;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import net.runelite.api.Skill;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

/**
 * Side panel with four tabs: Home (every task, hand-arranged, with a filter and search), Groups (one group at a time),
 * Archive (Finished and Missed) and ToG (Tears of Guthix helper). Only touched on the Swing thread.
 * <p>
 * Tasks finished while the panel is closed stay where they were until it's opened; then they celebrate and move to
 * "Completed today". Only the on-screen move waits: the saved data is updated straight away.
 */
public class SteadyGoalsPanel extends PluginPanel implements FormHost
{
	private enum Tab
	{
		HOME, GROUPS, ARCHIVE, TOG, DAILIES, GOALS, NOTES
	}

	private final SteadyGoalsConfig config;
	private final GoalIcons icons;
	private final ItemManager itemManager;
	private final CardList list;
	private final JPanel top;
	/**
	 * The add/edit form while it's open, or null.
	 */
	private JPanel formView;
	private final JButton addButton = new JButton("+ Add goal");
	private final JToggleButton homeTab = new JToggleButton("Home");
	private final JToggleButton groupsTab = new JToggleButton("Groups");
	private final JToggleButton archiveTab = new JToggleButton("Archive");
	private final JToggleButton togTab = new JToggleButton("ToG");
	private final JToggleButton dailiesTab = new JToggleButton("Dailies");
	private final JToggleButton goalsTab = new JToggleButton("Goals");
	private final JToggleButton notesTab = new JToggleButton("Notes");
	/**
	 * Notes tab (S31): one text box kept between redraws so typing isn't interrupted, saved a second after you
	 * stop typing. notesAccount is the account the shown text belongs to.
	 */
	private final JTextArea notesArea = new JTextArea();
	private final JScrollPane notesScroll = new JScrollPane(notesArea);
	private final Timer notesSaveTimer = new Timer(1000, e -> saveNotes());
	private String notesAccount;
	private boolean loadingNotes;
	private final JPanel homeControls = new JPanel(new BorderLayout(4, 0));
	private final JTextField searchField = new HintTextField("Search");
	private final JButton filterButton = new JButton("All ▾");
	private final JPanel groupControls = new JPanel(new BorderLayout(4, 0));
	private final SearchableComboBox<GroupChoice> groupBox = new SearchableComboBox<>(Collections.emptyList(), false);
	private boolean settingGroup;
	private final JButton groupMenuButton = Ui.smallButton("...", "New, rename or delete a group");
	private final JButton menuButton = Ui.smallButton("...", "Export, import or restore your goals");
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
	private final Celebrations celebrations = new Celebrations();
	private final Map<String, GoalCard> cardsById = new HashMap<>();
	private boolean active;

	private boolean lastLoaded;
	private int lastGeneration;
	private List<Goal> lastGoals = new ArrayList<>();
	private List<String> lastOrder = new ArrayList<>();
	private List<GoalGroup> lastGroups = new ArrayList<>();
	private DataStatus lastStatus = DataStatus.OK;
	private TogStatus lastTog = new TogStatus();
	private CardContext ctx;
	private ItemNames itemNames;

	@Inject
	SteadyGoalsPanel(SteadyGoalsConfig config, GoalIcons icons, ItemManager itemManager)
	{
		this.config = config;
		this.icons = icons;
		this.itemManager = itemManager;
		list = new CardList(() -> config.questColour());
		collapsed.add(key(Tab.HOME, TaskOrder.Section.DONE.name()));
		collapsed.add(key(Tab.GROUPS, TaskOrder.Section.DONE.name()));
		collapsed.add(key(Tab.DAILIES, TaskOrder.Section.DONE.name()));
		collapsed.add(key(Tab.GOALS, TaskOrder.Section.DONE.name()));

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
		addButton.setMargin(new Insets(2, 6, 2, 6));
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
		// S23: a second row of tabs, Dailies and Goals, half as wide as the first row.
		JPanel tabs2 = new JPanel(new GridLayout(1, 4, 0, 0));
		tabs2.setOpaque(false);
		ButtonGroup tabGroup = new ButtonGroup();
		for (JToggleButton tab : new JToggleButton[]{homeTab, groupsTab, archiveTab, togTab, dailiesTab, goalsTab, notesTab})
		{
			tabGroup.add(tab);
			tab.addActionListener(e ->
			{
				// S1: switching tabs closes opened cards (closing and reopening the side panel doesn't).
				expanded.clear();
				redraw();
			});
			tab.addItemListener(e -> styleTab(tab));
			(tab == dailiesTab || tab == goalsTab || tab == notesTab ? tabs2 : tabs).add(tab);
		}
		homeTab.setSelected(true);
		for (JToggleButton tab : new JToggleButton[]{homeTab, groupsTab, archiveTab, togTab, dailiesTab, goalsTab, notesTab})
		{
			styleTab(tab);
		}
		homeTab.setToolTipText("Every task. Drag cards to arrange them.");
		groupsTab.setToolTipText("Your groups, one at a time");
		archiveTab.setToolTipText("Finished and missed goals, and daily tasks you stopped");
		togTab.setToolTipText("Tears of Guthix: which skill it will train, and when you can go next");
		dailiesTab.setToolTipText("Only the tasks you do every day");
		goalsTab.setToolTipText("Only one-time goals");
		notesTab.setToolTipText("Your own notes, saved for each account");
		setUpNotes();
		JPanel tabRows = new JPanel(new GridLayout(2, 1, 0, 2));
		tabRows.setOpaque(false);
		tabRows.add(tabs);
		tabRows.add(tabs2);
		addTopRow(top, tabRows);

		homeControls.setOpaque(false);
		searchField.setToolTipText("Search by name or by what a task tracks (skill, boss, points...)");
		Ui.onTextChange(searchField, this::redraw);
		filterButton.setFocusPainted(false);
		filterButton.setMargin(new Insets(2, 6, 2, 6));
		filterButton.setToolTipText("Show only some tasks. Remembered after closing RuneLite.");
		filterButton.addActionListener(e -> showFilterMenu());
		homeControls.add(searchField, BorderLayout.CENTER);
		homeControls.add(filterButton, BorderLayout.EAST);
		addTopRow(top, homeControls);

		groupControls.setOpaque(false);
		// Same searchable drop-down as the Skill and Boss boxes (B6): click for the whole list, type to narrow it.
		groupBox.setToolTipText("Pick a group to show");
		groupBox.addActionListener(e ->
		{
			if (settingGroup || groupBox.isUpdating())
			{
				return;
			}
			GroupChoice picked = groupBox.selectedValue();
			if (picked != null && !picked.id.equals(selectedGroup))
			{
				selectedGroup = picked.id;
				redraw();
			}
		});
		groupMenuButton.addActionListener(e -> showGroupMenu());
		groupControls.add(groupBox, BorderLayout.CENTER);
		groupControls.add(groupMenuButton, BorderLayout.EAST);
		addTopRow(top, groupControls);

		this.top = top;
		add(top, BorderLayout.NORTH);

		add(list, BorderLayout.CENTER);
	}

	// ---------------------------------------------------------------- add/edit form inside the panel (S18)

	@Override
	public void showForm(String title, JComponent form, Supplier<String> save)
	{
		closeForm();
		JPanel view = new JPanel(new BorderLayout(0, 8));
		view.setOpaque(false);

		JLabel heading = new JLabel(title);
		heading.setFont(FontManager.getRunescapeBoldFont());
		heading.setForeground(Color.WHITE);
		view.add(heading, BorderLayout.NORTH);

		form.setOpaque(false);
		view.add(form, BorderLayout.CENTER);

		JPanel bottom = new JPanel(new BorderLayout(0, 6));
		bottom.setOpaque(false);
		JLabel error = new JLabel();
		error.setForeground(config.behindColour());
		error.setVisible(false);
		bottom.add(error, BorderLayout.NORTH);
		JPanel buttons = new JPanel(new GridLayout(1, 2, 6, 0));
		buttons.setOpaque(false);
		JButton saveButton = new JButton("Save");
		JButton cancelButton = new JButton("Cancel");
		saveButton.setFocusPainted(false);
		cancelButton.setFocusPainted(false);
		saveButton.addActionListener(e ->
		{
			String problem = save.get();
			if (problem == null)
			{
				closeForm();
			}
			else
			{
				error.setText("<html><body style='width:170px'>" + Ui.escape(problem) + "</body></html>");
				error.setVisible(true);
				view.revalidate();
			}
		});
		cancelButton.addActionListener(e -> closeForm());
		buttons.add(saveButton);
		buttons.add(cancelButton);
		bottom.add(buttons, BorderLayout.SOUTH);
		view.add(bottom, BorderLayout.SOUTH);

		formView = view;
		remove(top);
		remove(list);
		add(view, BorderLayout.NORTH);
		revalidate();
		repaint();
	}

	private void closeForm()
	{
		if (formView == null)
		{
			return;
		}
		remove(formView);
		formView = null;
		add(top, BorderLayout.NORTH);
		add(list, BorderLayout.CENTER);
		redraw();
		revalidate();
		repaint();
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

	@Inject
	void setItemNames(ItemNames itemNames)
	{
		this.itemNames = itemNames;
	}

	public void rebuild(boolean loaded, int generation, List<Goal> goals, List<String> order, List<GoalGroup> groups,
		DataStatus status, TogStatus tog)
	{
		if (loaded != lastLoaded || generation != lastGeneration)
		{
			// New account, logged out, or just logged in: start the celebration state afresh, so tasks that were
			// already done don't celebrate again.
			celebrations.reset();
		}
		lastGeneration = generation;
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

	/**
	 * Called from the quest list right-click: open the add form with that quest picked.
	 */
	public void addGoalForQuest(QuestData.Entry quest)
	{
		if (!lastLoaded || lastStatus.readOnly)
		{
			return;
		}
		homeTab.setSelected(true);
		redraw();
		GoalEditor.Preset preset = new GoalEditor.Preset();
		preset.source = quest.type == QuestData.Type.DIARY ? SourceType.DIARY : SourceType.QUEST;
		preset.questKey = quest.key;
		openEditor(preset);
	}

	private void openEditor(GoalEditor.Preset preset)
	{
		GoalEditor.open(this, null, null, context(), preset, draft ->
		{
			if (plugin != null)
			{
				plugin.addGoal(draft);
			}
		});
	}

	private void editGoal(Goal goal)
	{
		GoalEditor.open(this, goal, null, context(), null, draft ->
		{
			if (plugin != null)
			{
				plugin.updateGoal(goal.id, draft);
			}
		});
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
		if (dailiesTab.isSelected())
		{
			return Tab.DAILIES;
		}
		if (goalsTab.isSelected())
		{
			return Tab.GOALS;
		}
		if (notesTab.isSelected())
		{
			return Tab.NOTES;
		}
		return togTab.isSelected() ? Tab.TOG : Tab.HOME;
	}

	private CardContext context()
	{
		if (ctx == null)
		{
			ctx = new CardContext(config, plugin, icons, itemManager, lastGoals, lastGroups);
			ctx.itemNames = itemNames;
			ctx.formHost = this;
			ctx.collapseAll = expanded::clear;
		}
		return ctx;
	}

	private void redraw()
	{
		if (currentTab() == Tab.NOTES && lastLoaded && notesScroll.getParent() != null && plugin != null
			&& Objects.equals(notesAccount, plugin.notesAccount()))
		{
			// Notes are already showing for this account: leave the text box alone while you type.
			return;
		}
		ctx = null;
		list.clear();
		cardsById.clear();
		addButton.setEnabled(lastLoaded && !lastStatus.readOnly);
		menuButton.setEnabled(lastLoaded);
		boolean showBanner = lastLoaded && lastStatus.warning != null;
		banner.setVisible(showBanner);
		if (showBanner)
		{
			bannerText.setText("<html><body style='width:150px'>" + Ui.escape(lastStatus.warning) + "</body></html>");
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
		boolean byKind = tab == Tab.DAILIES || tab == Tab.GOALS;
		homeControls.setVisible((tab == Tab.HOME || byKind) && lastLoaded);
		// The Filter button belongs to Home; Dailies and Goals keep just the search box.
		filterButton.setVisible(tab == Tab.HOME);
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
			list.addMessage("Log in to see your goals", "Goals are saved separately for each account.");
		}
		else if (lastStatus.unreadable)
		{
			// The banner explains; there's nothing to list.
		}
		else if (tab == Tab.TOG)
		{
			list.add(TogView.build(lastTog, config, plugin, icons, !lastStatus.readOnly, this::openEditor,
				lastGoals, this::editGoal));
		}
		else if (tab == Tab.ARCHIVE)
		{
			drawArchive(archived);
		}
		else if (tab == Tab.GROUPS)
		{
			drawGroups(active);
		}
		else if (byKind)
		{
			drawByKind(tab, active);
		}
		else if (tab == Tab.NOTES)
		{
			drawNotes();
		}
		else if (active.isEmpty())
		{
			list.addMessage("No goals yet", "Click \"+ Add goal\" to plan a goal, or a task to do every day.");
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
			if (!g.archived && isDoneToday(g))
			{
				doneNow.add(g.id);
			}
		}
		boolean canCelebrate = active && isShowing() && tab != Tab.ARCHIVE && tab != Tab.TOG;
		if (celebrations.update(doneNow, canCelebrate, System.currentTimeMillis()) && !celebrationTimer.isRunning())
		{
			celebrationTimer.start();
		}
	}

	private void tickCelebration()
	{
		boolean finished = celebrations.finishExpired(System.currentTimeMillis(), GoalCard.CELEBRATE_MS);
		for (String id : celebrations.running())
		{
			GoalCard card = cardsById.get(id);
			if (card != null)
			{
				card.repaint();
			}
		}
		if (celebrations.running().isEmpty())
		{
			celebrationTimer.stop();
		}
		if (finished)
		{
			redraw();
		}
	}

	// ---------------------------------------------------------------- home tab

	private static boolean isDoneToday(Goal g)
	{
		return TaskOrder.sectionOf(g, DailyPlan.of(g, GoalTracker.todayFor(g))) == TaskOrder.Section.DONE;
	}

	private List<TaskOrder.Entry> orderedEntries(List<Goal> goals)
	{
		List<DailyPlan> plans = new ArrayList<>();
		for (Goal g : goals)
		{
			plans.add(DailyPlan.of(g, GoalTracker.todayFor(g)));
		}
		return TaskOrder.order(goals, plans, lastOrder, celebrations.heldBack());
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
			list.addMessage("Nothing matches", "Try another filter, or clear the search.");
			return;
		}
		drawSections(Tab.HOME, all, shown);
	}

	// ---------------------------------------------------------------- notes tab (S31)

	private void setUpNotes()
	{
		notesArea.setLineWrap(true);
		notesArea.setWrapStyleWord(true);
		notesArea.setFont(FontManager.getRunescapeSmallFont());
		notesArea.setForeground(Color.WHITE);
		notesArea.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		notesArea.setCaretColor(Color.WHITE);
		notesArea.setBorder(new EmptyBorder(6, 6, 6, 6));
		notesScroll.setBorder(BorderFactory.createLineBorder(ColorScheme.MEDIUM_GRAY_COLOR));
		notesScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
		notesScroll.setPreferredSize(new Dimension(PANEL_WIDTH, 420));
		notesSaveTimer.setRepeats(false);
		Ui.onTextChange(notesArea, () ->
		{
			if (!loadingNotes)
			{
				notesSaveTimer.restart();
			}
		});
		notesArea.addFocusListener(new FocusAdapter()
		{
			@Override
			public void focusLost(FocusEvent e)
			{
				saveNotes();
			}
		});
	}

	private void drawNotes()
	{
		if (plugin == null)
		{
			return;
		}
		String account = plugin.notesAccount();
		if (!Objects.equals(account, notesAccount))
		{
			// Another account (or first time): save what was typed for the old one, then show this one's notes.
			saveNotes();
			notesAccount = account;
			loadingNotes = true;
			notesArea.setText(plugin.notes());
			notesArea.setCaretPosition(0);
			loadingNotes = false;
		}
		notesArea.setEditable(!lastStatus.readOnly);
		list.add(notesScroll);
	}

	private void saveNotes()
	{
		notesSaveTimer.stop();
		if (plugin != null && notesAccount != null)
		{
			plugin.saveNotes(notesAccount, notesArea.getText());
		}
	}

	/**
	 * S23: the Dailies or Goals tab, the Home list with only one kind of task, in the same hand-arranged order.
	 */
	private void drawByKind(Tab tab, List<Goal> goals)
	{
		GoalKind kind = tab == Tab.DAILIES ? GoalKind.DAILY : GoalKind.DEADLINE;
		List<TaskOrder.Entry> all = orderedEntries(goals);
		List<TaskOrder.Entry> shown = new ArrayList<>();
		long today = LocalDate.now().toEpochDay();
		for (TaskOrder.Entry e : all)
		{
			if (e.goal.kind == kind
				&& HomeFilter.matches(e.goal, HomeFilter.ALL, searchField.getText(), today, config.longTermDays()))
			{
				shown.add(e);
			}
		}
		if (shown.isEmpty())
		{
			boolean searching = !searchField.getText().trim().isEmpty();
			list.addMessage(searching ? "Nothing matches" : (kind == GoalKind.DAILY ? "No daily tasks yet" : "No goals yet"),
				searching ? "Try another search." : "Click \"+ Add goal\" to add one.");
			return;
		}
		drawSections(tab, all, shown);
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

		GoalCard.DragListener drag = list.dragger(all, this::saveOrder);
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
			GoalCard.Hooks hooks = new GoalCard.Hooks();
			hooks.moveToEdge = top -> saveOrder(TaskOrder.moveToEdge(all, shown, id, top));
			hooks.drag = drag;
			hooks.celebrateStart = celebrations.startOf(id);
			GoalCard card = new GoalCard(e.goal, e.plan, context(), expanded.contains(id), () -> toggleExpanded(id), hooks);
			cardsById.put(id, card);
			list.addCard(card, e.section);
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
			percentSum += g.overallGained() * 100 / g.overallSpan();
			n++;
		}
		return n == 0 ? "" : " · " + (percentSum / n) + "% overall";
	}

	private void saveOrder(List<String> ids)
	{
		if (ids != null && plugin != null)
		{
			// S1: moving cards (drag, Move to top/bottom) closes opened cards.
			expanded.clear();
			plugin.setOrder(ids);
		}
	}

	private void addHeader(String text, String collapseKey, boolean open)
	{
		list.addHeader(text, open, () ->
		{
			if (!collapsed.remove(collapseKey))
			{
				collapsed.add(collapseKey);
			}
			redraw();
		});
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
			{HomeFilter.MANUAL}, {HomeFilter.DAILY_TASKS}, {HomeFilter.TOG}, {HomeFilter.QUESTS}, {HomeFilter.DIARIES},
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
		showGroupChoices(groups);
		if (selectedGroup == null)
		{
			list.addMessage("No groups yet", "Click \"...\" > New group, or choose groups when you add or edit a goal. "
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
			if (g.archived || g.isComplete() || isDoneToday(g))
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
			list.addMessage(total > 0 ? "All archived" : "No goals in this group", total > 0
				? "Every goal in this group is in the Archive."
				: "Edit a goal and pick this group under \"Groups\", or click \"+ Add goal\".");
			return;
		}
		drawSections(Tab.GROUPS, all, shown);
	}

	private void showGroupChoices(List<GoalGroup> groups)
	{
		List<GroupChoice> choices = new ArrayList<>();
		GroupChoice current = null;
		for (GoalGroup g : groups)
		{
			GroupChoice c = new GroupChoice(g.id, g.name);
			choices.add(c);
			if (g.id.equals(selectedGroup))
			{
				current = c;
			}
		}
		settingGroup = true;
		try
		{
			groupBox.setItems(choices);
			groupBox.setEnabled(!choices.isEmpty());
			// Leave the box alone while the player is typing in it or has its list open.
			boolean busy = groupBox.isPopupVisible() || groupBox.getEditor().getEditorComponent().isFocusOwner();
			if (!busy && !Objects.equals(groupBox.selectedValue(), current))
			{
				groupBox.select(current);
			}
		}
		finally
		{
			settingGroup = false;
		}
	}

	/**
	 * A group in the Groups tab drop-down.
	 */
	private static final class GroupChoice
	{
		final String id;
		final String name;

		GroupChoice(String id, String name)
		{
			this.id = id;
			this.name = name;
		}

		@Override
		public boolean equals(Object o)
		{
			return o instanceof GroupChoice && ((GroupChoice) o).id.equals(id) && ((GroupChoice) o).name.equals(name);
		}

		@Override
		public int hashCode()
		{
			return Objects.hash(id, name);
		}

		@Override
		public String toString()
		{
			return name;
		}
	}

	private void showGroupMenu()
	{
		JPopupMenu menu = new JPopupMenu();
		JMenuItem add = new JMenuItem("New group...");
		add.addActionListener(e ->
		{
			String name = GroupPicker.askName(this, lastGroups, null);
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
			String newName = GroupPicker.askName(this, lastGroups, name);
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
			list.addMessage("Nothing here yet", "Finished goals move here the day after they're completed. "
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
			list.addCard(new GoalCard(g, plan, context(), expanded.contains(id), () -> toggleExpanded(id), null), null);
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
			BorderFactory.createMatteBorder(0, 0, on ? 2 : 1, 0, on ? config.questColour() : ColorScheme.MEDIUM_GRAY_COLOR),
			new EmptyBorder(4, 0, on ? 3 : 4, 0)));
		tab.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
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
}
