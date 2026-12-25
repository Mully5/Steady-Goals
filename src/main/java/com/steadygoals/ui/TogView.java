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

import com.steadygoals.SteadyGoalsConfig;
import com.steadygoals.SteadyGoalsPlugin;
import com.steadygoals.model.Goal;
import com.steadygoals.model.ResetClock;
import com.steadygoals.model.SourceType;
import com.steadygoals.model.TogStatus;
import com.steadygoals.util.OsrsFormat;
import com.steadygoals.util.Search;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import net.runelite.api.Skill;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

/**
 * The Tears of Guthix tab: pick the skill to train, see the last and next visit, whether the XP or quest point
 * condition is met, and which skills need XP first (with "Create task?").
 */
final class TogView
{
	private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("EEE MMM d", Locale.US);
	private static final DateTimeFormatter WHEN_FORMAT = DateTimeFormatter.ofPattern("EEE MMM d, h a", Locale.US);

	private final TogStatus tog;
	private final SteadyGoalsConfig config;
	private final SteadyGoalsPlugin plugin;
	private final boolean canCreate;
	private final Consumer<GoalEditor.Preset> openEditor;
	private final List<Goal> goals;
	private final Consumer<Goal> editGoal;
	private final GoalIcons icons;
	private final JPanel box = new JPanel();
	private final long today = TogStatus.gameDay(System.currentTimeMillis());

	private TogView(TogStatus tog, SteadyGoalsConfig config, SteadyGoalsPlugin plugin, GoalIcons icons, boolean canCreate,
		Consumer<GoalEditor.Preset> openEditor, List<Goal> goals, Consumer<Goal> editGoal)
	{
		this.goals = goals;
		this.editGoal = editGoal;
		this.icons = icons;
		this.tog = tog;
		this.config = config;
		this.plugin = plugin;
		this.canCreate = canCreate;
		this.openEditor = openEditor;
	}

	/**
	 * @param canCreate  whether "Create task?" is enabled (logged in and the data isn't read-only)
	 * @param openEditor opens the add form with a preset
	 * @param goals      every goal, to find ToG tasks already made
	 * @param editGoal   opens the edit form for a goal
	 */
	static JComponent build(TogStatus tog, SteadyGoalsConfig config, SteadyGoalsPlugin plugin, GoalIcons icons,
		boolean canCreate, Consumer<GoalEditor.Preset> openEditor, List<Goal> goals, Consumer<Goal> editGoal)
	{
		return new TogView(tog, config, plugin, icons, canCreate, openEditor, goals, editGoal).build();
	}

	/**
	 * The open ToG task already made for this skill, or null.
	 */
	private Goal existingTask(String skill)
	{
		for (Goal g : goals)
		{
			if (g.tog && !g.archived && !g.isComplete() && g.source == SourceType.SKILL_XP && skill.equals(g.sourceKey))
			{
				return g;
			}
		}
		return null;
	}

	private JComponent build()
	{
		box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
		box.setOpaque(false);
		box.setAlignmentX(Component.LEFT_ALIGNMENT);

		add(bold("Tears of Guthix"));
		add(small("Tears of Guthix gives XP in your lowest-XP skill. Pick the skill you want it to train "
			+ "and see what to do first."));
		add(row(plain("Skill"), skillBox(), BorderLayout.CENTER));
		addVisitRows();
		addConditionRow();
		addGapRows();
		return box;
	}

	private JComboBox<SkillChoice> skillBox()
	{
		JComboBox<SkillChoice> skillBox = new JComboBox<>();
		skillBox.addItem(new SkillChoice(null));
		List<Skill> skills = new ArrayList<>(Arrays.asList(Skill.values()));
		skills.sort(Comparator.comparing(Skill::getName));
		for (Skill s : skills)
		{
			SkillChoice c = new SkillChoice(s);
			skillBox.addItem(c);
			if (s.name().equals(tog.skill))
			{
				skillBox.setSelectedItem(c);
			}
		}
		// Each skill's small icon beside its name.
		skillBox.setRenderer(new DefaultListCellRenderer()
		{
			@Override
			public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected,
				boolean focus)
			{
				JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focus);
				SkillChoice c = (SkillChoice) value;
				label.setIcon(c == null || c.skill == null ? null : skillIcon(c.skill));
				return label;
			}
		});
		skillBox.addActionListener(e ->
		{
			SkillChoice c = (SkillChoice) skillBox.getSelectedItem();
			if (plugin != null && c != null)
			{
				plugin.setTogSkill(c.skill == null ? null : c.skill.name());
			}
		});
		return skillBox;
	}

	private void addVisitRows()
	{
		String visit = tog.lastVisit > 0 ? DAY_FORMAT.format(LocalDate.ofEpochDay(tog.lastVisit)) : "unknown";
		JButton setDate = Ui.smallButton("Set...",
			"Visits are noticed automatically. Use this to type in a visit the plugin missed.");
		setDate.addActionListener(e -> DatePickerPopup.show(setDate,
			LocalDate.ofEpochDay(tog.lastVisit > 0 ? tog.lastVisit : today), LocalDate.now().minusDays(60), date ->
			{
				if (date.isAfter(LocalDate.now()))
				{
					Modern.message(box, "Tears of Guthix", "The last visit can't be in the future.");
				}
				else if (plugin != null)
				{
					plugin.setTogLastVisit(date.toEpochDay());
				}
			}));
		add(row(plain("Last visit: " + visit), setDate, BorderLayout.EAST));

		long next = tog.nextVisit();
		if (next > 0)
		{
			// S32: only the "(2 d)" part is colored: red while there's time left to wait, "(now!)" in green once
			// Juna will let you in (the condition below still has to be met). 1.4.2: it opens at the game reset
			// (00:00 UTC), shown in your own time, with hours left in the last day.
			String countdown = tog.countdown();
			boolean ready = countdown.equals("now!");
			String date = ready ? "now" : WHEN_FORMAT.format(Instant.ofEpochMilli(tog.nextVisitMillis()).atZone(ZoneId.systemDefault()));
			Color colour = ready ? config.aheadColour() : config.behindColour();
			String hex = String.format("#%02x%02x%02x", colour.getRed(), colour.getGreen(), colour.getBlue());
			JLabel when = small("Next visit: " + date);
			when.setText("<html><body style='width:155px'>" + Ui.escape("Next visit: " + date) + " <font color='" + hex
				+ "'>" + ("(" + countdown + ")") + "</font></body></html>");
			add(when);
		}
	}

	private void addConditionRow()
	{
		if (!tog.loggedIn)
		{
			add(small("Log in to check your XP and quest points."));
		}
		else if (tog.xpOrQpKnown())
		{
			JLabel cond = small(tog.xpOrQpMet()
				? "✓ Condition met: 100k XP or 1 quest point since your last visit."
				: "Not yet: you need " + OsrsFormat.amount(TogStatus.XP_NEEDED - tog.xpSince, true)
				+ " more total XP, or 1 quest point, since your last visit.");
			// Red until 100k XP or 1 quest point is reached, then green (S27). Same colors as behind/ahead.
			cond.setForeground(tog.xpOrQpMet() ? config.aheadColour() : config.behindColour());
			add(cond);
		}
		else
		{
			add(small("XP and quest points since your last visit are unknown until the plugin sees a visit."));
		}
	}

	private void addGapRows()
	{
		if (tog.skill == null || !tog.loggedIn)
		{
			return;
		}
		add(Box.createRigidArea(new Dimension(0, 4)));
		if (tog.gaps.isEmpty())
		{
			JLabel ok = small("✓ " + tog.skillLabel + " has the lowest XP, so Tears of Guthix will train it.");
			ok.setForeground(config.aheadColour());
			add(ok);
			return;
		}
		add(small("These skills have less XP than " + tog.skillLabel + ". Get each one past it first:"));
		for (TogStatus.Gap gap : tog.gaps)
		{
			// Once its task exists, the button edits that task instead (S13).
			Goal task = existingTask(gap.skill);
			JButton create = task == null
				? Ui.smallButton("Create task?", "Add a goal to gain this XP by the day before your next visit")
				: Ui.smallButton("Edit task?", "Change the Tears of Guthix task you already made for this skill");
			create.setEnabled(canCreate);
			create.addActionListener(e ->
			{
				if (task == null)
				{
					createTask(gap);
				}
				else
				{
					editGoal.accept(task);
				}
			});
			add(Box.createRigidArea(new Dimension(0, 4)));
			add(gapCard(gap, create, task != null));
		}
	}

	/**
	 * S29: one small card per skill to catch up: icon, skill name, XP needed and the task button.
	 * The outline is the ToG color once a task exists, otherwise a plain gray.
	 */
	private JPanel gapCard(TogStatus.Gap gap, JButton button, boolean hasTask)
	{
		Color outline = hasTask ? config.togColour() : ColorScheme.MEDIUM_GRAY_COLOR;
		JPanel card = new JPanel(new BorderLayout(6, 0))
		{
			@Override
			protected void paintComponent(Graphics g)
			{
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g2.setColor(ColorScheme.DARKER_GRAY_COLOR);
				g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
				g2.setColor(outline);
				g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
				g2.dispose();
			}
		};
		card.setOpaque(false);
		card.setBorder(new EmptyBorder(5, 6, 5, 6));
		card.setAlignmentX(Component.LEFT_ALIGNMENT);

		JLabel icon = new JLabel();
		try
		{
			icon.setIcon(skillIcon(Skill.valueOf(gap.skill)));
		}
		catch (IllegalArgumentException ex)
		{
			// not a skill name: no icon
		}
		card.add(icon, BorderLayout.WEST);

		JPanel text = new JPanel(new GridLayout(2, 1, 0, 0));
		text.setOpaque(false);
		// Long names (Construction, Runecraft...) use the short form so the button still fits.
		JLabel name = new JLabel(gap.label.length() > 10 ? Search.shorten(gap.label) : gap.label);
		name.setToolTipText(gap.label);
		name.setFont(FontManager.getRunescapeSmallFont());
		name.setForeground(Color.WHITE);
		text.add(name);
		text.add(plain("+" + OsrsFormat.amount(gap.xp, true) + " XP"));
		card.add(text, BorderLayout.CENTER);

		JPanel buttonHolder = new JPanel(new GridBagLayout());
		buttonHolder.setOpaque(false);
		buttonHolder.add(button);
		card.add(buttonHolder, BorderLayout.EAST);
		card.setMaximumSize(new Dimension(Integer.MAX_VALUE, card.getPreferredSize().height));
		return card;
	}

	private void createTask(TogStatus.Gap gap)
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
		// S50: the task follows the chosen ToG skill, so it still passes it after that skill gains XP.
		preset.togPass = tog.skill;
		openEditor.accept(preset);
	}

	private Icon skillIcon(Skill skill)
	{
		return icons == null ? null : icons.smallSkill(skill);
	}

	private void add(Component c)
	{
		if (c instanceof JComponent)
		{
			((JComponent) c).setAlignmentX(Component.LEFT_ALIGNMENT);
		}
		box.add(c);
		box.add(Box.createRigidArea(new Dimension(0, 4)));
	}

	/**
	 * A label in the middle with something beside it.
	 */
	private static JPanel row(JComponent label, JComponent other, String otherPlace)
	{
		JPanel row = new JPanel(new BorderLayout(6, 0));
		row.setOpaque(false);
		boolean otherInMiddle = BorderLayout.CENTER.equals(otherPlace);
		row.add(label, otherInMiddle ? BorderLayout.WEST : BorderLayout.CENTER);
		row.add(other, otherPlace);
		return row;
	}

	private static JLabel small(String text)
	{
		JLabel label = new JLabel("<html><body style='width:155px'>" + Ui.escape(text) + "</body></html>");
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
}
