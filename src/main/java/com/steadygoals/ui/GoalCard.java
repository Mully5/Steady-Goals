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
import com.steadygoals.model.DailyPlan;
import com.steadygoals.model.DayRecord;
import com.steadygoals.model.Goal;
import com.steadygoals.model.GoalDraft;
import com.steadygoals.model.GoalKind;
import com.steadygoals.model.ResetClock;
import com.steadygoals.model.SourceType;
import com.steadygoals.util.GoalText;
import com.steadygoals.util.OsrsFormat;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.IntConsumer;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.border.EmptyBorder;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.components.ProgressBar;

/**
 * One task in the side panel, styled like a list entry: icon on the left, bold title with a grey
 * description underneath, and today's bar below.
 * <ul>
 *   <li>Click the icon, title or description to expand. Due-date goals add the overall bar, "xx d left" and a
 *   daily history chart; daily tasks add their reset time and how many of the last 7 days were done.</li>
 *   <li>Done for today / completed: grey with a faded icon, title only until expanded.</li>
 * </ul>
 * Outline: gold for favorites, red when behind, green when ahead, otherwise the category colour
 * (daily tasks light grey, due-date goals blue). Behind, ahead and favorite cards also get a faint tint of
 * that colour; a finished-for-today card that's ahead of plan keeps a muted green tint. Every card is softly
 * shaded with rounded corners.
 */
class GoalCard extends JPanel
{
	private static final DateTimeFormatter DUE_FORMAT = DateTimeFormatter.ofPattern("EEE MMM d", Locale.US);
	private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("h:mm a", Locale.US);
	private static final Font SYMBOL_FONT = new Font(Font.DIALOG, Font.PLAIN, 11);
	private static final int ARC = 10;
	/**
	 * Width the description wraps at, in pixels.
	 */
	private static final int TEXT_WIDTH = 135;

	private final Goal goal;
	private final DailyPlan plan;
	private final SteadyGoalsConfig config;
	private final SteadyGoalsPlugin plugin;
	private final GoalIcons icons;
	private final ItemManager itemManager;
	private final boolean compact;
	private final boolean done;
	private final Color category;
	private final Color outline;
	private final Color tint;
	private final float tintAmount;
	private final JPopupMenu menu;
	private boolean hover;

	/**
	 * @param onToggleExpand called when the card is clicked to expand or collapse it
	 * @param onMove         called with -1 (up) or +1 (down) when an arrow is clicked
	 */
	GoalCard(Goal goal, DailyPlan plan, SteadyGoalsConfig config, SteadyGoalsPlugin plugin, GoalIcons icons,
		ItemManager itemManager, boolean expanded, Runnable onToggleExpand, IntConsumer onMove)
	{
		this.goal = goal;
		this.plan = plan;
		this.config = config;
		this.plugin = plugin;
		this.icons = icons;
		this.itemManager = itemManager;
		this.compact = config.compactNumbers();
		this.done = goal.archived || plan.isDoneToday() || plan.isComplete();
		this.category = done ? config.doneColour()
			: goal.kind == GoalKind.DAILY ? config.dailyColour() : config.goalColour();
		this.outline = outlineColour();
		boolean doneButAhead = done && !goal.archived && !plan.isComplete()
			&& (plan.getSchedule() == DailyPlan.Schedule.AHEAD || plan.isAheadAfterToday());
		this.tint = doneButAhead ? config.aheadColour() : done || outline.equals(category) ? null : outline;
		this.tintAmount = doneButAhead ? 0.07f : 0.14f;
		this.menu = buildMenu();

		setOpaque(false);
		setLayout(new BorderLayout(6, 0));
		setBorder(new EmptyBorder(6, 6, 6, 6));

		add(iconColumn(onToggleExpand), BorderLayout.WEST);

		JPanel column = new JPanel();
		column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
		column.setOpaque(false);
		addRow(column, titleRow(onToggleExpand, onMove));
		if (!done || expanded || goal.archived)
		{
			JLabel description = description(goal.archived ? archivedText() : descriptionText());
			onClick(description, onToggleExpand);
			addRow(column, description);
		}
		if (!goal.archived && (!done || expanded))
		{
			addRow(column, todayBar(expanded));
		}
		if (expanded)
		{
			addDetails(column);
		}
		add(column, BorderLayout.CENTER);

		setComponentPopupMenu(menu);
		setToolTipText("Click to " + (expanded ? "collapse" : "expand") + ". Right-click to edit, update or delete.");
		addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseEntered(MouseEvent e)
			{
				setHover(true);
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				// Moving onto a child component also counts as leaving; only clear when really outside.
				if (!contains(e.getPoint()))
				{
					setHover(false);
				}
			}
		});
	}

	private void setHover(boolean hover)
	{
		if (this.hover != hover)
		{
			this.hover = hover;
			repaint();
		}
	}

	private Color outlineColour()
	{
		if (done)
		{
			return config.doneColour();
		}
		if (goal.favorite)
		{
			return config.favoriteColour();
		}
		if (plan.isOverdue() || plan.getSchedule() == DailyPlan.Schedule.BEHIND)
		{
			return config.behindColour();
		}
		if (plan.getSchedule() == DailyPlan.Schedule.AHEAD)
		{
			return config.aheadColour();
		}
		return category;
	}

	// ---------------------------------------------------------------- painting

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		int w = getWidth();
		int h = getHeight();

		Color base = done ? ColorScheme.DARK_GRAY_COLOR : ColorScheme.DARKER_GRAY_COLOR;
		if (tint != null)
		{
			base = mix(base, tint, tintAmount);
		}
		if (hover)
		{
			base = mix(base, Color.WHITE, 0.05f);
		}
		// Soft shading: a touch lighter at the top, a touch darker at the bottom.
		g2.setPaint(new GradientPaint(0, 0, mix(base, Color.WHITE, done ? 0.02f : 0.06f),
			0, h, mix(base, Color.BLACK, 0.12f)));
		g2.fillRoundRect(0, 0, w - 1, h - 1, ARC, ARC);

		g2.setStroke(new BasicStroke(done ? 1f : 1.6f));
		g2.setColor(outline);
		g2.drawRoundRect(1, 1, w - 3, h - 3, ARC, ARC);
		g2.dispose();
	}

	private static Color mix(Color a, Color b, float amount)
	{
		float k = 1 - amount;
		return new Color(
			Math.round(a.getRed() * k + b.getRed() * amount),
			Math.round(a.getGreen() * k + b.getGreen() * amount),
			Math.round(a.getBlue() * k + b.getBlue() * amount));
	}

	// ---------------------------------------------------------------- icon, title and description

	private JComponent iconColumn(Runnable onToggleExpand)
	{
		JLabel icon = new JLabel();
		icon.setPreferredSize(new Dimension(GoalIcons.SIZE, GoalIcons.SIZE));
		if (icons != null)
		{
			icons.apply(icon, GoalIcons.iconFor(goal), done);
		}
		icon.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		onClick(icon, onToggleExpand);

		JPanel wrap = new JPanel(new BorderLayout());
		wrap.setOpaque(false);
		wrap.add(icon, BorderLayout.NORTH);
		return wrap;
	}

	private JPanel titleRow(Runnable onToggleExpand, IntConsumer onMove)
	{
		JPanel row = new JPanel(new BorderLayout(4, 0));
		row.setOpaque(false);

		JLabel title = new JLabel(goal.name);
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(done ? ColorScheme.LIGHT_GRAY_COLOR : Color.WHITE);
		title.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		onClick(title, onToggleExpand);
		row.add(title, BorderLayout.CENTER);

		JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 0));
		buttons.setOpaque(false);
		if (goal.archived)
		{
			row.add(buttons, BorderLayout.EAST);
			return row;
		}

		JLabel star = symbol(goal.favorite ? "★" : "☆", goal.favorite ? "Remove from favorites" : "Add to favorites");
		star.setForeground(goal.favorite ? config.favoriteColour() : ColorScheme.LIGHT_GRAY_COLOR);
		onClick(star, () -> plugin.setFavorite(goal.id, !goal.favorite));
		buttons.add(star);

		JLabel up = symbol("▲", "Move up (resets at midnight)");
		onClick(up, () -> onMove.accept(-1));
		buttons.add(up);

		JLabel down = symbol("▼", "Move down (resets at midnight)");
		onClick(down, () -> onMove.accept(1));
		buttons.add(down);

		row.add(buttons, BorderLayout.EAST);
		return row;
	}

	private JLabel description(String text)
	{
		JLabel label = new JLabel("<html><body style='width:" + TEXT_WIDTH + "px'>" + escape(text) + "</body></html>");
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(ColorScheme.LIGHT_GRAY_COLOR.darker());
		label.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		label.setComponentPopupMenu(menu);
		return label;
	}

	/**
	 * One line on what the goal tracks and when it's due, e.g. "Mining XP, due Sat Dec 12".
	 */
	private String descriptionText()
	{
		String what = whatText();
		if (goal.source == SourceType.GAME_DAILY)
		{
			return "Game daily, resets " + gameResetLocalTime();
		}
		if (goal.kind == GoalKind.DAILY)
		{
			return what + ", every day";
		}
		if (plan.isComplete())
		{
			return what + ", complete";
		}
		if (plan.isOverdue())
		{
			return what + ", overdue";
		}
		if (plan.isNotStarted())
		{
			return what + ", starts tomorrow";
		}
		long today = goal.dayEpochDay;
		if (goal.endEpochDay <= today)
		{
			return what + ", due today";
		}
		return what + ", due " + DUE_FORMAT.format(LocalDate.ofEpochDay(goal.endEpochDay));
	}

	private String whatText()
	{
		String what = GoalText.tracks(goal.source, goal.sourceKey);
		return goal.source == SourceType.SKILL_LEVEL ? what + " " + goal.targetLevel : what;
	}

	private static String escape(String text)
	{
		return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
	}

	private JLabel symbol(String text, String tooltip)
	{
		JLabel label = new JLabel(text);
		label.setFont(SYMBOL_FONT);
		label.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		label.setToolTipText(tooltip);
		label.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		return label;
	}

	/**
	 * Left click runs the action; right click still opens the card's menu. Hovering keeps the card highlighted.
	 */
	private void onClick(JComponent c, Runnable action)
	{
		c.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseEntered(MouseEvent e)
			{
				setHover(true);
			}

			@Override
			public void mousePressed(MouseEvent e)
			{
				if (e.isPopupTrigger())
				{
					menu.show(c, e.getX(), e.getY());
				}
			}

			@Override
			public void mouseReleased(MouseEvent e)
			{
				if (e.isPopupTrigger())
				{
					menu.show(c, e.getX(), e.getY());
				}
				else if (e.getButton() == MouseEvent.BUTTON1)
				{
					action.run();
				}
			}
		});
	}

	// ---------------------------------------------------------------- today bar

	private JComponent todayBar(boolean expanded)
	{
		Color fill = done ? config.doneColour().brighter() : category;

		if (goal.source == SourceType.GAME_DAILY)
		{
			String text = !goal.hasValue() ? "Log in to check" : plan.isDoneToday() ? "Done for today" : "Not done yet";
			return withMenu(new TodayBar(goal.hasValue() && plan.isDoneToday() ? 1 : 0, 1, -1, fill, text, null, null, false));
		}
		if (!plan.hasData())
		{
			String text = goal.source == SourceType.BOSS_KC ? "Waiting for a kill (right-click to set KC)" : "Log in to load progress";
			return withMenu(new TodayBar(0, 1, -1, fill, text, null, null, false));
		}
		if (plan.isComplete())
		{
			return withMenu(new TodayBar(1, 1, -1, fill, "Complete!", null, null, false));
		}
		if (plan.isOverdue())
		{
			return withMenu(new TodayBar(0, 1, -1, config.behindColour(),
				"Overdue: " + amount(plan.getRemaining()) + unit() + " left", null, null, false));
		}
		if (plan.isNotStarted())
		{
			return withMenu(new TodayBar(0, 1, -1, fill,
				"Starts tomorrow: " + amount(plan.getBaseDaily()) + unit() + " a day", null, null, false));
		}

		// Expanded cards say "due today" so the top bar can't be mistaken for the overall goal.
		String text = amount(plan.getTodayProgress()) + " / " + amount(plan.getBaseDaily()) + unit()
			+ (expanded ? " due today" : "");
		String adjust = null;
		Color adjustColour = null;
		boolean bold = false;
		long adj = plan.getAdjustment();
		if (adj > 0)
		{
			adjust = "(" + signed(adj) + ")";
			adjustColour = config.behindColour();
		}
		else if (adj < 0)
		{
			adjust = "(" + signed(adj) + ")";
			adjustColour = config.aheadColour();
			bold = true;
		}
		String shortText = amount(plan.getTodayProgress()) + " / " + amount(plan.getBaseDaily()) + (expanded ? " today" : "");
		return withMenu(new TodayBar(plan.getTodayProgress(), plan.getBarFull(), plan.getBarMarker(),
			fill, text, adjust, adjustColour, bold).withShortText(shortText));
	}

	private JComponent withMenu(JComponent c)
	{
		c.setComponentPopupMenu(menu);
		return c;
	}

	// ---------------------------------------------------------------- expanded details

	private void addDetails(JPanel body)
	{
		if (goal.kind == GoalKind.DEADLINE)
		{
			if (goal.hasValue())
			{
				addRow(body, overallBar());
			}
			addRow(body, smallLabel(daysLeftText()));
			if (goal.hasValue() && !plan.isComplete())
			{
				addRow(body, withMenu(new HistoryChart(goal.history, goal.startEpochDay, goal.dayEpochDay,
					plan.getTodayProgress(), plan.getBaseDaily(), category)));
			}
		}
		else
		{
			addRow(body, smallLabel(goal.resetClock == ResetClock.GAME_RESET
				? "Resets at the game reset (" + gameResetLocalTime() + ")"
				: "Resets at midnight"));
			addRow(body, smallLabel(lastWeekText()));
		}
	}

	/**
	 * Stack rows at their own height, full width, with a small gap between them.
	 */
	private static void addRow(JPanel body, JComponent row)
	{
		if (body.getComponentCount() > 0)
		{
			body.add(Box.createRigidArea(new Dimension(0, 3)));
		}
		row.setAlignmentX(Component.LEFT_ALIGNMENT);
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
		body.add(row);
	}

	private ProgressBar overallBar()
	{
		// Progress toward this goal only (e.g. 125k / 250k gained), not the skill's total XP or the boss's total KC.
		long span = Math.max(1, goal.target - goal.startValue);
		long gained = Math.max(0, Math.min(span, goal.currentValue - goal.startValue));
		int percent = (int) (gained * 100 / span);

		ProgressBar bar = new ProgressBar();
		bar.setMaximumValue(100);
		bar.setValue(percent);
		bar.setBackground(ColorScheme.DARK_GRAY_COLOR);
		bar.setForeground(plan.isComplete() ? ColorScheme.PROGRESS_COMPLETE_COLOR : category);
		String label = amount(gained) + " / " + amount(span) + unit() + " (" + percent + "%)";
		if (goal.source == SourceType.SKILL_LEVEL)
		{
			label = amount(gained) + " / " + amount(span) + " XP to lvl " + goal.targetLevel;
		}
		bar.setCenterLabel(label);
		bar.setToolTipText("Progress toward this goal: " + percent + "%");
		bar.setComponentPopupMenu(menu);
		return bar;
	}

	private String archivedText()
	{
		String when = DUE_FORMAT.format(LocalDate.ofEpochDay(goal.archivedEpochDay));
		if (goal.kind == GoalKind.DAILY)
		{
			return "Stopped repeating " + when;
		}
		return goal.isComplete() ? "Finished " + when : "Archived " + when;
	}

	private String daysLeftText()
	{
		LocalDate due = LocalDate.ofEpochDay(goal.endEpochDay);
		if (plan.isComplete())
		{
			return "Finished";
		}
		if (plan.isOverdue())
		{
			return "Was due " + DUE_FORMAT.format(due);
		}
		if (plan.isNotStarted())
		{
			return "Starts tomorrow, " + plan.getDaysLeft() + " d (due " + DUE_FORMAT.format(due) + ")";
		}
		long days = plan.hasData() ? plan.getDaysLeft() : goal.endEpochDay - goal.dayEpochDay + 1;
		return days + " d left (due " + DUE_FORMAT.format(due) + ")";
	}

	private String lastWeekText()
	{
		int doneDays = plan.isDoneToday() ? 1 : 0;
		if (goal.history != null)
		{
			for (DayRecord r : goal.history)
			{
				if (r.done && r.day > goal.dayEpochDay - 7)
				{
					doneDays++;
				}
			}
		}
		return "Done " + doneDays + " of the last 7 days";
	}

	private JLabel smallLabel(String text)
	{
		JLabel label = new JLabel(text);
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(ColorScheme.LIGHT_GRAY_COLOR.darker());
		label.setComponentPopupMenu(menu);
		return label;
	}

	private static String gameResetLocalTime()
	{
		// 00:00 UTC shown in the player's time zone; daylight saving is handled by the zone rules.
		Instant nextReset = LocalDate.now(ZoneOffset.UTC).plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
		return TIME_FORMAT.format(nextReset.atZone(ZoneId.systemDefault()));
	}

	// ---------------------------------------------------------------- formatting

	private String amount(long value)
	{
		return GoalText.amount(goal.source, value, compact);
	}

	private String signed(long value)
	{
		return GoalText.signed(goal.source, value, compact);
	}

	private String unit()
	{
		return GoalText.unit(goal.source);
	}

	// ---------------------------------------------------------------- menu

	private JPopupMenu buildMenu()
	{
		JPopupMenu m = new JPopupMenu();

		if (goal.archived)
		{
			JMenuItem restore = new JMenuItem(goal.kind == GoalKind.DAILY ? "Restore (repeat daily again)" : "Restore");
			restore.addActionListener(e -> plugin.restoreGoal(goal.id));
			m.add(restore);
			m.addSeparator();
			m.add(deleteItem());
			return m;
		}

		JMenuItem edit = new JMenuItem("Edit...");
		edit.addActionListener(e ->
		{
			Integer known = goal.source == SourceType.BOSS_KC ? plugin.rememberedKc(goal.sourceKey) : null;
			GoalDraft draft = GoalEditor.show(this, goal, known, icons, itemManager);
			if (draft != null)
			{
				plugin.updateGoal(goal.id, draft);
			}
		});
		m.add(edit);

		if (goal.source == SourceType.BOSS_KC || goal.source == SourceType.MANUAL)
		{
			JMenuItem set = new JMenuItem(goal.source == SourceType.BOSS_KC ? "Set current KC..." : "Set progress...");
			set.addActionListener(e -> promptValue());
			m.add(set);
		}

		JMenuItem fav = new JMenuItem(goal.favorite ? "Remove from favorites" : "Add to favorites");
		fav.addActionListener(e -> plugin.setFavorite(goal.id, !goal.favorite));
		m.add(fav);

		if (goal.kind == GoalKind.DAILY)
		{
			boolean marked = goal.manualDoneDay != 0 && goal.manualDoneDay == goal.dayEpochDay;
			if (marked)
			{
				JMenuItem undo = new JMenuItem("Undo complete for today");
				undo.addActionListener(e -> plugin.setDoneToday(goal.id, false));
				m.add(undo);
			}
			else if (!plan.isDoneToday())
			{
				JMenuItem complete = new JMenuItem("Mark complete for today");
				complete.setToolTipText("Use this if the plugin didn't notice you did it. It repeats again tomorrow.");
				complete.addActionListener(e -> plugin.setDoneToday(goal.id, true));
				m.add(complete);
			}

			JMenuItem archive = new JMenuItem("Archive (stop repeating)...");
			archive.addActionListener(e ->
			{
				int answer = JOptionPane.showConfirmDialog(this,
					"Stop \"" + goal.name + "\" from repeating?\nIt moves to the Archive with its history, and can be restored.",
					"Archive", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
				if (answer == JOptionPane.YES_OPTION)
				{
					plugin.archiveGoal(goal.id);
				}
			});
			m.add(archive);
		}
		else if (plan.isComplete())
		{
			JMenuItem archive = new JMenuItem("Move to Finished Archive now");
			archive.addActionListener(e -> plugin.archiveGoal(goal.id));
			m.add(archive);
		}

		m.addSeparator();
		m.add(deleteItem());
		return m;
	}

	private JMenuItem deleteItem()
	{
		JMenuItem delete = new JMenuItem("Delete...");
		delete.addActionListener(e ->
		{
			int answer = JOptionPane.showConfirmDialog(this, "Delete \"" + goal.name + "\" and its history?", "Delete goal",
				JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
			if (answer == JOptionPane.YES_OPTION)
			{
				plugin.removeGoal(goal.id);
			}
		});
		return delete;
	}

	private void promptValue()
	{
		String label = goal.source == SourceType.BOSS_KC ? "Current KC:" : "Current amount:";
		Integer known = goal.source == SourceType.BOSS_KC ? plugin.rememberedKc(goal.sourceKey) : null;
		long best = Math.max(goal.hasValue() ? goal.currentValue : -1, known != null ? known : -1);
		String initial = best >= 0 ? Long.toString(best) : "";
		Object input = JOptionPane.showInputDialog(this, label, goal.name, JOptionPane.PLAIN_MESSAGE, null, null, initial);
		if (input == null)
		{
			return;
		}
		Long value = OsrsFormat.parse(input.toString());
		if (value == null)
		{
			JOptionPane.showMessageDialog(this, "That isn't a number.", goal.name, JOptionPane.WARNING_MESSAGE);
			return;
		}
		plugin.setManualValue(goal.id, value);
	}
}
