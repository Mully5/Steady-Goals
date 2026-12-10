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

import com.steadygoals.SteadyGoalsPlugin;
import com.steadygoals.model.DailyPlan;
import com.steadygoals.model.Goal;
import com.steadygoals.model.GoalDraft;
import com.steadygoals.model.GoalKind;
import com.steadygoals.model.Overdue;
import com.steadygoals.model.SourceType;
import com.steadygoals.util.GoalText;
import com.steadygoals.util.OsrsFormat;
import java.awt.BorderLayout;
import java.awt.Component;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.Consumer;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

/**
 * A goal card's right-click menu: Edit, favorites, moving, Mark complete, the overdue options, Archive, Restore and
 * Delete.
 */
final class CardMenu
{
	private static final DateTimeFormatter DUE_FORMAT = DateTimeFormatter.ofPattern("EEE MMM d", Locale.US);

	private final Component parent;
	private final Goal goal;
	private final DailyPlan plan;
	private final CardContext ctx;
	private final SteadyGoalsPlugin plugin;
	private final Consumer<Boolean> moveToEdge;
	private final JPopupMenu m = new JPopupMenu();

	private CardMenu(Component parent, Goal goal, DailyPlan plan, CardContext ctx, Consumer<Boolean> moveToEdge)
	{
		this.parent = parent;
		this.goal = goal;
		this.plan = plan;
		this.ctx = ctx;
		this.plugin = ctx.plugin;
		this.moveToEdge = moveToEdge;
	}

	/**
	 * @param parent     the card, used to place dialogs
	 * @param moveToEdge moves the card to the top (true) or bottom (false) of its section; null hides those options
	 */
	static JPopupMenu build(Component parent, Goal goal, DailyPlan plan, CardContext ctx, Consumer<Boolean> moveToEdge)
	{
		return new CardMenu(parent, goal, plan, ctx, moveToEdge).build();
	}

	private JPopupMenu build()
	{
		if (goal.archived)
		{
			item(goal.kind == GoalKind.DAILY ? "Restore (repeat daily again)"
				: goal.missed ? "Restore (try again)" : "Restore (mark not complete)", null,
				() -> plugin.restoreGoal(goal.id));
			m.addSeparator();
			addDelete();
			return m;
		}

		item("Edit...", null, this::edit);
		if (goal.source == SourceType.BOSS_KC || goal.source == SourceType.MANUAL)
		{
			item(goal.source == SourceType.BOSS_KC ? "Set current KC..." : "Set progress...", null, this::promptValue);
		}
		item(goal.favorite ? "Remove from favorites" : "Add to favorites", null,
			() -> plugin.setFavorite(goal.id, !goal.favorite));
		if (moveToEdge != null)
		{
			item("Move to top", null, () -> moveToEdge.accept(true));
			item("Move to bottom", null, () -> moveToEdge.accept(false));
		}

		m.addSeparator();
		if (goal.kind == GoalKind.DAILY)
		{
			addDailyItems();
		}
		else
		{
			addDeadlineItems();
		}
		m.addSeparator();
		addDelete();
		return m;
	}

	private void addDailyItems()
	{
		boolean marked = goal.manualDoneDay != 0 && goal.manualDoneDay == goal.dayEpochDay;
		if (marked)
		{
			item("Undo complete for today", null, () -> plugin.setDoneToday(goal.id, false));
		}
		else if (!plan.isDoneToday())
		{
			item("Mark complete for today", "Use this if the plugin didn't notice you did it. It repeats again tomorrow.",
				() -> plugin.setDoneToday(goal.id, true));
		}
		item("Archive (stop repeating)...", null, () ->
		{
			if (confirm("Stop \"" + goal.name + "\" from repeating?\nIt moves to the Archive with its history, and can be "
				+ "restored.", "Archive", JOptionPane.QUESTION_MESSAGE))
			{
				plugin.archiveGoal(goal.id);
			}
		});
	}

	private void addDeadlineItems()
	{
		if (goal.manualComplete)
		{
			item("Undo complete", null, () -> plugin.setComplete(goal.id, false));
		}
		else if (!plan.isComplete())
		{
			item("Mark complete", "Use this if the plugin can't see that it's finished.",
				() -> plugin.setComplete(goal.id, true));
		}
		if (plan.isComplete())
		{
			item("Move to Finished Archive now", null, () -> plugin.archiveGoal(goal.id));
		}
		if (plan.isOverdue() && !plan.isComplete())
		{
			addOverdueItems();
		}
	}

	private void addOverdueItems()
	{
		m.addSeparator();
		long today = goal.dayEpochDay;
		item("Due tomorrow", "What's left becomes the goal, due tomorrow.", () -> plugin.rebuildGoal(goal.id, today + 1));

		long suggested = Overdue.suggestedEnd(goal, today);
		if (suggested < 0)
		{
			JMenuItem extend = item("Suggested extension",
				"Average daily rate unknown: no progress in the last " + Overdue.PACE_DAYS + " days.", null);
			extend.setEnabled(false);
		}
		else
		{
			item("Suggested extension (due " + DUE_FORMAT.format(LocalDate.ofEpochDay(suggested)) + ")",
				"Based on your average over the last " + Overdue.PACE_DAYS + " days.",
				() -> plugin.rebuildGoal(goal.id, suggested));
		}

		item("Rebuild...", "What's left becomes a new goal with a due date you choose.", () -> promptRebuild(today));
		item("Mark as missed...", null, () ->
		{
			if (confirm("Mark \"" + goal.name + "\" as missed?\nIt moves to the Archive's Missed section, and can be "
				+ "restored.", "Mark as missed", JOptionPane.QUESTION_MESSAGE))
			{
				plugin.markMissed(goal.id);
			}
		});
	}

	private void addDelete()
	{
		item("Delete...", null, () ->
		{
			if (confirm("Delete \"" + goal.name + "\" and its history?", "Delete goal", JOptionPane.WARNING_MESSAGE))
			{
				plugin.removeGoal(goal.id);
			}
		});
	}

	private void edit()
	{
		Integer known = goal.source == SourceType.BOSS_KC ? plugin.rememberedKc(goal.sourceKey) : null;
		GoalDraft draft = GoalEditor.show(parent, goal, known, ctx, null);
		if (draft != null)
		{
			plugin.updateGoal(goal.id, draft);
		}
	}

	private void promptRebuild(long today)
	{
		JSpinner days = new JSpinner(new SpinnerNumberModel(3, 1, 3650, 1));
		JLabel due = new JLabel();
		Runnable update = () -> due.setText("Due " + DUE_FORMAT.format(LocalDate.ofEpochDay(today + (Integer) days.getValue() - 1))
			+ (goal.hasValue() ? ": " + GoalText.amount(goal.source, Math.max(0, goal.target - goal.currentValue),
			ctx.config.compactNumbers()) + GoalText.unit(goal.source) + " to go" : ""));
		days.addChangeListener(e -> update.run());
		update.run();
		JPanel panel = new JPanel(new BorderLayout(0, 6));
		JPanel row = new JPanel(new BorderLayout(6, 0));
		row.add(new JLabel("Number of days, from today"), BorderLayout.WEST);
		row.add(days, BorderLayout.CENTER);
		panel.add(row, BorderLayout.NORTH);
		panel.add(due, BorderLayout.CENTER);
		int answer = JOptionPane.showConfirmDialog(parent, panel, "Rebuild " + goal.name,
			JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
		if (answer == JOptionPane.OK_OPTION)
		{
			plugin.rebuildGoal(goal.id, today + (Integer) days.getValue() - 1);
		}
	}

	private void promptValue()
	{
		String label = goal.source == SourceType.BOSS_KC ? "Current KC:" : "Current amount:";
		Integer known = goal.source == SourceType.BOSS_KC ? plugin.rememberedKc(goal.sourceKey) : null;
		long best = Math.max(goal.hasValue() ? goal.currentValue : -1, known != null ? known : -1);
		String initial = best >= 0 ? Long.toString(best) : "";
		Object input = JOptionPane.showInputDialog(parent, label, goal.name, JOptionPane.PLAIN_MESSAGE, null, null, initial);
		if (input == null)
		{
			return;
		}
		Long value = OsrsFormat.parse(input.toString());
		if (value == null)
		{
			JOptionPane.showMessageDialog(parent, "That isn't a number.", goal.name, JOptionPane.WARNING_MESSAGE);
			return;
		}
		plugin.setManualValue(goal.id, value);
	}

	/**
	 * Add a menu item. {@code action} may be null for an item that does nothing (a disabled one).
	 */
	private JMenuItem item(String text, String tooltip, Runnable action)
	{
		JMenuItem item = new JMenuItem(text);
		item.setToolTipText(tooltip);
		if (action != null)
		{
			item.addActionListener(e -> action.run());
		}
		m.add(item);
		return item;
	}

	private boolean confirm(String message, String title, int messageType)
	{
		return JOptionPane.showConfirmDialog(parent, message, title, JOptionPane.YES_NO_OPTION, messageType)
			== JOptionPane.YES_OPTION;
	}
}
