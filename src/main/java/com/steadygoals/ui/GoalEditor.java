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

import com.steadygoals.GameDaily;
import com.steadygoals.PointSystem;
import com.steadygoals.model.Goal;
import com.steadygoals.model.GoalDraft;
import com.steadygoals.model.GoalGroup;
import com.steadygoals.model.GoalKind;
import com.steadygoals.model.Links;
import com.steadygoals.model.ResetClock;
import com.steadygoals.model.RunType;
import com.steadygoals.model.SourceType;
import com.steadygoals.quest.QuestData;
import com.steadygoals.util.GoalText;
import com.steadygoals.util.OsrsFormat;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.GridLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import net.runelite.api.Experience;
import net.runelite.api.Skill;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.FontManager;

/**
 * The add/edit goal form. Plain Swing dialog; runs on the Swing thread.
 * <p>
 * Due-date goals take either a number of days or a due date (picked from a calendar);
 * changing one updates the other. Leaving both empty makes a goal with no due date (it goes to Future).
 */
final class GoalEditor
{
	private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("EEE MMM d, yyyy", Locale.US);

	// S56 (1.5.2): every Combat Achievements boss, plus RuneLite hiscore bosses.
	static final String[] BOSSES = {
		"Abyssal Sire", "Alchemical Hydra", "Amoxliatl", "Araxxor", "Artio", "Barrows", "Brutus", "Bryophyta",
		"Callisto", "Calvar'ion", "Cerberus", "Chambers of Xeric", "Chambers of Xeric: Challenge Mode",
		"Chaos Elemental", "Chaos Fanatic", "Commander Zilyana", "Corporeal Beast", "Corrupted Gauntlet",
		"Crazy Archaeologist", "Dagannoth Prime", "Dagannoth Rex", "Dagannoth Supreme", "Deranged Archaeologist",
		"Doom of Mokhaiotl", "Duke Sucellus", "Gauntlet", "General Graardor", "Giant Mole", "Grotesque Guardians",
		"Hespori", "K'ril Tsutsaroth", "Kalphite Queen", "King Black Dragon", "Kraken", "Kree'Arra", "Lunar Chests",
		"Mad Angel", "Maggot King", "Nex", "Nightmare", "Obor", "Phantom Muspah", "Phosani's Nightmare", "Sarachnis",
		"Scorpia", "Scurrius", "Shellbane Gryphon", "Skotizo", "Sol Heredit", "Spindel", "Tempoross",
		"The Fractured Archive", "The Hueycoatl", "The Leviathan", "The Mimic", "The Royal Titans", "The Whisperer",
		"Theatre of Blood", "Theatre of Blood: Entry Mode", "Theatre of Blood: Hard Mode",
		"Thermonuclear Smoke Devil", "Tombs of Amascut", "Tombs of Amascut: Entry Mode",
		"Tombs of Amascut: Expert Mode", "TzKal-Zuk", "TzTok-Jad", "Vardorvis", "Venenatis", "Vet'ion", "Vorkath",
		"Wintertodt", "Yama", "Zalcano", "Zulrah",
	};

	private final JPanel form = new JPanel(new GridBagLayout());
	private int rowCount;

	private final JTextField nameField = new JTextField(14);
	private final JComboBox<SourceType> sourceBox = new JComboBox<>(sortedSources());
	private final SearchableComboBox<SkillItem> skillBox = new SearchableComboBox<>(skillItems(), false);
	private final SearchableComboBox<String> bossBox = new SearchableComboBox<>(Arrays.asList(BOSSES), true);
	private final SearchableComboBox<GameDaily> dailyBox = new SearchableComboBox<>(Arrays.asList(GameDaily.values()), false);
	private final SearchableComboBox<PointSystem> pointsBox = new SearchableComboBox<>(Arrays.asList(PointSystem.values()), false);
	private final SearchableComboBox<QuestData.Entry> questBox;
	private final SearchableComboBox<QuestData.Entry> diaryBox;
	private final JCheckBox addRequirements = new JCheckBox("Add missing requirements", true);
	/**
	 * Farming runs (1.5.1): which run, how many different patches make one, and the Farming Guild tick box.
	 */
	private final JComboBox<RunType> runBox = new JComboBox<>(RunType.values());
	private final JTextField runSizeField = new JTextField(5);
	private final JCheckBox countGuild = new JCheckBox("Count Farming Guild patches");
	private final JComboBox<GoalKind> kindBox = new JComboBox<>(GoalKind.values());
	private final JTextField targetField = new JTextField(10);
	private final JTextField currentField = new JTextField(10);
	private final JTextField daysField = new JTextField(5);
	private final JButton dueButton = new JButton();
	private final JButton clearDueButton = new JButton("✕");
	private final JCheckBox startTomorrow = new JCheckBox("Start tomorrow?");
	private final JButton groupsButton = new JButton();
	private final JButton requiresButton = new JButton();
	private final JComboBox<ResetClock> resetBox = new JComboBox<>(ResetClock.values());

	private final JLabel targetLabel = Modern.caps("");
	private final JLabel currentLabel = Modern.caps("");
	/**
	 * S10: Daily | One-time instead of a drop-down (the drop-down still holds the choice).
	 */
	private final Modern.Segmented kindButtons = new Modern.Segmented(new String[]{"Daily", "One-time"},
		i -> kindBox.setSelectedItem(i == 0 ? GoalKind.DAILY : GoalKind.DEADLINE));
	/**
	 * S10: quick picks under the amount box, e.g. +100k.
	 */
	/**
	 * Quick picks share the row's width equally, so all of them fit in the side panel (1.4.3: +10 lvls was cut off).
	 */
	private final JPanel quickPicks = new JPanel(new GridLayout(1, 0, 4, 0));
	/**
	 * S10: "= 100k XP a day" under the due date.
	 */
	private final JLabel perDay = new JLabel();

	private final JComponent[] skillRow;
	private final JComponent[] bossRow;
	private final JComponent[] dailyRow;
	private final JComponent[] pointsRow;
	private final JComponent[] questRow;
	private final JComponent[] diaryRow;
	private final JComponent[] addRequirementsRow;
	private final JComponent[] runRow;
	private final JComponent[] runSizeRow;
	private final JComponent[] countGuildRow;
	private final JComponent[] kindRow;
	private final JComponent[] targetRow;
	private final JComponent[] currentRow;
	private final JComponent[] daysRow;
	private final JComponent[] dueRow;
	private final JComponent[] tomorrowRow;
	private final JComponent[] resetRow;
	private final JComponent[] requiresRow;

	private final JLabel iconLabel = new JLabel();
	private final JButton iconButton = new JButton("Change...");
	private final GoalIcons icons;
	private final ItemManager itemManager;
	/**
	 * Icon the player picked, or null for the default.
	 */
	private String chosenIcon;

	private final Goal existing;
	private final CardContext ctx;
	private final boolean fromTog;
	private final String togPass;
	/**
	 * Chosen group ids and requirement ids, plus groups made in this form (saved with the goal).
	 */
	private final List<String> groupIds = new ArrayList<>();
	private final List<String> requireIds = new ArrayList<>();
	private final List<GoalGroup> newGroups = new ArrayList<>();
	private LocalDate dueDate;
	private boolean syncing;

	/**
	 * Values to start a new goal with (from the Skills tab or Tears of Guthix); any field may be left null.
	 */
	static final class Preset
	{
		SourceType source;
		Skill skill;
		Long target;
		/**
		 * Due day, or 0 for no due date.
		 */
		long endEpochDay;
		ResetClock resetClock;
		String name;
		String groupId;
		/**
		 * Made from the Tears of Guthix tab.
		 */
		boolean tog;
		/**
		 * Quest or diary to pick (QuestData key).
		 */
		String questKey;
		/**
		 * ToG task: the chosen ToG skill it has to pass (S50).
		 */
		String togPass;
	}

	private static List<QuestData.Entry> unfinished(List<QuestData.Entry> all, Set<String> finished, String keep)
	{
		List<QuestData.Entry> list = new ArrayList<>();
		for (QuestData.Entry e : all)
		{
			if (!finished.contains(e.key) || e.key.equals(keep))
			{
				list.add(e);
			}
		}
		return list;
	}

	private GoalEditor(Goal existing, Integer rememberedKc, CardContext ctx, Preset preset)
	{
		this.existing = existing;
		this.ctx = ctx;
		this.fromTog = existing == null && preset != null && preset.tog;
		this.togPass = fromTog ? preset.togPass : null;
		this.icons = ctx == null ? null : ctx.icons;
		this.itemManager = ctx == null ? null : ctx.itemManager;
		// Finished quests and claimed diary tiers are left out of the lists (S19), except the one being edited or
		// picked from the Quest list.
		Set<String> finished = ctx == null || ctx.plugin == null ? Collections.emptySet() : ctx.plugin.finishedQuestKeys();
		String keep = existing != null ? existing.sourceKey : preset != null ? preset.questKey : null;
		questBox = new SearchableComboBox<>(unfinished(QuestData.list(false), finished, keep), false);
		diaryBox = new SearchableComboBox<>(unfinished(QuestData.list(true), finished, keep), false, false);

		JPanel dueWrap = new JPanel(new BorderLayout(4, 0));
		dueWrap.add(dueButton, BorderLayout.CENTER);
		dueWrap.add(clearDueButton, BorderLayout.EAST);
		clearDueButton.setMargin(new Insets(2, 6, 2, 6));
		clearDueButton.setToolTipText("No due date: the goal waits in Future");
		clearDueButton.addActionListener(e -> clearDue());

		addRow("Name", nameField);
		addRow("Tracks", sourceBox);
		skillRow = addRow("Skill", skillBox);
		bossRow = addRow("Boss", bossBox);
		dailyRow = addRow("Task", dailyBox);
		pointsRow = addRow("Points", pointsBox);
		questRow = addRow("Quest", questBox);
		diaryRow = addRow("Diary", diaryBox);
		addRequirementsRow = addRow(new JLabel(""), addRequirements);
		runRow = addRow("Run", runBox);
		runSizeRow = addRow("Patches per run", runSizeField);
		countGuildRow = addRow(new JLabel(""), countGuild);
		runSizeField.setToolTipText("<html>The least you plant for a run: this many different patches (or bird houses) count as one run.<br>"
			+ "Extra patches planted before that run's crops are grown join the same run.<br>"
			+ "Planting a patch that's already in the run starts a new run.</html>");
		countGuild.setToolTipText("Off by default: Farming Guild patches are usually for farming contracts");
		runBox.addActionListener(e -> runChanged());
		addRequirements.setToolTipText("<html>Adds every skill level, quest, quest point and combat level requirement you<br>"
			+ "haven't met yet as goals this one requires, the whole chain down, in a group named after it.</html>");
		kindRow = addRow("Type", kindButtons);
		kindBox.addActionListener(e -> kindButtons.select(kindBox.getSelectedItem() == GoalKind.DAILY ? 0 : 1));
		JPanel targetWrap = new JPanel(new BorderLayout(0, 2));
		targetWrap.setOpaque(false);
		quickPicks.setOpaque(false);
		targetWrap.add(targetField, BorderLayout.CENTER);
		targetWrap.add(quickPicks, BorderLayout.SOUTH);
		targetRow = addRow(targetLabel, targetWrap);
		currentRow = addRow(currentLabel, currentField);
		daysRow = addRow(existing == null ? "Number of days" : "Days left", daysField);
		JPanel dueOuter = new JPanel(new BorderLayout(0, 3));
		dueOuter.setOpaque(false);
		dueOuter.add(dueWrap, BorderLayout.CENTER);
		perDay.setFont(FontManager.getRunescapeSmallFont());
		perDay.setForeground(new Color(76, 175, 80));
		dueOuter.add(perDay, BorderLayout.SOUTH);
		dueRow = addRow("Due date", dueOuter);
		tomorrowRow = addRow(new JLabel(""), startTomorrow);
		resetRow = addRow("Day resets at", resetBox);
		addRow("Groups", groupsButton);
		requiresRow = addRow("Requires", requiresButton);
		groupsButton.setToolTipText("Put this goal in one or more of your groups");
		requiresButton.setToolTipText("Goals that must be done first. Until then this goal is locked and makes no progress.");
		groupsButton.addActionListener(e -> chooseGroups());
		requiresButton.addActionListener(e -> chooseRequires());
		daysField.setToolTipText("Leave blank (and no due date) for a goal with no due date: it waits in Future");

		JPanel iconRow = new JPanel(new BorderLayout(8, 0));
		iconRow.add(iconLabel, BorderLayout.WEST);
		iconRow.add(iconButton, BorderLayout.CENTER);
		iconButton.setToolTipText("Pick a skill, boss or item icon for this goal");
		iconButton.addActionListener(e -> pickIcon());
		addRow("Icon", iconRow);
		skillBox.addActionListener(e -> updateIcon());
		bossBox.addActionListener(e -> updateIcon());
		dailyBox.addActionListener(e -> updateIcon());
		pointsBox.addActionListener(e -> updateIcon());
		questBox.addActionListener(e -> updateIcon());
		diaryBox.addActionListener(e -> updateIcon());

		sourceBox.addActionListener(e -> sourceChanged());
		kindBox.addActionListener(e -> updateVisibility());
		Ui.onTextChange(daysField, this::daysChanged);
		Ui.onTextChange(targetField, this::updatePerDay);
		startTomorrow.addActionListener(e -> daysChanged());
		dueButton.addActionListener(e -> DatePickerPopup.show(dueButton, dueDate, startDay(), this::dateChosen));
		currentField.setToolTipText("Leave blank to use the KC RuneLite remembers, or to wait for your next kill");

		if (existing == null)
		{
			// Nothing is picked until you choose (click a box to see the whole list, or type to narrow it).
			skillBox.select(null);
			bossBox.select(null);
			dailyBox.select(null);
			pointsBox.select(null);
			questBox.select(null);
			diaryBox.select(null);
			// New goals reset at local midnight; only game dailies (and Tears of Guthix tasks) use the game reset.
			resetBox.setSelectedItem(ResetClock.LOCAL_MIDNIGHT);
			syncing = true;
			runBox.setSelectedItem(RunType.HERB);
			syncing = false;
			runSizeField.setText(Integer.toString(RunType.HERB.defaultSize()));
			if (preset == null)
			{
				// S49: a new goal starts on Skill level, one-time.
				sourceBox.setSelectedItem(SourceType.SKILL_LEVEL);
				kindBox.setSelectedItem(GoalKind.DEADLINE);
			}
			setDue(null);
			if (preset != null)
			{
				applyPreset(preset);
			}
		}
		else
		{
			fillFrom(existing, rememberedKc);
		}
		updateVisibility();
	}

	/**
	 * Show the form. Returns null if cancelled.
	 *
	 * @param rememberedKc KC RuneLite already knows for an existing boss goal, used to pre-fill; may be null
	 */
	/**
	 * Open the add/edit form. Inside the side panel when there is one (S18), otherwise as a pop-up window.
	 * {@code onSave} gets the finished goal once it's valid; nothing happens on Cancel.
	 */
	static void open(Component parent, Goal existing, Integer rememberedKc, CardContext ctx, Preset preset,
		Consumer<GoalDraft> onSave)
	{
		GoalEditor editor = new GoalEditor(existing, rememberedKc, ctx, preset);
		// S1 (B13): opened cards close when the add/edit form opens, so they're closed after Save or Cancel.
		if (ctx != null && ctx.collapseAll != null)
		{
			ctx.collapseAll.run();
		}
		Consumer<GoalDraft> save = onSave;
		String title = existing == null ? "Add goal" : "Edit goal";
		if (ctx != null && ctx.formHost != null)
		{
			ctx.formHost.showForm(title, editor.form, () ->
			{
				String error = editor.validate();
				if (error != null)
				{
					return error;
				}
				GoalDraft draft = editor.toDraft();
				if (!editor.askProgress(parent, draft))
				{
					return "Pick Change goal amount or Reset goal to save.";
				}
				editor.futureNotice(parent, draft);
				save.accept(draft);
				return null;
			});
			return;
		}
		GoalDraft draft = showDialog(parent, editor, title);
		if (draft != null)
		{
			save.accept(draft);
		}
	}

	private static GoalDraft showDialog(Component parent, GoalEditor editor, String title)
	{
		while (true)
		{
			if (!Modern.ask(parent, title, editor.form, editor.existing == null ? "Add goal" : "Save"))
			{
				return null;
			}
			String error = editor.validate();
			if (error == null)
			{
				GoalDraft draft = editor.toDraft();
				if (editor.askProgress(parent, draft))
				{
					editor.futureNotice(parent, draft);
					return draft;
				}
				continue;
			}
			Modern.message(parent, title, error);
		}
	}

	/**
	 * 1.4.3: editing the amount or due date of a goal you've already made progress on asks whether to keep that
	 * progress (100k / 200k) or start over from today (0 / 200k). Returns false if the player cancels.
	 */
	boolean askProgress(Component parent, GoalDraft d)
	{
		Goal g = existing;
		if (g == null || g.kind != GoalKind.DEADLINE || !g.hasValue() || g.isComplete()
			|| !(g.targetIsGain || g.source == SourceType.SKILL_LEVEL))
		{
			return true;
		}
		long made = g.currentValue - g.startValue;
		if (made <= 0)
		{
			return true;
		}
		boolean level = g.source == SourceType.SKILL_LEVEL;
		long oldAmount = level ? g.targetLevel : g.target - g.startValue;
		boolean amountChanged = d.target != oldAmount;
		boolean dueChanged = d.endEpochDay != g.endEpochDay;
		if (!amountChanged && !dueChanged)
		{
			return true;
		}
		String unit = GoalText.unit(g.source);
		String sofar = GoalText.amount(g.source, made, true) + unit;
		String message;
		if (level)
		{
			message = "You've gained " + sofar + " toward this goal.\n\nChange goal amount keeps counting from where the goal "
				+ "started. Reset goal starts it again from today.";
		}
		else
		{
			String amount = GoalText.amount(g.source, d.target, true);
			message = "You're " + sofar + " into this goal.\n\nChange goal amount keeps that progress: "
				+ GoalText.amount(g.source, Math.min(made, d.target), true) + " / " + amount + unit
				+ ". Reset goal starts again from today: 0 / " + amount + unit + ".";
		}
		int pick = Modern.show(parent, "Change goal", Modern.text(message),
			new String[]{"Cancel", "Reset goal", "Change goal amount"}, false);
		if (pick <= 0)
		{
			return false;
		}
		d.keepProgress = pick == 2;
		return true;
	}

	// ---------------------------------------------------------------- days <-> due date

	/**
	 * The first day of the goal. Changing an existing goal's due date rebuilds it from today, so days count from today.
	 */
	private LocalDate startDay()
	{
		if (existing != null)
		{
			return LocalDate.ofEpochDay(Math.max(existing.startEpochDay, LocalDate.now().toEpochDay()));
		}
		return startTomorrow.isSelected() ? LocalDate.now().plusDays(1) : LocalDate.now();
	}

	private void daysChanged()
	{
		if (syncing)
		{
			return;
		}
		Integer days = parseDays();
		String text = daysField.getText().trim();
		if (text.isEmpty())
		{
			setDue(null);
		}
		else if (days != null)
		{
			setDue(startDay().plusDays(days - 1));
		}
	}

	/**
	 * The number of days typed, or null if blank or not a whole number from 1 to 3650.
	 */
	private Integer parseDays()
	{
		try
		{
			int days = Integer.parseInt(daysField.getText().trim());
			return days >= 1 && days <= 3650 ? days : null;
		}
		catch (NumberFormatException e)
		{
			return null;
		}
	}

	private void clearDue()
	{
		syncing = true;
		try
		{
			daysField.setText("");
		}
		finally
		{
			syncing = false;
		}
		setDue(null);
	}

	private void dateChosen(LocalDate date)
	{
		setDue(date);
		syncing = true;
		try
		{
			long days = ChronoUnit.DAYS.between(startDay(), date) + 1;
			daysField.setText(Long.toString(Math.max(1, Math.min(3650, days))));
		}
		finally
		{
			syncing = false;
		}
	}

	private void setDue(LocalDate date)
	{
		dueDate = date;
		dueButton.setText((date == null ? "No due date" : DATE_FORMAT.format(date)) + "  ▾");
		clearDueButton.setEnabled(date != null);
		updatePerDay();
	}

	// ---------------------------------------------------------------- filling and visibility

	private void fillFrom(Goal g, Integer rememberedKc)
	{
		nameField.setText(g.name);
		chosenIcon = g.icon;
		sourceBox.setSelectedItem(g.source);
		kindBox.setSelectedItem(g.kind);
		resetBox.setSelectedItem(g.resetClock);
		switch (g.source)
		{
			case SKILL_XP:
			case SKILL_LEVEL:
				for (int i = 0; i < skillBox.getItemCount(); i++)
				{
					Object item = skillBox.getItemAt(i);
					if (item instanceof SkillItem && ((SkillItem) item).skill.name().equals(g.sourceKey))
					{
						skillBox.select(item);
					}
				}
				break;
			case BOSS_KC:
				bossBox.select(g.sourceKey);
				break;
			case GAME_DAILY:
				dailyBox.select(GameDaily.fromName(g.sourceKey));
				break;
			case POINTS:
				pointsBox.select(PointSystem.fromName(g.sourceKey));
				break;
			case QUEST:
				questBox.select(QuestData.get(g.sourceKey));
				break;
			case DIARY:
				diaryBox.select(QuestData.get(g.sourceKey));
				break;
			case FARMING_RUN:
				syncing = true;
				runBox.setSelectedItem(RunType.fromName(g.sourceKey));
				syncing = false;
				runSizeField.setText(Integer.toString(Math.max(1, g.runSize)));
				countGuild.setSelected(g.runCountGuild);
				break;
			default:
				break;
		}

		long target = g.target;
		if (g.source == SourceType.SKILL_LEVEL && g.kind == GoalKind.DEADLINE)
		{
			target = g.targetLevel;
		}
		else if (g.targetIsGain)
		{
			target = g.target - g.startValue;
		}
		targetField.setText(Long.toString(target));
		if (g.hasValue())
		{
			currentField.setText(Long.toString(g.currentValue));
		}
		else if (rememberedKc != null)
		{
			currentField.setText(Integer.toString(rememberedKc));
		}

		groupIds.addAll(g.groupIds());
		requireIds.addAll(g.requiredIds());
		if (g.kind == GoalKind.DEADLINE && !g.isUndated())
		{
			dateChosen(LocalDate.ofEpochDay(Math.max(g.endEpochDay, startDay().toEpochDay())));
		}
		else
		{
			setDue(null);
		}

		// The tracked thing is fixed once created.
		sourceBox.setEnabled(false);
		skillBox.setEnabled(false);
		bossBox.setEnabled(false);
		dailyBox.setEnabled(false);
		pointsBox.setEnabled(false);
		questBox.setEnabled(false);
		diaryBox.setEnabled(false);
		runBox.setEnabled(false);
		kindBox.setEnabled(false);
		kindButtons.setEnabled(false);
		startTomorrow.setEnabled(false);
	}

	/**
	 * Tracks changed: farming goals start with sensible defaults (1 run a day, 1 contract check, the run's reset).
	 */
	private void sourceChanged()
	{
		SourceType source = (SourceType) sourceBox.getSelectedItem();
		if (existing == null && !syncing && source != null && source.isFarming())
		{
			kindBox.setSelectedItem(GoalKind.DAILY);
			if (OsrsFormat.parse(targetField.getText()) == null)
			{
				targetField.setText("1");
			}
			if (source == SourceType.FARMING_RUN)
			{
				runChanged();
			}
			else
			{
				resetBox.setSelectedItem(ResetClock.LOCAL_MIDNIGHT);
			}
		}
		updateVisibility();
	}

	/**
	 * A different run picked: its usual number of patches and reset (herbs and allotments follow the game reset).
	 */
	private void runChanged()
	{
		RunType type = (RunType) runBox.getSelectedItem();
		if (type != null && runSizeRow[0] instanceof JLabel)
		{
			// "Patches per run", "Trees per run" or "Bird houses per run".
			((JLabel) runSizeRow[0]).setText(type.perRunLabel());
		}
		if (existing == null && !syncing && type != null)
		{
			runSizeField.setText(Integer.toString(type.defaultSize()));
			resetBox.setSelectedItem(type.defaultReset());
		}
		updateVisibility();
	}

	private void updateVisibility()
	{
		updateIcon();
		SourceType source = (SourceType) sourceBox.getSelectedItem();
		GoalKind kind = (GoalKind) kindBox.getSelectedItem();
		boolean gameDaily = source == SourceType.GAME_DAILY;
		boolean completion = source == SourceType.COMPLETION;
		boolean oneTime = source != null && source.isOneTimeOnly();
		boolean questLike = source != null && source.isQuestLike();
		boolean farming = source != null && source.isFarming();
		if (oneTime && kind != GoalKind.DEADLINE)
		{
			kindBox.setSelectedItem(GoalKind.DEADLINE);
			return;
		}
		if (farming && kind != GoalKind.DAILY)
		{
			// Runs and contract checks are daily tasks.
			kindBox.setSelectedItem(GoalKind.DAILY);
			return;
		}
		boolean deadline = kind == GoalKind.DEADLINE && !gameDaily;

		setRowVisible(skillRow, source == SourceType.SKILL_XP || source == SourceType.SKILL_LEVEL);
		setRowVisible(bossRow, source == SourceType.BOSS_KC);
		setRowVisible(dailyRow, gameDaily);
		setRowVisible(pointsRow, source == SourceType.POINTS);
		setRowVisible(questRow, source == SourceType.QUEST);
		setRowVisible(diaryRow, source == SourceType.DIARY);
		setRowVisible(addRequirementsRow, questLike && existing == null);
		boolean run = source == SourceType.FARMING_RUN;
		setRowVisible(runRow, run);
		setRowVisible(runSizeRow, run);
		setRowVisible(countGuildRow, run && runBox.getSelectedItem() != RunType.BIRD_HOUSE);
		setRowVisible(kindRow, !gameDaily && !oneTime && !farming);
		setRowVisible(targetRow, !gameDaily && !completion && !questLike);
		setRowVisible(currentRow, source == SourceType.BOSS_KC || source == SourceType.MANUAL);
		setRowVisible(daysRow, deadline);
		setRowVisible(dueRow, deadline);
		setRowVisible(tomorrowRow, deadline && existing == null);
		// Daily tasks are never prerequisites, and don't have any either.
		setRowVisible(requiresRow, deadline);
		updateChooserText();
		setRowVisible(resetRow, !gameDaily);

		targetLabel.setText(totalLabel(existing, source, deadline));
		currentLabel.setText(source == SourceType.BOSS_KC ? "Current KC" : "Current amount");
		kindButtons.select(kind == GoalKind.DAILY ? 0 : 1);
		fillQuickPicks(source, deadline);
		updatePerDay();

		// Only a pop-up form resizes its window; inside the side panel the window is RuneLite itself.
		Window window = SwingUtilities.getWindowAncestor(form);
		if (window instanceof JDialog)
		{
			window.pack();
		}
		else
		{
			form.revalidate();
		}
	}

	/**
	 * S10: quick-pick amounts for what the goal tracks.
	 */
	private void fillQuickPicks(SourceType source, boolean deadline)
	{
		quickPicks.removeAll();
		String[] picks = null;
		boolean gain = existing == null || existing.kind != GoalKind.DEADLINE || existing.targetIsGain;
		if (source == SourceType.SKILL_XP && gain)
		{
			picks = deadline ? new String[]{"100k", "500k", "1m"} : new String[]{"10k", "50k", "100k"};
		}
		else if (source == SourceType.BOSS_KC && gain)
		{
			picks = deadline ? new String[]{"10", "50", "100"} : new String[]{"1", "5", "10"};
		}
		else if (source == SourceType.POINTS && gain)
		{
			picks = deadline ? new String[]{"250", "500", "1000"} : new String[]{"50", "100", "250"};
		}
		if (source == SourceType.SKILL_LEVEL && deadline)
		{
			// 1.4.2: levels to gain, added to the skill's current level.
			for (int n : new int[]{1, 3, 5, 10})
			{
				quickPicks.add(Modern.chip("+" + n + (n == 1 ? " lvl" : " lvls"), () -> addLevels(n)));
			}
			quickPicks.setVisible(true);
			refreshQuickPicks();
			return;
		}
		if (picks != null)
		{
			for (String p : picks)
			{
				quickPicks.add(Modern.chip("+" + p, () -> targetField.setText(p)));
			}
		}
		quickPicks.setVisible(picks != null);
		refreshQuickPicks();
	}

	/**
	 * 1.4.4: lay out and repaint the quick picks right away, so the old chips don't stay drawn between the new ones.
	 */
	private void refreshQuickPicks()
	{
		quickPicks.revalidate();
		quickPicks.repaint();
		if (quickPicks.getParent() != null)
		{
			quickPicks.getParent().repaint();
		}
	}

	/**
	 * Set the target level to the chosen skill's current level plus n (at most 99). Before the level is
	 * known (logged out), it adds to the level typed in the box.
	 */
	private void addLevels(int n)
	{
		SkillItem item = skillBox.selectedValue();
		int now = item == null || ctx == null || ctx.plugin == null ? 0 : ctx.plugin.realLevel(item.skill);
		if (now <= 0)
		{
			Long typed = OsrsFormat.parse(targetField.getText());
			now = typed == null ? 1 : (int) Math.min(Experience.MAX_REAL_LEVEL, typed);
		}
		targetField.setText(String.valueOf(Math.min(Experience.MAX_REAL_LEVEL, now + n)));
	}

	/**
	 * S10: "= 100k XP a day" for a goal to gain an amount by a due date.
	 */
	private void updatePerDay()
	{
		SourceType source = (SourceType) sourceBox.getSelectedItem();
		boolean deadline = kindBox.getSelectedItem() == GoalKind.DEADLINE;
		boolean gain = existing == null || existing.targetIsGain;
		Long target = OsrsFormat.parse(targetField.getText());
		String text = "";
		if (deadline && gain && dueDate != null && target != null && target > 0
			&& (source == SourceType.SKILL_XP || source == SourceType.BOSS_KC || source == SourceType.POINTS))
		{
			long days = Math.max(1, ChronoUnit.DAYS.between(startDay(), dueDate) + 1);
			long each = (target + days - 1) / days;
			text = "= " + GoalText.amount(source, each, true) + GoalText.unit(source) + " a day";
		}
		perDay.setText(text);
		perDay.setVisible(!text.isEmpty());
	}

	/**
	 * Goals made before KC (1.1.6) and points (1.3.5) became "to gain" keep their total target.
	 */
	private static String totalLabel(Goal existing, SourceType source, boolean deadline)
	{
		if (existing != null && existing.kind == GoalKind.DEADLINE && !existing.targetIsGain)
		{
			if (existing.source == SourceType.BOSS_KC)
			{
				return "KC goal (total)";
			}
			if (existing.source == SourceType.POINTS)
			{
				return "Points goal (total)";
			}
		}
		return targetLabelFor(source, deadline);
	}

	private static String targetLabelFor(SourceType source, boolean deadline)
	{
		if (!deadline)
		{
			switch (source)
			{
				case BOSS_KC:
					return "Kills per day";
				case SKILL_XP:
				case SKILL_LEVEL:
					return "XP per day";
				case POINTS:
					return "Points per day";
				case FARMING_RUN:
					return "Runs per day";
				case FARMING_CONTRACT:
					return "Checks per day";
				default:
					return "Amount per day";
			}
		}
		switch (source)
		{
			case SKILL_XP:
				return "XP to gain";
			case SKILL_LEVEL:
				return "Target level";
			case BOSS_KC:
				return "Kills to get";
			case POINTS:
				return "Points to gain";
			case QUEST_POINTS:
				return "Quest points goal";
			case COMBAT_LEVEL:
				return "Target combat level";
			default:
				return "Target";
		}
	}

	// ---------------------------------------------------------------- validation and result

	private String validate()
	{
		SourceType source = (SourceType) sourceBox.getSelectedItem();
		if ((source == SourceType.SKILL_XP || source == SourceType.SKILL_LEVEL) && skillBox.selectedValue() == null)
		{
			return "Pick a skill from the list.";
		}
		if (source == SourceType.GAME_DAILY)
		{
			return dailyBox.selectedValue() == null ? "Pick a daily task from the list." : null;
		}
		if (source == SourceType.POINTS && pointsBox.selectedValue() == null)
		{
			return "Pick a points type from the list.";
		}
		if (source == SourceType.BOSS_KC && bossBox.text().isEmpty())
		{
			return "Pick or type a boss name, as it appears in the kill count chat message.";
		}
		if (source == SourceType.QUEST && questBox.selectedValue() == null)
		{
			return "Pick a quest or miniquest from the list.";
		}
		if (source == SourceType.DIARY && diaryBox.selectedValue() == null)
		{
			return "Pick an achievement diary tier from the list.";
		}
		if (source == SourceType.FARMING_RUN)
		{
			if (runBox.getSelectedItem() == null)
			{
				return "Pick a run from the list.";
			}
			Long size = OsrsFormat.parse(runSizeField.getText());
			int max = ((RunType) runBox.getSelectedItem()).maxSize();
			if (size == null || size < 1 || size > max)
			{
				return ((RunType) runBox.getSelectedItem()).perRunLabel() + " must be a whole number from 1 to " + max + ".";
			}
		}
		boolean deadline = kindBox.getSelectedItem() == GoalKind.DEADLINE;
		if (deadline && !daysField.getText().trim().isEmpty() && parseDays() == null)
		{
			return "Number of days must be a whole number from 1 to 3650, or left blank for no due date.";
		}
		boolean dated = deadline && dueDate != null;
		if (source != null && source.isQuestLike())
		{
			return dated && dueDate.isBefore(startDay()) ? "The due date can't be before today." : null;
		}
		if (source == SourceType.COMPLETION)
		{
			if (requireIds.isEmpty())
			{
				return "A completion goal needs at least one goal under \"Requires\".";
			}
			return dated && dueDate.isBefore(startDay()) ? "The due date can't be before today." : null;
		}
		Long target = OsrsFormat.parse(targetField.getText());
		if (target == null || target <= 0)
		{
			return "Enter a target, e.g. 250, 500k or 1.2m.";
		}
		if (source == SourceType.SKILL_LEVEL && deadline && (target < 2 || target > Experience.MAX_REAL_LEVEL))
		{
			return "Target level must be between 2 and 99.";
		}
		if (source == SourceType.COMBAT_LEVEL && (target < 4 || target > 126))
		{
			return "Target combat level must be between 4 and 126.";
		}
		String current = currentField.getText().trim();
		if (currentRow[1].isVisible() && !current.isEmpty() && OsrsFormat.parse(current) == null)
		{
			return "Current amount must be a number, or left blank.";
		}
		if (dated && dueDate.isBefore(startDay()))
		{
			return "The due date can't be before the start date.";
		}
		return null;
	}

	private GoalDraft toDraft()
	{
		GoalDraft d = new GoalDraft();
		d.source = (SourceType) sourceBox.getSelectedItem();
		d.kind = (GoalKind) kindBox.getSelectedItem();
		d.resetClock = (ResetClock) resetBox.getSelectedItem();
		boolean dated = d.kind == GoalKind.DEADLINE && dueDate != null;
		d.endEpochDay = dated ? dueDate.toEpochDay() : 0;
		d.startTomorrow = existing == null && dated && startTomorrow.isSelected();
		d.groups = new ArrayList<>(groupIds);
		d.requires = d.kind == GoalKind.DEADLINE && d.source != SourceType.GAME_DAILY ? new ArrayList<>(requireIds) : new ArrayList<>();
		for (GoalGroup g : newGroups)
		{
			if (groupIds.contains(g.id))
			{
				d.newGroups.add(g);
			}
		}

		d.sourceKey = selectedSourceKey(d.source);
		if (d.source == SourceType.GAME_DAILY)
		{
			d.kind = GoalKind.DAILY;
			d.resetClock = ResetClock.GAME_RESET;
		}
		d.icon = chosenIcon;
		d.tog = fromTog;
		d.togPass = togPass;
		if (d.source.isDailyOnly())
		{
			d.kind = GoalKind.DAILY;
		}
		if (d.source == SourceType.FARMING_RUN)
		{
			Long size = OsrsFormat.parse(runSizeField.getText());
			d.runSize = size == null ? 0 : size.intValue();
			d.runCountGuild = countGuild.isSelected() && runBox.getSelectedItem() != RunType.BIRD_HOUSE;
		}

		Long target = OsrsFormat.parse(targetField.getText());
		d.target = target == null || d.source == SourceType.COMPLETION ? 1 : target;
		if (d.source.isQuestLike())
		{
			// Finished. ("Start ..." goals are only made as requirements.)
			d.target = existing != null ? existing.target : 2;
			d.addRequirements = existing == null && addRequirements.isSelected();
		}
		if (d.source.isOneTimeOnly())
		{
			d.kind = GoalKind.DEADLINE;
		}
		// XP and KC due-date goals are amounts to gain from now ("+50 KC by Friday"), not totals.
		d.targetIsGain = (d.source == SourceType.SKILL_XP || d.source == SourceType.BOSS_KC
			|| d.source == SourceType.POINTS) && d.kind == GoalKind.DEADLINE;

		String current = currentField.getText().trim();
		if (currentRow[1].isVisible() && !current.isEmpty())
		{
			d.knownValue = OsrsFormat.parse(current);
		}

		String name = nameField.getText().trim();
		d.name = name.isEmpty() ? defaultName(d) : name;
		return d;
	}

	/**
	 * The skill, boss, task or point system picked for this source ("" if none applies).
	 */
	private String selectedSourceKey(SourceType source)
	{
		if (source == null)
		{
			return "";
		}
		switch (source)
		{
			case SKILL_XP:
			case SKILL_LEVEL:
				return skillBox.selectedValue() == null ? "" : skillBox.selectedValue().skill.name();
			case BOSS_KC:
				return bossBox.text();
			case POINTS:
				return pointsBox.selectedValue() == null ? "" : pointsBox.selectedValue().name();
			case GAME_DAILY:
				return dailyBox.selectedValue() == null ? "" : dailyBox.selectedValue().name();
			case QUEST:
				return questBox.selectedValue() == null ? "" : questBox.selectedValue().key;
			case DIARY:
				return diaryBox.selectedValue() == null ? "" : diaryBox.selectedValue().key;
			case FARMING_RUN:
				return runBox.getSelectedItem() == null ? "" : ((RunType) runBox.getSelectedItem()).name();
			default:
				return "";
		}
	}

	// ---------------------------------------------------------------- icon

	private String shownIcon()
	{
		if (chosenIcon != null)
		{
			return chosenIcon;
		}
		SourceType source = (SourceType) sourceBox.getSelectedItem();
		return GoalIcons.defaultFor(source == null ? null : source.name(), selectedSourceKey(source));
	}

	private void updateIcon()
	{
		if (icons != null)
		{
			icons.apply(iconLabel, shownIcon(), false);
		}
		iconLabel.setToolTipText(chosenIcon == null ? "Default icon" : "Your chosen icon");
	}

	private void pickIcon()
	{
		if (icons == null || itemManager == null)
		{
			return;
		}
		String picked = IconPicker.show(form, icons, itemManager, ctx == null ? null : ctx.itemNames, shownIcon());
		if (picked == null)
		{
			return;
		}
		chosenIcon = picked.equals(IconPicker.DEFAULT) ? null : picked;
		updateIcon();
	}

	private String defaultName(GoalDraft d)
	{
		switch (d.source)
		{
			case SKILL_XP:
				return GoalText.skillName(d.sourceKey) + (d.kind == GoalKind.DAILY ? " XP" : " +" + OsrsFormat.amount(d.target, true) + " XP");
			case SKILL_LEVEL:
				return GoalText.skillName(d.sourceKey) + " level " + d.target;
			case BOSS_KC:
				return d.sourceKey + (d.kind == GoalKind.DAILY ? " daily" : " +" + d.target + " KC");
			case POINTS:
			{
				String label = PointSystem.fromName(d.sourceKey).toString();
				return d.kind == GoalKind.DAILY ? label : label.replace(" points", "") + " " + d.target + " pts";
			}
			case GAME_DAILY:
				return GameDaily.fromName(d.sourceKey).toString();
			case COMPLETION:
				return "All requirements done";
			case QUEST:
			case DIARY:
			{
				QuestData.Entry e = QuestData.get(d.sourceKey);
				return e == null ? "Goal" : e.type == QuestData.Type.DIARY ? e.name + " diary" : e.name;
			}
			case QUEST_POINTS:
				return d.target + " quest points";
			case COMBAT_LEVEL:
				return "Combat level " + d.target;
			case FARMING_RUN:
			{
				RunType type = RunType.fromName(d.sourceKey);
				String label = type == null ? "Farming run" : type.toString();
				return d.target > 1 ? label + " x" + d.target : label;
			}
			case FARMING_CONTRACT:
				return "Check farming contract";
			default:
				return "Goal";
		}
	}

	/**
	 * Tell the player a goal without a due date goes to Future, unless they've asked not to be told again.
	 */
	private void futureNotice(Component parent, GoalDraft draft)
	{
		boolean undated = draft.kind == GoalKind.DEADLINE && draft.source != SourceType.GAME_DAILY && draft.endEpochDay <= 0;
		if (!undated || (existing != null && existing.isUndated()) || ctx == null || ctx.config.hideFutureNotice())
		{
			return;
		}
		JCheckBox dontShow = new JCheckBox("Do not show this message again");
		JPanel panel = new JPanel(new BorderLayout(0, 8));
		panel.add(Modern.text("\"" + draft.name + "\" has no due date, so it will be placed in Future.\n"
			+ "Give it a due date any time with right-click > Edit."), BorderLayout.CENTER);
		dontShow.setOpaque(false);
		panel.add(dontShow, BorderLayout.SOUTH);
		Modern.show(parent, "No due date", panel, new String[]{"OK"}, false);
		if (dontShow.isSelected())
		{
			ctx.config.hideFutureNotice(true);
		}
	}

	// ---------------------------------------------------------------- preset, groups and requirements

	private void applyPreset(Preset p)
	{
		if (p.source != null)
		{
			sourceBox.setSelectedItem(p.source);
		}
		if (p.skill != null)
		{
			for (int i = 0; i < skillBox.getItemCount(); i++)
			{
				Object item = skillBox.getItemAt(i);
				if (item instanceof SkillItem && ((SkillItem) item).skill == p.skill)
				{
					skillBox.select(item);
				}
			}
		}
		if (p.questKey != null)
		{
			QuestData.Entry e = QuestData.get(p.questKey);
			(e != null && e.type == QuestData.Type.DIARY ? diaryBox : questBox).select(e);
		}
		if (p.target != null)
		{
			targetField.setText(Long.toString(p.target));
		}
		if (p.resetClock != null)
		{
			resetBox.setSelectedItem(p.resetClock);
		}
		if (p.name != null)
		{
			nameField.setText(p.name);
		}
		if (p.groupId != null)
		{
			groupIds.add(p.groupId);
		}
		if (p.endEpochDay > 0)
		{
			dateChosen(LocalDate.ofEpochDay(Math.max(p.endEpochDay, LocalDate.now().toEpochDay())));
		}
	}

	private List<GoalGroup> allGroups()
	{
		List<GoalGroup> all = new ArrayList<>(ctx == null ? new ArrayList<>() : ctx.groups);
		all.addAll(newGroups);
		return all;
	}

	private void updateChooserText()
	{
		List<String> names = new ArrayList<>();
		for (GoalGroup g : allGroups())
		{
			if (groupIds.contains(g.id))
			{
				names.add(g.name);
			}
		}
		names.sort(String.CASE_INSENSITIVE_ORDER);
		groupsButton.setText(shortList(names, "None") + "  ▾");
		List<String> reqs = new ArrayList<>();
		if (ctx != null)
		{
			for (String id : requireIds)
			{
				Goal r = ctx.goalsById.get(id);
				if (r != null)
				{
					reqs.add(r.name);
				}
			}
		}
		reqs.sort(String.CASE_INSENSITIVE_ORDER);
		requiresButton.setText(shortList(reqs, "Nothing") + "  ▾");
	}

	private static String shortList(List<String> names, String none)
	{
		if (names.isEmpty())
		{
			return none;
		}
		String text = String.join(", ", names);
		return text.length() > 28 ? names.size() + " chosen" : text;
	}

	private void chooseGroups()
	{
		List<ChecklistDialog.Choice> choices = new ArrayList<>();
		for (GoalGroup g : allGroups())
		{
			choices.add(new ChecklistDialog.Choice(g.id, g.name));
		}
		List<String> picked = ChecklistDialog.show(form, "Groups", "No groups yet. Click \"New group...\".",
			choices, new HashSet<>(groupIds), null, () ->
			{
				String name = GroupPicker.askName(form, allGroups(), null);
				if (name == null)
				{
					return null;
				}
				GoalGroup group = new GoalGroup(name);
				newGroups.add(group);
				return new ChecklistDialog.Choice(group.id, group.name);
			});
		if (picked != null)
		{
			groupIds.clear();
			groupIds.addAll(picked);
			updateChooserText();
		}
	}

	private void chooseRequires()
	{
		if (ctx == null)
		{
			return;
		}
		String selfId = existing == null ? null : existing.id;
		List<ChecklistDialog.Choice> choices = new ArrayList<>();
		for (Goal g : ctx.allGoals)
		{
			// Daily tasks are never prerequisites. Archived goals already count as done, so they aren't offered.
			if (g.kind == GoalKind.DAILY || g.id.equals(selfId) || (g.archived && !requireIds.contains(g.id)))
			{
				continue;
			}
			choices.add(new ChecklistDialog.Choice(g.id, g.name));
		}
		List<String> picked = ChecklistDialog.show(form, "Requires", "No other goals with a due date yet.",
			choices, new HashSet<>(requireIds),
			ids -> selfId != null && Links.wouldLoop(ctx.allGoals, selfId, ids)
				? "That would make a loop: a goal can't (even indirectly) require itself." : null,
			null);
		if (picked != null)
		{
			requireIds.clear();
			requireIds.addAll(picked);
			updateChooserText();
		}
	}

	// ---------------------------------------------------------------- layout helpers

	private JComponent[] addRow(String label, JComponent field)
	{
		return addRow(Modern.caps(label), field);
	}

	/**
	 * A label with its box underneath, full width, so the form fits the narrow side panel.
	 */
	private JComponent[] addRow(JLabel label, JComponent field)
	{
		GridBagConstraints c = new GridBagConstraints();
		c.gridx = 0;
		c.fill = GridBagConstraints.HORIZONTAL;
		c.weightx = 1;
		c.anchor = GridBagConstraints.WEST;
		if (field instanceof JCheckBox)
		{
			field.setOpaque(false);
		}
		// Tick boxes carry their own text; every other box gets its label above it, even one whose text is set
		// later (the target and current boxes change label with what the goal tracks).
		if (!(field instanceof JCheckBox))
		{
			c.gridy = rowCount++;
			c.insets = new Insets(6, 0, 1, 0);
			form.add(label, c);
		}
		c.gridy = rowCount++;
		c.insets = new Insets(0, 0, 2, 0);
		form.add(field, c);
		return new JComponent[]{label, field};
	}

	private static void setRowVisible(JComponent[] row, boolean visible)
	{
		for (JComponent c : row)
		{
			c.setVisible(visible);
		}
	}

	private static SourceType[] sortedSources()
	{
		SourceType[] values = SourceType.values();
		Arrays.sort(values, Comparator.comparing(v -> v.toString().toLowerCase(Locale.ROOT)));
		return values;
	}

	private static List<SkillItem> skillItems()
	{
		List<SkillItem> list = new ArrayList<>();
		for (Skill s : Skill.values())
		{
			list.add(new SkillItem(s));
		}
		return list;
	}

	/**
	 * Shows a skill by its in-game name ("Woodcutting") rather than its enum name.
	 */
	private static final class SkillItem
	{
		final Skill skill;

		SkillItem(Skill skill)
		{
			this.skill = skill;
		}

		@Override
		public String toString()
		{
			return skill.getName();
		}
	}
}
