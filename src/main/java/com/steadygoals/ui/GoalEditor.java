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
import com.steadygoals.util.OsrsFormat;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingUtilities;
import net.runelite.api.Experience;
import net.runelite.api.Skill;

/**
 * The add/edit goal form. Plain Swing dialog; runs on the Swing thread.
 */
final class GoalEditor
{
	private static final String[] BOSSES = {
		"Corrupted Gauntlet", "Gauntlet", "Zulrah", "Vorkath", "Chambers of Xeric", "Theatre of Blood",
		"Tombs of Amascut", "General Graardor", "Kree'Arra", "Commander Zilyana", "K'ril Tsutsaroth", "Nex",
		"Cerberus", "Alchemical Hydra", "Grotesque Guardians", "Abyssal Sire", "Kraken", "Thermonuclear Smoke Devil",
		"Giant Mole", "Kalphite Queen", "King Black Dragon", "Corporeal Beast", "Dagannoth Rex", "Dagannoth Prime",
		"Dagannoth Supreme", "Sarachnis", "Barrows", "Wintertodt", "Tempoross", "Zalcano", "Phantom Muspah",
		"Duke Sucellus", "The Leviathan", "The Whisperer", "Vardorvis", "Araxxor", "TzTok-Jad", "TzKal-Zuk",
	};

	private final JPanel form = new JPanel(new GridBagLayout());
	private final List<JComponent[]> rows = new ArrayList<>();

	private final JTextField nameField = new JTextField(14);
	private final JComboBox<SourceType> sourceBox = new JComboBox<>(SourceType.values());
	private final JComboBox<Skill> skillBox = new JComboBox<>(Skill.values());
	private final JComboBox<String> bossBox = new JComboBox<>(BOSSES);
	private final JComboBox<GameDaily> dailyBox = new JComboBox<>(GameDaily.values());
	private final JComboBox<PointSystem> pointsBox = new JComboBox<>(PointSystem.values());
	private final JComboBox<GoalKind> kindBox = new JComboBox<>(GoalKind.values());
	private final JTextField targetField = new JTextField(10);
	private final JTextField currentField = new JTextField(10);
	private final JSpinner endSpinner = new JSpinner(new SpinnerDateModel());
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
	private final JComponent[] endRow;
	private final JComponent[] resetRow;

	private final Goal existing;

	private GoalEditor(Goal existing)
	{
		this.existing = existing;
		bossBox.setEditable(true);
		endSpinner.setEditor(new JSpinner.DateEditor(endSpinner, "yyyy-MM-dd"));

		addRow("Name", nameField);
		addRow("Tracks", sourceBox);
		skillRow = addRow("Skill", skillBox);
		bossRow = addRow("Boss", bossBox);
		dailyRow = addRow("Task", dailyBox);
		pointsRow = addRow("Points", pointsBox);
		kindRow = addRow("Repeat", kindBox);
		targetRow = addRow(targetLabel, targetField);
		currentRow = addRow(currentLabel, currentField);
		endRow = addRow("Due date", endSpinner);
		resetRow = addRow("Day resets at", resetBox);

		sourceBox.addActionListener(e -> updateVisibility());
		kindBox.addActionListener(e -> updateVisibility());

		if (existing == null)
		{
			setEndDate(LocalDate.now().plusDays(4));
		}
		else
		{
			fillFrom(existing);
		}
		updateVisibility();
	}

	/**
	 * Show the form. Returns null if cancelled.
	 */
	static GoalDraft show(Component parent, Goal existing)
	{
		GoalEditor editor = new GoalEditor(existing);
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

	private void fillFrom(Goal g)
	{
		nameField.setText(g.name);
		sourceBox.setSelectedItem(g.source);
		kindBox.setSelectedItem(g.kind);
		resetBox.setSelectedItem(g.resetClock);
		switch (g.source)
		{
			case SKILL_XP:
			case SKILL_LEVEL:
				try
				{
					skillBox.setSelectedItem(Skill.valueOf(g.sourceKey));
				}
				catch (IllegalArgumentException ignored)
				{
					// unknown skill name in saved data: leave the default
				}
				break;
			case BOSS_KC:
				bossBox.setSelectedItem(g.sourceKey);
				break;
			case GAME_DAILY:
				dailyBox.setSelectedItem(GameDaily.fromName(g.sourceKey));
				break;
			case POINTS:
				pointsBox.setSelectedItem(PointSystem.fromName(g.sourceKey));
				break;
			default:
				break;
		}

		long target = g.target;
		if (g.source == SourceType.SKILL_LEVEL && g.kind == GoalKind.DEADLINE)
		{
			target = g.targetLevel;
		}
		else if (g.source == SourceType.SKILL_XP && g.kind == GoalKind.DEADLINE)
		{
			target = g.target - g.startValue;
		}
		targetField.setText(Long.toString(target));
		if (g.hasValue())
		{
			currentField.setText(Long.toString(g.currentValue));
		}
		setEndDate(LocalDate.ofEpochDay(g.endEpochDay > 0 ? g.endEpochDay : LocalDate.now().toEpochDay()));

		// The tracked thing is fixed once created.
		sourceBox.setEnabled(false);
		skillBox.setEnabled(false);
		bossBox.setEnabled(false);
		dailyBox.setEnabled(false);
		pointsBox.setEnabled(false);
		kindBox.setEnabled(false);
	}

	private void updateVisibility()
	{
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
		setRowVisible(endRow, deadline);
		setRowVisible(resetRow, !gameDaily);

		targetLabel.setText(targetLabelFor(source, deadline));
		currentLabel.setText(source == SourceType.BOSS_KC ? "Current KC" : "Current amount");
		currentField.setToolTipText(source == SourceType.BOSS_KC
			? "Leave blank to use the KC RuneLite remembers, or to wait for your next kill"
			: "Progress so far");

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
				return "Reach KC";
			case POINTS:
				return "Reach points";
			default:
				return "Target";
		}
	}

	private String validate()
	{
		SourceType source = (SourceType) sourceBox.getSelectedItem();
		if (source == SourceType.GAME_DAILY)
		{
			return null;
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
		if (source == SourceType.BOSS_KC && bossName().isEmpty())
		{
			return "Pick or type a boss name, as it appears in the kill count chat message.";
		}
		String current = currentField.getText().trim();
		if (currentRow[1].isVisible() && !current.isEmpty() && OsrsFormat.parse(current) == null)
		{
			return "Current amount must be a number, or left blank.";
		}
		if (deadline && endDate().isBefore(LocalDate.now()))
		{
			return "The due date can't be in the past.";
		}
		return null;
	}

	private GoalDraft toDraft()
	{
		GoalDraft d = new GoalDraft();
		d.source = (SourceType) sourceBox.getSelectedItem();
		d.kind = (GoalKind) kindBox.getSelectedItem();
		d.resetClock = (ResetClock) resetBox.getSelectedItem();
		d.endEpochDay = endDate().toEpochDay();

		switch (d.source)
		{
			case SKILL_XP:
			case SKILL_LEVEL:
				d.sourceKey = ((Skill) skillBox.getSelectedItem()).name();
				break;
			case BOSS_KC:
				d.sourceKey = bossName();
				break;
			case POINTS:
				d.sourceKey = ((PointSystem) pointsBox.getSelectedItem()).name();
				break;
			case GAME_DAILY:
				d.sourceKey = ((GameDaily) dailyBox.getSelectedItem()).name();
				d.kind = GoalKind.DAILY;
				d.resetClock = ResetClock.GAME_RESET;
				break;
			default:
				break;
		}

		Long target = OsrsFormat.parse(targetField.getText());
		d.target = target == null ? 1 : target;
		d.targetIsGain = d.source == SourceType.SKILL_XP && d.kind == GoalKind.DEADLINE;

		String current = currentField.getText().trim();
		if (currentRow[1].isVisible() && !current.isEmpty())
		{
			d.knownValue = OsrsFormat.parse(current);
		}

		String name = nameField.getText().trim();
		d.name = name.isEmpty() ? defaultName(d) : name;
		return d;
	}

	private String defaultName(GoalDraft d)
	{
		switch (d.source)
		{
			case SKILL_XP:
				return Skill.valueOf(d.sourceKey).getName() + (d.kind == GoalKind.DAILY ? " XP" : " +" + OsrsFormat.amount(d.target, true) + " XP");
			case SKILL_LEVEL:
				return Skill.valueOf(d.sourceKey).getName() + " level " + d.target;
			case BOSS_KC:
				return d.sourceKey + (d.kind == GoalKind.DAILY ? " daily" : " " + d.target + " KC");
			case POINTS:
			{
				String label = pointsBox.getSelectedItem().toString();
				return d.kind == GoalKind.DAILY ? label : label.replace(" points", "") + " " + d.target + " pts";
			}
			case GAME_DAILY:
				return dailyBox.getSelectedItem().toString();
			default:
				return "Goal";
		}
	}

	private String bossName()
	{
		Object selected = bossBox.getEditor().getItem();
		return selected == null ? "" : selected.toString().trim();
	}

	private LocalDate endDate()
	{
		Date date = (Date) endSpinner.getValue();
		return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
	}

	private void setEndDate(LocalDate date)
	{
		endSpinner.setValue(Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant()));
	}

	private JComponent[] addRow(String label, JComponent field)
	{
		return addRow(new JLabel(label), field);
	}

	private JComponent[] addRow(JLabel label, JComponent field)
	{
		int y = rows.size();
		GridBagConstraints c = new GridBagConstraints();
		c.gridy = y;
		c.insets = new Insets(3, 3, 3, 6);
		c.anchor = GridBagConstraints.WEST;
		c.gridx = 0;
		form.add(label, c);
		c.gridx = 1;
		c.fill = GridBagConstraints.HORIZONTAL;
		c.weightx = 1;
		form.add(field, c);
		JComponent[] row = {label, field};
		rows.add(row);
		return row;
	}

	private static void setRowVisible(JComponent[] row, boolean visible)
	{
		for (JComponent c : row)
		{
			c.setVisible(visible);
		}
	}
}
