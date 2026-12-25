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
import com.steadygoals.SteadyGoalsConfig;
import com.steadygoals.SteadyGoalsPlugin;
import com.steadygoals.model.DailyPlan;
import com.steadygoals.model.DayRecord;
import com.steadygoals.model.Goal;
import com.steadygoals.model.GoalKind;
import com.steadygoals.model.Overdue;
import com.steadygoals.model.ResetClock;
import com.steadygoals.model.RunType;
import com.steadygoals.model.SourceType;
import com.steadygoals.quest.QuestData;
import com.steadygoals.quest.QuestStates;
import com.steadygoals.util.GoalText;
import com.steadygoals.util.Search;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.RescaleOp;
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
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.border.EmptyBorder;
import net.runelite.api.gameval.ItemID;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

/**
 * One goal in the side panel, styled like the Leagues task list: icon on the left, bold title, grey description,
 * a rounded shaded card. Collapsed it shows today's bar; expanded it adds overall progress and history.
 */
class GoalCard extends JPanel
{
	private static final DateTimeFormatter DUE_FORMAT = DateTimeFormatter.ofPattern("EEE MMM d", Locale.US);
	private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("h:mm a", Locale.US);
	private static final Font SYMBOL_FONT = new Font(Font.DIALOG, Font.PLAIN, 11);
	private static final int ARC = 14;
	/**
	 * S9 A: the kind of goal shows as a stripe down the left edge instead of an outline.
	 */
	private static final int STRIPE = 5;
	private static final int TEXT_WIDTH = 125;
	private static final int DRAG_START = 6;
	static final long CELEBRATE_MS = 1400;
	private static final int TOG_BADGE = 16;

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
		this.category = typeColour(goal, config);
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
			this.tintAmount = 0.26f;
		}
		else if (!dim && scheduleColour() != null)
		{
			// Behind or ahead: a red or green shade on the dark card.
			this.tint = scheduleColour();
			this.tintAmount = 0.14f;
		}
		else
		{
			this.tint = null;
			this.tintAmount = 0.14f;
		}
		this.menu = CardMenu.build(this, goal, plan, ctx, this.hooks.moveToEdge);

		setOpaque(false);
		setLayout(new BorderLayout(6, 0));
		setBorder(new EmptyBorder(6, 6 + STRIPE, 6, 6));
		add(iconColumn(onToggleExpand), BorderLayout.WEST);

		JPanel column = new JPanel();
		column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
		column.setOpaque(false);
		addRow(column, titleRow(onToggleExpand));
		if (!done && !expanded && !goal.archived && plan.isOverdue())
		{
			// S9 A: an overdue goal says so with a red tag instead of the usual line.
			addRow(column, overdueRow(onToggleExpand));
		}
		else if (!done || expanded || goal.archived)
		{
			String text = goal.archived ? archivedText() : descriptionText();
			// One short line while collapsed (S2); the whole text, wrapped, once opened.
			JLabel description = expanded ? description(text) : oneLine(Search.shorten(text), text);
			onClick(description, onToggleExpand);
			addRow(column, description);
		}
		String hint = combatHintText();
		if (hint != null)
		{
			// S20: the single skill raises that reach the combat level, shown open or closed.
			JLabel hintLabel = expanded ? description(hint) : oneLine(Search.shorten(hint), hint);
			onClick(hintLabel, onToggleExpand);
			addRow(column, hintLabel);
		}
		if (!goal.archived && !plan.isLocked() && (!done || expanded))
		{
			addRow(column, todayBar(expanded));
		}
		else if (done && !expanded && showsDayMarks())
		{
			// S21: a multi-day goal done for today shows how far along the whole goal is, day by day.
			addRow(column, dayMarksBar());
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

	/**
	 * The outline shows the kind of task (S15); behind / ahead show as the card's shade instead.
	 */
	private Color outlineColour()
	{
		return category;
	}

	static Color typeColour(Goal goal, SteadyGoalsConfig config)
	{
		return CardColours.typeColour(goal, config);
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
		Smooth.on(g2);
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
		// S9 A: a flat rounded card with the kind of goal as a stripe down the left edge, no outline.
		// The stripe is cut to the card's shape with smooth edges (1.4.2: a clip drew them jagged).
		RoundRectangle2D shape = new RoundRectangle2D.Float(0, 0, w, h, ARC, ARC);
		g2.setColor(base);
		g2.fill(shape);
		g2.setColor(outline);
		Smooth.fillInside(g2, shape, 0, STRIPE);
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
		// A green box around the bowl marks ToG tasks (S15).
		Color box = dim ? mix(TOG_BOX, config.doneColour(), 0.5f) : TOG_BOX;
		badge.setToolTipText("Tears of Guthix goal");
		JLabel holder = new JLabel();
		Runnable copy = () ->
		{
			if (holder.getIcon() instanceof javax.swing.ImageIcon)
			{
				Image img = ((ImageIcon) holder.getIcon()).getImage();
				badge.setIcon(new ImageIcon(lighter(img, box)));
			}
		};
		// The image may arrive later; copy it across (smaller) when it does.
		holder.addPropertyChangeListener("icon", e -> copy.run());
		icons.apply(holder, GoalIcons.ITEM + ItemID.TOG_BOWL, dim);
		copy.run();
		return badge;
	}

	/**
	 * The stone bowl is dark grey, like the cards: brighten it so it stands out.
	 */
	private static final Color TOG_BOX = new Color(76, 175, 80);

	private static Image lighter(Image img, Color box)
	{
		BufferedImage out = new BufferedImage(TOG_BADGE, TOG_BADGE, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = out.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g.drawImage(img, 2, 2, TOG_BADGE - 4, TOG_BADGE - 4, null);
		g.dispose();
		// Scale red, green and blue up and leave transparency alone.
		BufferedImage bright = new RescaleOp(new float[]{1.7f, 1.7f, 1.7f, 1f}, new float[]{30f, 30f, 30f, 0f}, null)
			.filter(out, null);
		Graphics2D b = bright.createGraphics();
		b.setColor(box);
		b.drawRect(0, 0, TOG_BADGE - 1, TOG_BADGE - 1);
		b.dispose();
		return bright;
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
		// Favorites: gold title as well as the gold star.
		Color titleColour = goal.favorite ? config.favoriteColour() : Color.WHITE;
		title.setForeground(dim ? mix(titleColour, ColorScheme.LIGHT_GRAY_COLOR, 0.5f) : titleColour);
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
		JLabel label = new JLabel("<html><body style='width:" + TEXT_WIDTH + "px'>" + Ui.escape(text) + "</body></html>");
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(ColorScheme.LIGHT_GRAY_COLOR.darker());
		label.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		label.setComponentPopupMenu(menu);
		return label;
	}

	/**
	 * A red "OVERDUE" tag with the due date (S9 A).
	 */
	private JComponent overdueRow(Runnable onToggleExpand)
	{
		JPanel row = new JPanel(new BorderLayout(4, 0));
		row.setOpaque(false);
		JLabel tag = new JLabel("OVERDUE")
		{
			@Override
			protected void paintComponent(Graphics g)
			{
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g2.setColor(config.behindColour());
				g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 6, 6);
				g2.dispose();
				super.paintComponent(g);
			}
		};
		tag.setFont(FontManager.getRunescapeSmallFont());
		tag.setForeground(Color.WHITE);
		tag.setBorder(new EmptyBorder(0, 4, 0, 4));
		tag.setComponentPopupMenu(menu);
		row.add(tag, BorderLayout.WEST);
		String since = "since " + DUE_FORMAT.format(LocalDate.ofEpochDay(goal.endEpochDay));
		JLabel when = oneLine(since, descriptionText());
		when.setForeground(mix(config.behindColour(), Color.WHITE, 0.45f));
		onClick(when, onToggleExpand);
		onClick(tag, onToggleExpand);
		row.add(when, BorderLayout.CENTER);
		return row;
	}

	private JLabel oneLine(String shortText, String fullText)
	{
		JLabel label = new JLabel(shortText)
		{
			@Override
			public String getToolTipText(MouseEvent e)
			{
				// Only when the line is cut off with "..." (B7).
				return getWidth() < getPreferredSize().width ? fullText : null;
			}
		};
		label.setToolTipText(fullText);
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(ColorScheme.LIGHT_GRAY_COLOR.darker());
		label.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		label.setComponentPopupMenu(menu);
		return label;
	}

	/**
	 * "To get there: +3 Attack or Strength, or ..." for an unfinished combat level goal, else null.
	 */
	private String combatHintText()
	{
		if (goal.source != SourceType.COMBAT_LEVEL || goal.archived || plan.isComplete()
			|| goal.combatHint == null || goal.combatHint.isEmpty())
		{
			return null;
		}
		return "To get there: " + goal.combatHint;
	}

	private String descriptionText()
	{
		String text = mainDescription();
		String groupText = ctx.groupText(goal);
		return groupText.isEmpty() ? text : text + " · " + groupText;
	}

	private String mainDescription()
	{
		if (plan.isLocked() && goal.source.isQuestLike())
		{
			return GoalText.questState(goal) + ", " + goal.requiresDoneCount + " of " + goal.requiresCount
				+ " requirements done";
		}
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
		if (goal.source.isFarming())
		{
			return farmingStatus();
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
		switch (goal.source)
		{
			case QUEST:
			{
				QuestData.Entry e = QuestData.get(goal.sourceKey);
				String type = e != null && e.type == QuestData.Type.MINIQUEST ? "Miniquest" : "Quest";
				return goal.target < QuestStates.FINISHED ? type + " (start it)" : type;
			}
			case DIARY:
				return "Achievement diary";
			case QUEST_POINTS:
				return "Quest points";
			case COMBAT_LEVEL:
				return "Combat level " + goal.target;
			case FARMING_RUN:
			{
				RunType type = RunType.fromName(goal.sourceKey);
				return Math.max(1, goal.runSize) + " " + (type == null ? "patches" : type.patches()) + " a run";
			}
			case FARMING_CONTRACT:
				return "Farming contract";
			default:
				break;
		}
		String what = GoalText.tracks(goal.source, goal.sourceKey);
		if (goal.source == SourceType.SKILL_LEVEL)
		{
			return what + " " + goal.targetLevel + (goal.boostable ? " (boostable)" : "");
		}
		if (goal.tog && goal.togPass != null)
		{
			// S50: the target rises with the ToG skill.
			return what + " to pass " + GoalText.skillName(goal.togPass);
		}
		return what;
	}

	/**
	 * Farming runs and the contract (1.5.1): where the run stands, or when the next one is ready.
	 */
	private String farmingStatus()
	{
		long now = System.currentTimeMillis();
		if (goal.source == SourceType.FARMING_CONTRACT)
		{
			if (plan.isWaiting() && goal.contractReadyAt > now)
			{
				return "Waiting: ready in " + duration(goal.contractReadyAt - now);
			}
			if (goal.contractReadyAt > now)
			{
				return "Farming contract, next check in " + duration(goal.contractReadyAt - now);
			}
			return goal.contractReadyAt > 0 ? "Farming contract: ready to check" : "Farming contract, every day";
		}
		int planted = goal.runPatchKeys().size();
		if (planted > 0)
		{
			RunType rt = RunType.fromName(goal.sourceKey);
			return planted + " / " + Math.max(1, goal.runSize) + " " + (rt == null ? "patches planted" : rt.unit() + " " + rt.doneWord());
		}
		if (goal.runReady(now))
		{
			return "Run ready!";
		}
		if (goal.runReadyAt > now)
		{
			return "Next run ready in " + duration(goal.runReadyAt - now);
		}
		return whatText() + ", every day";
	}

	/**
	 * "52 min", "1 h 5 min" or "1 d 4 h".
	 */
	static String duration(long millis)
	{
		long minutes = Math.max(1, (millis + 59_999) / 60_000);
		if (minutes < 60)
		{
			return minutes + " min";
		}
		long hours = minutes / 60;
		if (hours < 24)
		{
			long rest = minutes % 60;
			return rest == 0 ? hours + " h" : hours + " h " + rest + " min";
		}
		long rest = hours % 24;
		return rest == 0 ? hours / 24 + " d" : hours / 24 + " d " + rest + " h";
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
			String shortText = text;
			if (goal.hasValue() && !plan.isDoneToday() && GameDaily.KINGDOM_APPROVAL.name().equals(goal.sourceKey))
			{
				// The game only sends approval inside the kingdom, so show an estimate like RuneLite's Miscellania plugin.
				shortText = goal.seenEpochDay <= 0 ? "Visit Miscellania to check" : text;
				text = goal.seenEpochDay <= 0 ? "Not done (visit Miscellania to check)"
					: "Not done (approx. " + GameDaily.approvalPercent(goal.seenValue, goal.dayEpochDay - goal.seenEpochDay,
					goal.royalTrouble) + "%)";
			}
			return withMenu(new TodayBar(goal.hasValue() && plan.isDoneToday() ? 1 : 0, 1, -1, fill, text, null, null, false)
				.withShortText(shortText));
		}
		if (goal.source.isQuestLike())
		{
			String text = plan.isComplete() ? GoalText.questState(goal) + "!" : GoalText.questState(goal);
			if (!plan.isComplete() && goal.requiresCount > 0)
			{
				text += ", " + goal.requiresDoneCount + " / " + goal.requiresCount + " requirements done";
			}
			return plainBar(goal.hasValue() ? goal.currentValue : 0, Math.max(1, goal.target), fill, text);
		}
		if (goal.source == SourceType.COMPLETION)
		{
			int total = Math.max(goal.requiresCount, 1);
			String text = plan.isComplete() ? "Complete!" : goal.requiresDoneCount + " / " + goal.requiresCount + " requirements done";
			return plainBar(plan.isComplete() ? total : goal.requiresDoneCount, total, fill, text);
		}
		if (plan.isComplete())
		{
			return plainBar(1, 1, fill, "Complete!");
		}
		if (plan.isWaiting())
		{
			// Farming contract plant not ready again before the reset: not missed (1.5.1).
			return plainBar(0, 1, fill, "Waiting for the contract plant");
		}
		if (!plan.hasData())
		{
			String text = goal.source == SourceType.BOSS_KC ? "Waiting for a kill (right-click to set KC)" : "Log in to load progress";
			return plainBar(0, 1, fill, text);
		}
		if (plan.isFuture())
		{
			// No due date: overall progress instead of a daily amount.
			long span = goal.overallSpan();
			long gained = goal.overallGained();
			return plainBar(gained, span, fill, amount(gained) + " / " + amount(span) + unit() + " overall");
		}
		if (plan.isOverdue())
		{
			return plainBar(0, 1, config.behindColour(), "Overdue: " + amount(plan.getRemaining()) + unit() + " left");
		}
		if (plan.isNotStarted())
		{
			return plainBar(0, 1, fill, "Starts tomorrow: " + amount(plan.getBaseDaily()) + unit() + " a day");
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

	/**
	 * A bar with just a text, no daily marker or catch-up amount.
	 */
	private JComponent plainBar(long value, long full, Color fill, String text)
	{
		return withMenu(new TodayBar(value, full, -1, fill, text, null, null, false));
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
			boolean simple = goal.source == SourceType.COMPLETION || goal.source.isQuestLike();
			if (goal.hasValue() && !simple && !plan.isFuture())
			{
				addRow(body, overallBar());
			}
			addRow(body, smallLabel(daysLeftText()));
			if (!goal.requiredIds().isEmpty())
			{
				addRow(body, description(requiresText()));
			}
			if (goal.hasValue() && !simple && !plan.isComplete() && !plan.isFuture() && !plan.isLocked())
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

	/**
	 * Multi-day goals with a due date and a value, not finished yet (S21).
	 */
	private boolean showsDayMarks()
	{
		return goal.kind == GoalKind.DEADLINE && goal.hasValue() && !goal.archived && !plan.isComplete()
			&& !plan.isFuture() && goal.source != SourceType.COMPLETION && !goal.source.isQuestLike()
			&& goal.overallSpan() > 0;
	}

	/**
	 * The overall bar split into the goal's planned days, with a white mark where today's part of the plan ends (S34).
	 */
	private JComponent dayMarksBar()
	{
		long span = goal.overallSpan();
		long gained = goal.overallGained();
		int days = (int) Math.max(1, goal.endEpochDay - goal.startEpochDay + 1);
		int todayIndex = (int) Math.max(1, Math.min(days, goal.dayEpochDay - goal.startEpochDay + 1));
		int percent = (int) (gained * 100 / span);
		String text = amount(gained) + " / " + amount(span) + unit() + " (" + percent + "%)";
		return withMenu(new TodayBar(gained, span, -1, category, text, null, null, false)
			.withShortText(percent + "% overall")
			.withSections(days, todayIndex));
	}

	/**
	 * The expanded card's overall bar (1.4.4: the same rounded style as the other bars, with the planned days marked).
	 */
	private JComponent overallBar()
	{
		// Progress toward this goal only (e.g. 125k / 250k gained), not the skill's total XP or the boss's total KC.
		long span = goal.overallSpan();
		long gained = goal.overallGained();
		int percent = (int) (gained * 100 / span);
		String label = amount(gained) + " / " + amount(span) + unit() + " (" + percent + "%)";
		if (goal.source == SourceType.SKILL_LEVEL)
		{
			label = amount(gained) + " / " + amount(span) + " XP to lvl " + goal.targetLevel;
		}
		TodayBar bar = new TodayBar(gained, span, -1, plan.isComplete() ? ColorScheme.PROGRESS_COMPLETE_COLOR : category,
			label, null, null, false).withShortText(percent + "% overall");
		int days = (int) (goal.endEpochDay - goal.startEpochDay + 1);
		if (goal.endEpochDay > 0 && days > 1 && !plan.isComplete())
		{
			int todayIndex = (int) Math.max(1, Math.min(days, goal.dayEpochDay - goal.startEpochDay + 1));
			bar.withSections(days, todayIndex);
		}
		bar.setToolTipText("Progress toward this goal: " + percent + "%");
		return withMenu(bar);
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
}
