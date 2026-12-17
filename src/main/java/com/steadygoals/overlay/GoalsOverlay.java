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
import com.steadygoals.model.OverlayContent;
import com.steadygoals.model.TaskOrder;
import com.steadygoals.model.TodayStatus;
import com.steadygoals.ui.CardColours;
import com.steadygoals.ui.GoalIcons;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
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
	static final int BOX = 34;
	static final int GAP = 4;
	static final int BAR = 6;
	static final int PAD = 4;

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

		Item(String ref, String name, TodayStatus status, Color type)
		{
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
		for (TaskOrder.Entry e : TaskOrder.order(goals, plans, savedOrder, null))
		{
			if (content.shows(e.goal, e.plan))
			{
				shown.add(new Item(GoalIcons.iconFor(e.goal), e.goal.name,
					TodayStatus.of(e.goal, e.plan, config.compactNumbers()), CardColours.typeColour(e.goal, config)));
			}
		}
		items = shown;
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
		int w = PAD * 2 + list.size() * BOX + (list.size() - 1) * GAP;
		int h = PAD * 2 + BOX + 3 + BAR;
		Draw.panel(g, 0, 0, w, h);

		Point mouse = client.getMouseCanvasPosition();
		Rectangle bounds = getBounds();
		int mx = mouse == null ? -1 : mouse.getX() - bounds.x;
		int my = mouse == null ? -1 : mouse.getY() - bounds.y;

		for (int i = 0; i < list.size(); i++)
		{
			Item item = list.get(i);
			int x = PAD + i * (BOX + GAP);
			g.setColor(Draw.SLOT);
			g.fillRect(x, PAD, BOX, BOX);
			BufferedImage img = icons.image(item.ref);
			if (img != null)
			{
				g.drawImage(img, x + (BOX - img.getWidth()) / 2, PAD + (BOX - img.getHeight()) / 2, null);
			}
			Color fill = Draw.toneColour(item.status, item.type, config);
			if (item.status.tone == TodayStatus.Tone.DONE)
			{
				Draw.check(g, x + BOX - 1, PAD + 1, config.aheadColour());
			}
			Draw.bar(g, x, PAD + BOX + 3, BOX, BAR, item.status.fraction, fill);

			if (mx >= x && mx < x + BOX && my >= PAD && my < PAD + BOX + 3 + BAR)
			{
				tooltips.add(new Tooltip(item.name + "</br><col=" + Draw.hex(fill) + ">" + item.status.text + "</col>"));
			}
		}
		return new Dimension(w, h);
	}
}
