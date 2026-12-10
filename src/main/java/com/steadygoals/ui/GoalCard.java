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
import com.steadygoals.model.Overdue;
import com.steadygoals.model.ResetClock;
import com.steadygoals.model.SourceType;
import com.steadygoals.util.GoalText;
import com.steadygoals.util.OsrsFormat;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.EmptyBorder;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.components.ProgressBar;

/**
 * One goal in the side panel, styled like the Leagues task list: icon on the left, bold title, grey description,
 * a rounded shaded card. Collapsed it shows today's bar; expanded it adds overall progress and history.
 */
class GoalCard extends JPanel
{
	private static final DateTimeFormatter DUE_FORMAT = DateTimeFormatter.ofPattern("EEE MMM d", Locale.US);
	private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("h:mm a", Locale.US);
	private static final Font SYMBOL_FONT = new Font(Font.DIALOG, Font.PLAIN, 11);
	private static final int ARC = 10;
	private static final int TEXT_WIDTH = 125;
	private static final int DRAG_START = 6;
	static final long CELEBRATE_MS = 1400;
	private static final int TOG_BADGE = 16;
	/**
	 * Stone bowl, the item used to catch tears in Tears of Guthix.
	 */
	private static final int TOG_BOWL_ITEM = 4704;

	/**
	 * Optional behaviour supplied by the list the card is in.
	 */
	static final class Hooks
	{
		/**
		 * Move to the top (true) or bottom (false) of its section; null hides those options.
		 */
		Consumer<Boolean> moveToEdge;
		/**
		 * Dragging the card to reorder; null = not draggable.
		 */
		DragListener drag;
		/**
		 * When the celebration started (System.currentTimeMillis), or 0 for none.
		 */
		long celebrateStart;
	}

	interface DragListener
	{
		void dragged(GoalCard card, MouseEvent e);

		void dropped(GoalCard card, MouseEvent e);
	}

	private final Goal goal;
	private final DailyPlan plan;
	private final CardContext ctx;
	private final SteadyGoalsConfig config;
	private final SteadyGoalsPlugin plugin;
	private final GoalIcons icons;
	private final ItemManager itemManager;
	private final Hooks hooks;
	private final boolean compact;
	private final boolean done;
	private final boolean dim;
	private final Color category;
	private final Color outline;
	private final Color tint;
	private final float tintAmount;
	private final JPopupMenu menu;
	private boolean hover;
	private Point pressedAt;
	private boolean dragging;
	/**
	 * Set when a drag ends, so the same mouse release isn't also treated as a click.
	 */
	private boolean dragJustEnded;

	GoalCard(Goal goal, DailyPlan plan, CardContext ctx, boolean expanded, Runnable onToggleExpand, Hooks hooks)
	{
		this.goal = goal;
		this.plan = plan;
		this.ctx = ctx;
		this.config = ctx.config;
		this.plugin = ctx.plugin;
		this.icons = ctx.icons;
		this.itemManager = ctx.itemManager;
		this.hooks = hooks == null ? new Hooks() : hooks;
		this.compact = config.compactNumbers();
		this.done = goal.archived || plan.isDoneToday() || plan.isComplete();
		this.dim = done || plan.isLocked();
		this.category = goal.kind == GoalKind.DAILY ? config.dailyColour() : config.goalColour();
		Color normalOutline = outlineColour();
		// Done and locked cards are only about half greyed, so they stay readable.
		this.outline = dim ? mix(normalOutline, config.doneColour(), 0.5f) : normalOutline;
		// Done and ahead (including finished before the due date): a slight green shade.
		// Overdue: a slight red shade, even on a favorite.
		boolean finishedEarly = plan.isComplete() && goal.kind == GoalKind.DEADLINE && !goal.isUndated()
			&& goal.endEpochDay >= goal.dayEpochDay;
		boolean doneButAhead = done && !goal.archived && (finishedEarly || (!plan.isComplete()
			&& (plan.getSchedule() == DailyPlan.Schedule.AHEAD || plan.isAheadAfterToday())));
		if (doneButAhead)
		{
			this.tint = config.aheadColour();
			this.tintAmount = 0.12f;
		}
		else if (!done && plan.isOverdue())
		{
			this.tint = config.behindColour();
			this.tintAmount = 0.16f;
		}
		else if (!dim && scheduleColour() != null)
		{
			// Behind or ahead keeps its red or green shade even on a favorite (whose outline stays gold).
			this.tint = scheduleColour();
			this.tintAmount = 0.14f;
		}
		else
		{
			this.tint = dim || normalOutline.equals(category) ? null : normalOutline;
			this.tintAmount = 0.14f;
		}
		this.menu = buildMenu();

		setOpaque(false);
		setLayout(new BorderLayout(6, 0));
		setBorder(new EmptyBorder(6, 6, 6, 6));
		add(iconColumn(onToggleExpand), BorderLayout.WEST);

		JPanel column = new JPanel();
		column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
		column.setOpaque(false);
		addRow(column, titleRow(onToggleExpand));
		if (!done || expanded || goal.archived)
		{
			JLabel description = description(goal.archived ? archivedText() : descriptionText());
			onClick(description, onToggleExpand);
			addRow(column, description);
		}
		if (!goal.archived && !plan.isLocked() && (!done || expanded))
		{
			addRow(column, todayBar(expanded));
		}
		if (expanded)
		{
			addDetails(column);
		}
		add(column, BorderLayout.CENTER);

		setComponentPopupMenu(menu);
		setToolTipText("Click to " + (expanded ? "collapse" : "expand") + ". Right-click for options."
			+ (this.hooks.drag != null ? " Drag to move." : ""));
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
		wireDrag(this);
	}

	String goalId()
	{
		return goal.id;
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
		if (goal.favorite)
		{
			return config.favoriteColour();
		}
		Color schedule = scheduleColour();
		return schedule != null ? schedule : category;
	}

	/**
	 * Red when behind or overdue, green when ahead, null otherwise (or once done).
	 */
	private Color scheduleColour()
	{
		if (!done && (plan.isOverdue() || plan.getSchedule() == DailyPlan.Schedule.BEHIND))
		{
			return config.behindColour();
		}
		if (!done && plan.getSchedule() == DailyPlan.Schedule.AHEAD)
		{
			return config.aheadColour();
		}
		return null;
	}

	// ---------------------------------------------------------------- painting

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		int w = getWidth();
		int h = getHeight();
		Color base = dim ? mix(ColorScheme.DARKER_GRAY_COLOR, ColorScheme.DARK_GRAY_COLOR, 0.5f) : ColorScheme.DARKER_GRAY_COLOR;
		if (tint != null)
		{
			base = mix(base, tint, tintAmount);
		}
		if (hover || dragging)
		{
			base = mix(base, Color.WHITE, 0.05f);
		}
		// Soft shading: a touch lighter at the top, a touch darker at the bottom.
		g2.setPaint(new GradientPaint(0, 0, mix(base, Color.WHITE, dim ? 0.04f : 0.06f),
			0, h, mix(base, Color.BLACK, 0.12f)));
		g2.fillRoundRect(0, 0, w - 1, h - 1, ARC, ARC);
		g2.setStroke(new BasicStroke(dim ? 1.2f : 1.6f));
		g2.setColor(outline);
		g2.drawRoundRect(1, 1, w - 3, h - 3, ARC, ARC);
		g2.dispose();
	}

	@Override
	public void paint(Graphics g)
	{
		super.paint(g);
		long start = hooks.celebrateStart;
		if (start <= 0)
		{
			return;
		}
		float t = (System.currentTimeMillis() - start) / (float) CELEBRATE_MS;
		if (t < 0 || t > 1)
		{
			return;
		}
		// Celebration: a gold glow around the card and a few sparks drifting up from the bottom edge.
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		int w = getWidth();
		int h = getHeight();
		int alpha = (int) (255 * (1 - t));
		Color gold = config.favoriteColour();
		g2.setColor(new Color(gold.getRed(), gold.getGreen(), gold.getBlue(), alpha));
		g2.setStroke(new BasicStroke(2.5f));
		g2.drawRoundRect(1, 1, w - 3, h - 3, ARC, ARC);
		Color spark = config.aheadColour();
		for (int i = 0; i < 7; i++)
		{
			float phase = (t + i * 0.13f) % 1f;
			int x = (int) (w * (0.1 + 0.8 * ((i * 37) % 100) / 100.0));
			int y = (int) (h - phase * h);
			int size = 3 + (i % 3);
			g2.setColor(new Color(i % 2 == 0 ? gold.getRed() : spark.getRed(), i % 2 == 0 ? gold.getGreen() : spark.getGreen(),
				i % 2 == 0 ? gold.getBlue() : spark.getBlue(), (int) (alpha * (1 - phase))));
			g2.fillOval(x, y, size, size);
		}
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
			icons.apply(icon, GoalIcons.iconFor(goal), dim);
		}
		icon.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		onClick(icon, onToggleExpand);
		JPanel wrap = new JPanel(new BorderLayout());
		wrap.setOpaque(false);
		wrap.add(icon, BorderLayout.NORTH);
		if (goal.tog && icons != null)
		{
			wrap.add(togBadge(), BorderLayout.CENTER);
		}
		return wrap;
	}

	/**
	 * A small stone bowl (the Tears of Guthix bowl) under the main icon of goals made from the ToG tab.
	 */
	private JComponent togBadge()
	{
		JLabel badge = new JLabel();
		badge.setHorizontalAlignment(JLabel.CENTER);
		badge.setVerticalAlignment(JLabel.TOP);
		badge.setBorder(new EmptyBorder(3, 0, 0, 0));
		badge.setToolTipText("Tears of Guthix goal");
		JLabel holder = new JLabel();
		Runnable copy = () ->
		{
			if (holder.getIcon() instanceof javax.swing.ImageIcon)
			{
				java.awt.Image img = ((javax.swing.ImageIcon) holder.getIcon()).getImage();
				badge.setIcon(new javax.swing.ImageIcon(img.getScaledInstance(TOG_BADGE, TOG_BADGE, java.awt.Image.SCALE_SMOOTH)));
			}
		};
		// The image may arrive later; copy it across (smaller) when it does.
		holder.addPropertyChangeListener("icon", e -> copy.run());
		icons.apply(holder, GoalIcons.ITEM + TOG_BOWL_ITEM, dim);
		copy.run();
		return badge;
	}

	private JPanel titleRow(Runnable onToggleExpand)
	{
		JPanel row = new JPanel(new BorderLayout(4, 0));
		row.setOpaque(false);
		// Hovering over a title cut short with "..." shows the whole name.
		JLabel title = new JLabel(goal.name)
		{
			@Override
			public String getToolTipText(MouseEvent e)
			{
				return getWidth() < getPreferredSize().width ? goal.name : null;
			}
		};
		title.setToolTipText(goal.name);
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(dim ? mix(Color.WHITE, ColorScheme.LIGHT_GRAY_COLOR, 0.5f) : Color.WHITE);
		title.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		onClick(title, onToggleExpand);
		row.add(title, BorderLayout.CENTER);
		if (goal.archived)
		{
			return row;
		}
		JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 0));
		buttons.setOpaque(false);
		JLabel star = symbol(goal.favorite ? "★" : "☆", goal.favorite ? "Remove from favorites" : "Add to favorites");
		star.setForeground(goal.favorite ? config.favoriteColour() : ColorScheme.LIGHT_GRAY_COLOR);
		onClick(star, () -> plugin.setFavorite(goal.id, !goal.favorite));
		buttons.add(star);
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

	private String descriptionText()
	{
		String text = mainDescription();
		String groupText = ctx.groupText(goal);
		return groupText.isEmpty() ? text : text + " · " + groupText;
	}

	private String mainDescription()
	{
		if (plan.isLocked())
		{
			List<String> missing = ctx.missingRequirements(goal);
			return missing.isEmpty() ? "Locked" : "Locked: needs " + String.join(", ", missing);
		}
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
		if (goal.isUndated())
		{
			return what + ", no due date";
		}
		if (plan.isOverdue())
		{
			return what + ", overdue (right-click for options)";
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
		if (goal.source == SourceType.COMPLETION)
		{
			return "Done when its requirements are done";
		}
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

	private void onClick(JComponent c, Runnable action)
	{
		// The drag listener goes first, so it sees the release (and drops the card) before the click handler does.
		wireDrag(c);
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
				else if (e.getButton() == MouseEvent.BUTTON1 && !wasDrag())
				{
					action.run();
				}
			}
		});
	}

	// ---------------------------------------------------------------- dragging

	private void wireDrag(JComponent c)
	{
		MouseAdapter drag = new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				pressedAt = e.getButton() == MouseEvent.BUTTON1 ? e.getPoint() : null;
				dragging = false;
				dragJustEnded = false;
			}

			@Override
			public void mouseDragged(MouseEvent e)
			{
				if (hooks.drag == null || pressedAt == null)
				{
					return;
				}
				if (!dragging && pressedAt.distance(e.getPoint()) >= DRAG_START)
				{
					dragging = true;
					repaint();
				}
				if (dragging)
				{
					hooks.drag.dragged(GoalCard.this, e);
				}
			}

			@Override
			public void mouseReleased(MouseEvent e)
			{
				if (dragging)
				{
					dragging = false;
					dragJustEnded = true;
					repaint();
					if (hooks.drag != null)
					{
						hooks.drag.dropped(GoalCard.this, e);
					}
				}
				pressedAt = null;
			}
		};
		c.addMouseListener(drag);
		c.addMouseMotionListener(drag);
	}

	/**
	 * True once, right after a drag ends, so the release doesn't also count as a click.
	 */
	private boolean wasDrag()
	{
		boolean was = dragJustEnded;
		dragJustEnded = false;
		return was;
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
		if (goal.source == SourceType.COMPLETION)
		{
			int total = Math.max(goal.requiresCount, 1);
			String text = plan.isComplete() ? "Complete!" : goal.requiresDoneCount + " / " + goal.requiresCount + " requirements done";
			return withMenu(new TodayBar(plan.isComplete() ? total : goal.requiresDoneCount, total, -1, fill, text, null, null, false));
		}
		if (plan.isComplete())
		{
			return withMenu(new TodayBar(1, 1, -1, fill, "Complete!", null, null, false));
		}
		if (!plan.hasData())
		{
			String text = goal.source == SourceType.BOSS_KC ? "Waiting for a kill (right-click to set KC)" : "Log in to load progress";
			return withMenu(new TodayBar(0, 1, -1, fill, text, null, null, false));
		}
		if (plan.isFuture())
		{
			// No due date: overall progress instead of a daily amount.
			long span = Math.max(1, goal.target - goal.startValue);
			long gained = Math.max(0, Math.min(span, goal.currentValue - goal.startValue));
			String text = amount(gained) + " / " + amount(span) + unit() + " overall";
			return withMenu(new TodayBar(gained, span, -1, fill, text, null, null, false));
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
			if (goal.hasValue() && goal.source != SourceType.COMPLETION && !plan.isFuture())
			{
				addRow(body, overallBar());
			}
			addRow(body, smallLabel(daysLeftText()));
			if (!goal.requiredIds().isEmpty())
			{
				addRow(body, description(requiresText()));
			}
			if (goal.hasValue() && !plan.isComplete() && !plan.isFuture() && !plan.isLocked())
			{
				addRow(body, withMenu(new HistoryChart(goal.history, goal.startEpochDay, goal.dayEpochDay,
					plan.getTodayProgress(), plan.getBaseDaily(), category, amount(plan.getBaseDaily()) + unit())));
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

	private String requiresText()
	{
		StringBuilder sb = new StringBuilder("Requires: ");
		boolean first = true;
		for (String id : goal.requiredIds())
		{
			Goal r = ctx.goalsById.get(id);
			if (r == null)
			{
				continue;
			}
			sb.append(first ? "" : ", ").append(r.name).append(ctx.doneIds.contains(id) ? " (done)" : "");
			first = false;
		}
		return sb.toString();
	}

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
		if (goal.missed)
		{
			return "Missed " + when;
		}
		return goal.isComplete() ? "Finished " + when : "Archived " + when;
	}

	private String daysLeftText()
	{
		if (plan.isComplete())
		{
			return "Finished";
		}
		if (goal.isUndated())
		{
			return "No due date: right-click > Edit to set one";
		}
		LocalDate due = LocalDate.ofEpochDay(goal.endEpochDay);
		if (plan.isLocked())
		{
			return "Due " + DUE_FORMAT.format(due) + " (counts once unlocked)";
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
			String label = goal.kind == GoalKind.DAILY ? "Restore (repeat daily again)"
				: goal.missed ? "Restore (try again)" : "Restore (mark not complete)";
			JMenuItem restore = new JMenuItem(label);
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
			GoalDraft draft = GoalEditor.show(this, goal, known, ctx, null);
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

		if (hooks.moveToEdge != null)
		{
			JMenuItem top = new JMenuItem("Move to top");
			top.addActionListener(e -> hooks.moveToEdge.accept(true));
			m.add(top);
			JMenuItem bottom = new JMenuItem("Move to bottom");
			bottom.addActionListener(e -> hooks.moveToEdge.accept(false));
			m.add(bottom);
		}

		m.addSeparator();
		if (goal.kind == GoalKind.DAILY)
		{
			addDailyItems(m);
		}
		else
		{
			addDeadlineItems(m);
		}
		m.addSeparator();
		m.add(deleteItem());
		return m;
	}

	private void addDailyItems(JPopupMenu m)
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

	private void addDeadlineItems(JPopupMenu m)
	{
		if (goal.manualComplete)
		{
			JMenuItem undo = new JMenuItem("Undo complete");
			undo.addActionListener(e -> plugin.setComplete(goal.id, false));
			m.add(undo);
		}
		else if (!plan.isComplete())
		{
			JMenuItem complete = new JMenuItem("Mark complete");
			complete.setToolTipText("Use this if the plugin can't see that it's finished.");
			complete.addActionListener(e -> plugin.setComplete(goal.id, true));
			m.add(complete);
		}
		if (plan.isComplete())
		{
			JMenuItem archive = new JMenuItem("Move to Finished Archive now");
			archive.addActionListener(e -> plugin.archiveGoal(goal.id));
			m.add(archive);
		}
		if (plan.isOverdue() && !plan.isComplete())
		{
			m.addSeparator();
			long today = goal.dayEpochDay;
			JMenuItem tomorrow = new JMenuItem("Due tomorrow");
			tomorrow.setToolTipText("What's left becomes the goal, due tomorrow.");
			tomorrow.addActionListener(e -> plugin.rebuildGoal(goal.id, today + 1));
			m.add(tomorrow);

			long suggested = Overdue.suggestedEnd(goal, today);
			JMenuItem extend = new JMenuItem(suggested < 0 ? "Suggested extension"
				: "Suggested extension (due " + DUE_FORMAT.format(LocalDate.ofEpochDay(suggested)) + ")");
			if (suggested < 0)
			{
				extend.setEnabled(false);
				extend.setToolTipText("Average daily rate unknown: no progress in the last " + Overdue.PACE_DAYS + " days.");
			}
			else
			{
				extend.setToolTipText("Based on your average over the last " + Overdue.PACE_DAYS + " days.");
				extend.addActionListener(e -> plugin.rebuildGoal(goal.id, suggested));
			}
			m.add(extend);

			JMenuItem rebuild = new JMenuItem("Rebuild...");
			rebuild.setToolTipText("What's left becomes a new goal with a due date you choose.");
			rebuild.addActionListener(e -> promptRebuild(today));
			m.add(rebuild);

			JMenuItem missed = new JMenuItem("Mark as missed...");
			missed.addActionListener(e ->
			{
				int answer = JOptionPane.showConfirmDialog(this,
					"Mark \"" + goal.name + "\" as missed?\nIt moves to the Archive's Missed section, and can be restored.",
					"Mark as missed", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
				if (answer == JOptionPane.YES_OPTION)
				{
					plugin.markMissed(goal.id);
				}
			});
			m.add(missed);
		}
	}

	private void promptRebuild(long today)
	{
		JSpinner days = new JSpinner(new SpinnerNumberModel(3, 1, 3650, 1));
		JLabel due = new JLabel();
		Runnable update = () -> due.setText("Due " + DUE_FORMAT.format(LocalDate.ofEpochDay(today + (Integer) days.getValue() - 1))
			+ (goal.hasValue() ? ": " + amount(Math.max(0, goal.target - goal.currentValue)) + unit() + " to go" : ""));
		days.addChangeListener(e -> update.run());
		update.run();
		JPanel panel = new JPanel(new BorderLayout(0, 6));
		JPanel row = new JPanel(new BorderLayout(6, 0));
		row.add(new JLabel("Number of days, from today"), BorderLayout.WEST);
		row.add(days, BorderLayout.CENTER);
		panel.add(row, BorderLayout.NORTH);
		panel.add(due, BorderLayout.CENTER);
		int answer = JOptionPane.showConfirmDialog(this, panel, "Rebuild " + goal.name,
			JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
		if (answer == JOptionPane.OK_OPTION)
		{
			plugin.rebuildGoal(goal.id, today + (Integer) days.getValue() - 1);
		}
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
