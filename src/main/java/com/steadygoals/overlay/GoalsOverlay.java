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
package com.steadygoals.overlay;

import com.steadygoals.GoalTracker;
import com.steadygoals.SteadyGoalsConfig;
import com.steadygoals.model.DailyPlan;
import com.steadygoals.model.Goal;
import com.steadygoals.model.GoalKind;
import com.steadygoals.model.OverlayContent;
import com.steadygoals.model.OverlaySize;
import com.steadygoals.model.TaskOrder;
import com.steadygoals.model.TodayStatus;
import com.steadygoals.ui.CardColours;
import com.steadygoals.ui.GoalIcons;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.Point;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.tooltip.Tooltip;
import net.runelite.client.ui.overlay.tooltip.TooltipManager;

/**
 * The in-game overlay (v1.4, style A): one small box per goal with its icon and today's bar.
 * Which goals show follows the "Overlay shows" setting and each card's own choice. Hover a box for details.
 */
@Singleton
public class GoalsOverlay extends Overlay
{
	static final DateTimeFormatter DUE_FORMAT = DateTimeFormatter.ofPattern("EEE MMM d", Locale.US);
	static final int GAP = 3;
	static final int PAD = 3;

	private final Client client;
	private final SteadyGoalsConfig config;
	private final GoalIcons icons;
	private final TooltipManager tooltips;

	private volatile List<Item> items = Collections.emptyList();

	static final class Item
	{
		final String ref;
		final String name;
		final TodayStatus status;
		final Color type;
		/**
		 * "Due Sat Dec 19" or "Overdue since Fri Dec 18" for goals with a due date, else null (1.4.2).
		 */
		final String due;
		/**
		 * A farming run that's ready to do (1.5.1): blue outline, "Run ready" in the hover.
		 */
		boolean ready;

		Item(String ref, String name, TodayStatus status, Color type, String due)
		{
			this.due = due;
			this.ref = ref;
			this.name = name;
			this.status = status;
			this.type = type;
		}
	}

	@Inject
	GoalsOverlay(Client client, SteadyGoalsConfig config, GoalIcons icons, TooltipManager tooltips)
	{
		this.client = client;
		this.config = config;
		this.icons = icons;
		this.tooltips = tooltips;
		setPosition(OverlayPosition.TOP_LEFT);
		setLayer(OverlayLayer.ABOVE_SCENE);
		setPriority(PRIORITY_LOW);
	}

	/**
	 * Rebuild the list of boxes from the goals, in the side panel's Home order.
	 */
	public void update(List<Goal> goals, List<String> savedOrder)
	{
		OverlayContent content = config.overlayContent();
		if (content == OverlayContent.OFF)
		{
			items = Collections.emptyList();
			return;
		}
		List<DailyPlan> plans = new ArrayList<>();
		for (Goal g : goals)
		{
			plans.add(DailyPlan.of(g, GoalTracker.todayFor(g)));
		}
		List<Item> shown = new ArrayList<>();
		long now = System.currentTimeMillis();
		for (TaskOrder.Entry e : TaskOrder.order(goals, plans, savedOrder, null))
		{
			// A run that's ready shows even if the setting would hide it, unless the card says not to (1.5.1).
			boolean ready = config.runReadyPopup() && e.goal.runReady(now) && !e.plan.isDoneToday()
				&& !e.goal.archived && !Boolean.FALSE.equals(e.goal.overlayShow);
			if (ready || content.shows(e.goal, e.plan))
			{
				Item item = new Item(GoalIcons.iconFor(e.goal), e.goal.name,
					TodayStatus.of(e.goal, e.plan, config.compactNumbers()), CardColours.typeColour(e.goal, config),
					dueText(e.goal, e.plan));
				item.ready = ready;
				shown.add(item);
			}
		}
		items = shown;
	}

	static String dueText(Goal g, DailyPlan plan)
	{
		if (g.kind != GoalKind.DEADLINE || g.endEpochDay <= 0 || plan.isComplete())
		{
			return null;
		}
		String date = DUE_FORMAT.format(LocalDate.ofEpochDay(g.endEpochDay));
		return plan.isOverdue() ? "Overdue since " + date : "Due " + date;
	}

	public void clear()
	{
		items = Collections.emptyList();
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		List<Item> list = items;
		if (list.isEmpty())
		{
			return null;
		}
		// Box, icon and bar sizes follow the "Overlay size" setting (1.4.2).
		OverlaySize size = config.overlaySize();
		int box = size.box;
		int icon = size.icon;
		int bar = size.bar;
		int w = PAD * 2 + list.size() * box + (list.size() - 1) * GAP;
		int h = PAD * 2 + box + 2 + bar;
		Draw.panel(g, 0, 0, w, h);

		Point mouse = client.getMouseCanvasPosition();
		Rectangle bounds = getBounds();
		int mx = mouse == null ? -1 : mouse.getX() - bounds.x;
		int my = mouse == null ? -1 : mouse.getY() - bounds.y;

		for (int i = 0; i < list.size(); i++)
		{
			Item item = list.get(i);
			int x = PAD + i * (box + GAP);
			// The box takes the card's shade (1.4.2): slight green when ahead or done, slight red when behind,
			// a stronger red when overdue.
			g.setColor(Draw.shade(Draw.SLOT, item.status.tone, config));
			g.fillRect(x, PAD, box, box);
			BufferedImage img = icons.image(item.ref);
			if (img != null)
			{
				Draw.icon(g, img, x + (box - icon) / 2, PAD + (box - icon) / 2, icon);
			}
			Color fill = Draw.toneColour(item.status, item.type, config);
			if (item.status.tone == TodayStatus.Tone.DONE)
			{
				Draw.check(g, x + box, PAD, config.aheadColour());
			}
			Draw.bar(g, x, PAD + box + 2, box, bar, item.status.fraction, fill);
			if (item.ready)
			{
				g.setColor(PopupOverlay.READY);
				g.drawRect(x, PAD, box - 1, box - 1);
			}

			if (mx >= x && mx < x + box && my >= PAD && my < PAD + box + 2 + bar)
			{
				String due = item.due == null ? "" : "</br>" + item.due;
				if (item.ready)
				{
					due += "</br><col=" + Draw.hex(PopupOverlay.READY) + ">Run ready</col>";
				}
				tooltips.add(new Tooltip(item.name + "</br><col=" + Draw.hex(fill) + ">" + item.status.text + "</col>" + due));
			}
		}
		return new Dimension(w, h);
	}
}
