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
import com.steadygoals.model.GoalKind;
import com.steadygoals.model.ResetClock;
import com.steadygoals.model.SourceType;
import com.steadygoals.util.GoalText;
import com.steadygoals.util.OsrsFormat;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import net.runelite.api.Experience;
import net.runelite.api.Skill;
import net.runelite.client.game.ItemManager;

/**
 * The add/edit goal form. Plain Swing dialog; runs on the Swing thread.
 * <p>
 * Due-date goals take either a number of days or a due date (picked from a calendar);
 * changing one updates the other.
 */
final class GoalEditor
{
	private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("EEE MMM d, yyyy", Locale.US);

	static final String[] BOSSES = {
		"Abyssal Sire", "Alchemical Hydra", "Araxxor", "Barrows", "Callisto", "Cerberus", "Chambers of Xeric",
		"Commander Zilyana", "Corporeal Beast", "Corrupted Gauntlet", "Dagannoth Prime", "Dagannoth Rex",
		"Dagannoth Supreme", "Duke Sucellus", "Gauntlet", "General Graardor", "Giant Mole", "Grotesque Guardians",
		"K'ril Tsutsaroth", "Kalphite Queen", "King Black Dragon", "Kraken", "Kree'Arra", "Nex", "Nightmare",
		"Phantom Muspah", "Sarachnis", "Scurrius", "Tempoross", "The Leviathan", "The Whisperer",
		"Theatre of Blood", "Thermonuclear Smoke Devil", "Tombs of Amascut", "TzKal-Zuk", "TzTok-Jad",
		"Vardorvis", "Venenatis", "Vet'ion", "Vorkath", "Wintertodt", "Zalcano", "Zulrah",
	};

	private final JPanel form = new JPanel(new GridBagLayout());
	private int rowCount;

	private final JTextField nameField = new JTextField(14);
	private final JComboBox<SourceType> sourceBox = new JComboBox<>(sortedSources());
	private final SearchableComboBox<SkillItem> skillBox = new SearchableComboBox<>(skillItems(), false);
	private final SearchableComboBox<String> bossBox = new SearchableComboBox<>(Arrays.asList(BOSSES), true);
	private final SearchableComboBox<GameDaily> dailyBox = new SearchableComboBox<>(Arrays.asList(GameDaily.values()), false);
	private final SearchableComboBox<PointSystem> pointsBox = new SearchableComboBox<>(Arrays.asList(PointSystem.values()), false);
	private final JComboBox<GoalKind> kindBox = new JComboBox<>(GoalKind.values());
	private final JTextField targetField = new JTextField(10);
	private final JTextField currentField = new JTextField(10);
	private final JSpinner daysSpinner = new JSpinner(new SpinnerNumberModel(5, 1, 3650, 1));
	private final JButton dueButton = new JButton();
	private final JCheckBox startTomorrow = new JCheckBox("Start tomorrow?");
	private final JComboBox<ResetClock> resetBox = new JComboBox<>(ResetClock.values());

	private final JLabel targetLabel = new JLabel();
	private final JLabel currentLabel = new JLabel();

	private final JComponent[] skillRow;
	private final JComponent[] bossRow;
	private final JComponent[] dailyRow;
	private final JComponent[] pointsRow;
	private final JComponent[] kindRow;
	private final JComponent[] targetRow;
	private final JComponent[] currentRow;
	private final JComponent[] daysRow;
	private final JComponent[] dueRow;
	private final JComponent[] tomorrowRow;
	private final JComponent[] resetRow;

	private final JLabel iconLabel = new JLabel();
	private final JButton iconButton = new JButton("Change...");
	private final GoalIcons icons;
	private final ItemManager itemManager;
	/**
	 * Icon the player picked, or null for the default.
	 */
	private String chosenIcon;

	private final Goal existing;
	private LocalDate dueDate;
	private boolean syncing;

	private GoalEditor(Goal existing, Integer rememberedKc, GoalIcons icons, ItemManager itemManager)
	{
		this.existing = existing;
		this.icons = icons;
		this.itemManager = itemManager;

		JPanel dueWrap = new JPanel(new BorderLayout());
		dueWrap.add(dueButton, BorderLayout.CENTER);

		addRow("Name", nameField);
		addRow("Tracks", sourceBox);
		skillRow = addRow("Skill", skillBox);
		bossRow = addRow("Boss", bossBox);
		dailyRow = addRow("Task", dailyBox);
		pointsRow = addRow("Points", pointsBox);
		kindRow = addRow("Repeat", kindBox);
		targetRow = addRow(targetLabel, targetField);
		currentRow = addRow(currentLabel, currentField);
		daysRow = addRow("Number of days", daysSpinner);
		dueRow = addRow("Due date", dueWrap);
		tomorrowRow = addRow(new JLabel(""), startTomorrow);
		resetRow = addRow("Day resets at", resetBox);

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

		sourceBox.addActionListener(e -> updateVisibility());
		kindBox.addActionListener(e -> updateVisibility());
		daysSpinner.addChangeListener(e -> daysChanged());
		startTomorrow.addActionListener(e -> daysChanged());
		dueButton.addActionListener(e -> DatePickerPopup.show(dueButton, dueDate, startDay(), this::dateChosen));
		currentField.setToolTipText("Leave blank to use the KC RuneLite remembers, or to wait for your next kill");

		if (existing == null)
		{
			skillBox.select(skillBox.getItemAt(0));
			bossBox.select("");
			dailyBox.select(dailyBox.getItemAt(0));
			pointsBox.select(pointsBox.getItemAt(0));
			daysChanged();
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
	static GoalDraft show(Component parent, Goal existing, Integer rememberedKc, GoalIcons icons, ItemManager itemManager)
	{
		GoalEditor editor = new GoalEditor(existing, rememberedKc, icons, itemManager);
		String title = existing == null ? "Add goal" : "Edit goal";
		while (true)
		{
			int result = JOptionPane.showConfirmDialog(parent, editor.form, title,
				JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
			if (result != JOptionPane.OK_OPTION)
			{
				return null;
			}
			String error = editor.validate();
			if (error == null)
			{
				return editor.toDraft();
			}
			JOptionPane.showMessageDialog(parent, error, title, JOptionPane.WARNING_MESSAGE);
		}
	}

	// ---------------------------------------------------------------- days <-> due date

	private LocalDate startDay()
	{
		if (existing != null)
		{
			return LocalDate.ofEpochDay(Math.max(existing.startEpochDay, LocalDate.now().toEpochDay()));
		}
		return startTomorrow.isSelected() ? LocalDate.now().plusDays(1) : LocalDate.now();
	}

	private LocalDate goalStart()
	{
		return existing != null ? LocalDate.ofEpochDay(existing.startEpochDay) : startDay();
	}

	private void daysChanged()
	{
		if (syncing)
		{
			return;
		}
		int days = (Integer) daysSpinner.getValue();
		setDue(goalStart().plusDays(days - 1));
	}

	private void dateChosen(LocalDate date)
	{
		setDue(date);
		syncing = true;
		try
		{
			long days = ChronoUnit.DAYS.between(goalStart(), date) + 1;
			daysSpinner.setValue((int) Math.max(1, Math.min(3650, days)));
		}
		finally
		{
			syncing = false;
		}
	}

	private void setDue(LocalDate date)
	{
		dueDate = date;
		dueButton.setText(DATE_FORMAT.format(date) + "  ▾");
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

		if (g.kind == GoalKind.DEADLINE)
		{
			syncing = true;
			daysSpinner.setValue((int) Math.max(1, Math.min(3650, g.endEpochDay - g.startEpochDay + 1)));
			syncing = false;
			setDue(LocalDate.ofEpochDay(g.endEpochDay));
		}
		else
		{
			daysChanged();
		}

		// The tracked thing is fixed once created.
		sourceBox.setEnabled(false);
		skillBox.setEnabled(false);
		bossBox.setEnabled(false);
		dailyBox.setEnabled(false);
		pointsBox.setEnabled(false);
		kindBox.setEnabled(false);
		startTomorrow.setEnabled(false);
	}

	private void updateVisibility()
	{
		updateIcon();
		SourceType source = (SourceType) sourceBox.getSelectedItem();
		GoalKind kind = (GoalKind) kindBox.getSelectedItem();
		boolean gameDaily = source == SourceType.GAME_DAILY;
		boolean deadline = kind == GoalKind.DEADLINE && !gameDaily;

		setRowVisible(skillRow, source == SourceType.SKILL_XP || source == SourceType.SKILL_LEVEL);
		setRowVisible(bossRow, source == SourceType.BOSS_KC);
		setRowVisible(dailyRow, gameDaily);
		setRowVisible(pointsRow, source == SourceType.POINTS);
		setRowVisible(kindRow, !gameDaily);
		setRowVisible(targetRow, !gameDaily);
		setRowVisible(currentRow, source == SourceType.BOSS_KC || source == SourceType.MANUAL);
		setRowVisible(daysRow, deadline);
		setRowVisible(dueRow, deadline);
		setRowVisible(tomorrowRow, deadline);
		setRowVisible(resetRow, !gameDaily);

		targetLabel.setText(existing != null && existing.source == SourceType.BOSS_KC && !existing.targetIsGain
			? "KC goal (total)" : targetLabelFor(source, deadline));
		currentLabel.setText(source == SourceType.BOSS_KC ? "Current KC" : "Current amount");

		Window window = SwingUtilities.getWindowAncestor(form);
		if (window != null)
		{
			window.pack();
		}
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
				return "Points goal";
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
		Long target = OsrsFormat.parse(targetField.getText());
		if (target == null || target <= 0)
		{
			return "Enter a target, e.g. 250, 500k or 1.2m.";
		}
		boolean deadline = kindBox.getSelectedItem() == GoalKind.DEADLINE;
		if (source == SourceType.SKILL_LEVEL && deadline && (target < 2 || target > Experience.MAX_REAL_LEVEL))
		{
			return "Target level must be between 2 and 99.";
		}
		String current = currentField.getText().trim();
		if (currentRow[1].isVisible() && !current.isEmpty() && OsrsFormat.parse(current) == null)
		{
			return "Current amount must be a number, or left blank.";
		}
		if (deadline && dueDate.isBefore(goalStart()))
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
		d.endEpochDay = dueDate.toEpochDay();
		d.startTomorrow = existing == null && startTomorrow.isSelected();

		d.sourceKey = selectedSourceKey(d.source);
		if (d.source == SourceType.GAME_DAILY)
		{
			d.kind = GoalKind.DAILY;
			d.resetClock = ResetClock.GAME_RESET;
		}
		d.icon = chosenIcon;

		Long target = OsrsFormat.parse(targetField.getText());
		d.target = target == null ? 1 : target;
		// XP and KC due-date goals are amounts to gain from now ("+50 KC by Friday"), not totals.
		d.targetIsGain = (d.source == SourceType.SKILL_XP || d.source == SourceType.BOSS_KC) && d.kind == GoalKind.DEADLINE;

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
		String picked = IconPicker.show(form, icons, itemManager, shownIcon());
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
			default:
				return "Goal";
		}
	}

	// ---------------------------------------------------------------- layout helpers

	private JComponent[] addRow(String label, JComponent field)
	{
		return addRow(new JLabel(label), field);
	}

	private JComponent[] addRow(JLabel label, JComponent field)
	{
		GridBagConstraints c = new GridBagConstraints();
		c.gridy = rowCount++;
		c.insets = new Insets(3, 3, 3, 6);
		c.anchor = GridBagConstraints.WEST;
		c.gridx = 0;
		form.add(label, c);
		c.gridx = 1;
		c.fill = GridBagConstraints.HORIZONTAL;
		c.weightx = 1;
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
