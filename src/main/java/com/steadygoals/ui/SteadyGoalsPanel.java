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
import com.steadygoals.GoalTracker;
import com.steadygoals.model.DailyPlan;
import com.steadygoals.model.Goal;
import com.steadygoals.model.GoalDraft;
import com.steadygoals.model.TaskOrder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.inject.Inject;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.PluginErrorPanel;

/**
 * Side panel: one list of task cards, ordered by {@link TaskOrder}.
 * Only touched on the Swing thread; it is rebuilt from snapshots the plugin hands it.
 */
public class SteadyGoalsPanel extends PluginPanel
{
	private final SteadyGoalsConfig config;
	private final JPanel list = new JPanel();
	private final JButton addButton = new JButton("+ Add goal");
	private SteadyGoalsPlugin plugin;

	/**
	 * Which cards are expanded. Kept only while the client runs.
	 */
	private final Set<String> expanded = new HashSet<>();

	@Inject
	SteadyGoalsPanel(SteadyGoalsConfig config)
	{
		this.config = config;

		setLayout(new BorderLayout(0, 8));
		setBorder(new EmptyBorder(10, 10, 10, 10));
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		JPanel header = new JPanel(new BorderLayout());
		header.setOpaque(false);
		JLabel title = new JLabel("Steady Goals");
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(Color.WHITE);
		header.add(title, BorderLayout.WEST);

		addButton.setFocusPainted(false);
		addButton.addActionListener(e ->
		{
			GoalDraft draft = GoalEditor.show(this, null);
			if (draft != null && plugin != null)
			{
				plugin.addGoal(draft);
			}
		});
		header.add(addButton, BorderLayout.EAST);
		add(header, BorderLayout.NORTH);

		list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
		list.setOpaque(false);
		add(list, BorderLayout.CENTER);
	}

	public void setPlugin(SteadyGoalsPlugin plugin)
	{
		this.plugin = plugin;
	}

	public void rebuild(boolean loaded, List<Goal> goals, List<String> dayOrder)
	{
		list.removeAll();
		addButton.setEnabled(loaded);

		if (!loaded)
		{
			showMessage("Log in to see your goals", "Goals are saved separately for each account.");
		}
		else if (goals.isEmpty())
		{
			showMessage("No goals yet", "Click \"+ Add goal\" to plan a goal with a due date, or a task to do every day.");
		}
		else
		{
			List<DailyPlan> plans = new ArrayList<>();
			for (Goal g : goals)
			{
				plans.add(DailyPlan.of(g, GoalTracker.todayFor(g)));
			}
			List<TaskOrder.Entry> ordered = TaskOrder.sort(goals, plans, dayOrder);
			expanded.retainAll(ids(ordered));

			for (TaskOrder.Entry e : ordered)
			{
				if (e.plan.isComplete() && !config.showCompleted())
				{
					continue;
				}
				String id = e.goal.id;
				GoalCard card = new GoalCard(e.goal, e.plan, config, plugin, expanded.contains(id),
					() -> toggleExpanded(id, goals, dayOrder),
					delta -> move(ordered, id, delta));
				addCard(card);
			}
		}

		list.revalidate();
		list.repaint();
	}

	private void toggleExpanded(String id, List<Goal> goals, List<String> dayOrder)
	{
		if (!expanded.remove(id))
		{
			expanded.add(id);
		}
		rebuild(true, goals, dayOrder);
	}

	private void move(List<TaskOrder.Entry> ordered, String id, int delta)
	{
		List<String> ids = TaskOrder.move(ordered, id, delta);
		if (ids != null && plugin != null)
		{
			plugin.setDayOrder(ids);
		}
	}

	private static Set<String> ids(List<TaskOrder.Entry> entries)
	{
		Set<String> ids = new HashSet<>();
		for (TaskOrder.Entry e : entries)
		{
			ids.add(e.goal.id);
		}
		return ids;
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
