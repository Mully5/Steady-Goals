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
import com.steadygoals.model.SourceType;
import com.steadygoals.model.TodayStatus;
import com.steadygoals.ui.CardColours;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Skill;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * S28: when you gain XP in a skill that has a goal, show that goal's bar for today for a few seconds.
 * The game's own XP drops goal can't be set by a plugin, so this is a small bar of our own (top right,
 * under the XP drops by default; Alt+drag to move it).
 */
@Singleton
public class XpGoalOverlay extends Overlay
{
	static final int WIDTH = 150;
	static final int HEIGHT = 42;
	static final long SHOW_MS = 8000;
	static final long FADE_MS = 1000;

	private final SteadyGoalsConfig config;

	private volatile String name;
	private volatile TodayStatus status;
	private volatile Color type;
	private volatile long until;

	@Inject
	XpGoalOverlay(SteadyGoalsConfig config)
	{
		this.config = config;
		setPosition(OverlayPosition.TOP_RIGHT);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
		setPriority(PRIORITY_LOW);
	}

	/**
	 * XP was gained in a skill: show the first matching goal (favorites first) that isn't finished.
	 */
	public void onXpGained(Skill skill, List<Goal> goals)
	{
		Goal best = null;
		DailyPlan bestPlan = null;
		for (Goal g : goals)
		{
			if (g.archived || g.locked || (g.source != SourceType.SKILL_XP && g.source != SourceType.SKILL_LEVEL)
				|| !skill.name().equalsIgnoreCase(g.sourceKey))
			{
				continue;
			}
			DailyPlan plan = DailyPlan.of(g, GoalTracker.todayFor(g));
			if (plan.isComplete() || plan.isNotStarted())
			{
				continue;
			}
			if (best == null || (g.favorite && !best.favorite))
			{
				best = g;
				bestPlan = plan;
			}
		}
		if (best == null)
		{
			return;
		}
		name = best.name;
		status = TodayStatus.of(best, bestPlan, config.compactNumbers());
		type = CardColours.typeColour(best, config);
		until = System.currentTimeMillis() + SHOW_MS;
	}

	public void clear()
	{
		until = 0;
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		long left = until - System.currentTimeMillis();
		TodayStatus s = status;
		if (!config.xpDropBar() || left <= 0 || s == null)
		{
			return null;
		}
		Composite before = g.getComposite();
		if (left < FADE_MS)
		{
			g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, left / (float) FADE_MS));
		}
		Draw.panel(g, 0, 0, WIDTH, HEIGHT);
		g.setFont(FontManager.getRunescapeSmallFont());
		FontMetrics fm = g.getFontMetrics();
		String title = PopupOverlay.fit(fm, name, WIDTH - 8);
		g.setColor(Color.BLACK);
		g.drawString(title, (WIDTH - fm.stringWidth(title)) / 2 + 1, 15);
		g.setColor(Color.WHITE);
		g.drawString(title, (WIDTH - fm.stringWidth(title)) / 2, 14);
		Color fill = Draw.toneColour(s, type, config);
		Draw.bar(g, 5, 20, WIDTH - 10, 16, s.fraction, fill);
		String text = PopupOverlay.fit(fm, s.text, WIDTH - 14);
		g.setColor(Color.BLACK);
		g.drawString(text, (WIDTH - fm.stringWidth(text)) / 2 + 1, 33);
		g.setColor(Color.WHITE);
		g.drawString(text, (WIDTH - fm.stringWidth(text)) / 2, 32);
		g.setComposite(before);
		return new Dimension(WIDTH, HEIGHT);
	}
}
