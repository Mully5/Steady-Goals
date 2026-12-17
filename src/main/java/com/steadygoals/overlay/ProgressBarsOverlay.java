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
import com.steadygoals.model.TodayStatus;
import com.steadygoals.ui.CardColours;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * Progress bars (S28, 1.4.3): when a goal's amount goes up (XP, KC, points...), show that goal's bar for today
 * for a few seconds, top right under the XP drops by default (Alt+drag to move it). One bar per skill, boss or
 * point system; several at once stack below each other. When several goals track the same thing, the one
 * closest to being done for today shows, then the one due soonest.
 */
@Singleton
public class ProgressBarsOverlay extends Overlay
{
	static final int WIDTH = 200;
	static final int ROW = 16;
	static final int GAP = 2;
	static final int MAX_ROWS = 3;
	static final long SHOW_MS = 8000;
	static final long FADE_MS = 1000;

	private final SteadyGoalsConfig config;

	private final List<Row> rows = new ArrayList<>();

	private static final class Row
	{
		final String key;
		String name;
		TodayStatus status;
		Color type;
		long until;

		Row(String key)
		{
			this.key = key;
		}
	}

	@Inject
	ProgressBarsOverlay(SteadyGoalsConfig config)
	{
		this.config = config;
		setPosition(OverlayPosition.TOP_RIGHT);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
		setPriority(PRIORITY_LOW);
	}

	/**
	 * These goals just went up: show (or refresh) a bar for each skill, boss or point system they track.
	 */
	public void onProgress(List<String> ids, List<Goal> goals)
	{
		long now = System.currentTimeMillis();
		for (String id : ids)
		{
			Goal moved = null;
			for (Goal g : goals)
			{
				if (g.id.equals(id))
				{
					moved = g;
					break;
				}
			}
			if (moved == null)
			{
				continue;
			}
			Goal best = pick(moved, goals);
			if (best == null || isDoneToday(best))
			{
				// 1.4.4: no bar once every goal for this skill (or boss...) is done for today.
				continue;
			}
			show(key(moved), best, now);
		}
	}

	private synchronized void show(String key, Goal g, long now)
	{
		Row row = null;
		for (Row r : rows)
		{
			if (r.key.equals(key))
			{
				row = r;
				break;
			}
		}
		if (row == null)
		{
			row = new Row(key);
			rows.add(row);
			if (rows.size() > MAX_ROWS)
			{
				rows.remove(0);
			}
		}
		row.name = g.name;
		row.status = TodayStatus.of(g, DailyPlan.of(g, GoalTracker.todayFor(g)), config.compactNumbers());
		row.type = CardColours.typeColour(g, config);
		row.until = now + SHOW_MS;
	}

	/**
	 * Skill XP and skill level goals for one skill share a bar; otherwise one bar per tracked thing.
	 */
	static String key(Goal g)
	{
		switch (g.source)
		{
			case SKILL_XP:
			case SKILL_LEVEL:
				return "SKILL:" + g.sourceKey;
			default:
				return g.source + ":" + g.sourceKey;
		}
	}

	/**
	 * Of the goals tracking the same thing as {@code moved}, the one to show: not done for today first, then
	 * closest to done for today, then the earliest due date (no due date last), then favorites.
	 */
	static Goal pick(Goal moved, List<Goal> goals)
	{
		String key = key(moved);
		Goal best = null;
		double bestFraction = 0;
		boolean bestDone = false;
		for (Goal g : goals)
		{
			if (g.archived || g.locked || !Objects.equals(key(g), key))
			{
				continue;
			}
			DailyPlan plan = DailyPlan.of(g, GoalTracker.todayFor(g));
			if (plan.isComplete() || plan.isNotStarted() || plan.isLocked())
			{
				continue;
			}
			TodayStatus s = TodayStatus.of(g, plan, true);
			boolean done = s.tone == TodayStatus.Tone.DONE;
			if (best == null || better(g, done, s.fraction, best, bestDone, bestFraction))
			{
				best = g;
				bestDone = done;
				bestFraction = s.fraction;
			}
		}
		return best;
	}

	private static boolean better(Goal g, boolean done, double fraction, Goal best, boolean bestDone, double bestFraction)
	{
		if (done != bestDone)
		{
			return !done;
		}
		if (Math.abs(fraction - bestFraction) > 1e-9)
		{
			return fraction > bestFraction;
		}
		long due = dueOf(g);
		long bestDue = dueOf(best);
		if (due != bestDue)
		{
			return due < bestDue;
		}
		return g.favorite && !best.favorite;
	}

	static boolean isDoneToday(Goal g)
	{
		return TodayStatus.of(g, DailyPlan.of(g, GoalTracker.todayFor(g)), true).tone == TodayStatus.Tone.DONE;
	}

	private static long dueOf(Goal g)
	{
		return g.kind == GoalKind.DEADLINE && g.endEpochDay > 0 ? g.endEpochDay : Long.MAX_VALUE;
	}

	public synchronized void clear()
	{
		rows.clear();
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		if (!config.xpDropBar())
		{
			return null;
		}
		long now = System.currentTimeMillis();
		List<Row> shown;
		synchronized (this)
		{
			rows.removeIf(r -> r.until <= now);
			shown = rows.isEmpty() ? Collections.emptyList() : new ArrayList<>(rows);
		}
		if (shown.isEmpty())
		{
			return null;
		}
		Composite before = g.getComposite();
		g.setFont(FontManager.getRunescapeSmallFont());
		FontMetrics fm = g.getFontMetrics();
		int y = 0;
		for (Row r : shown)
		{
			long left = r.until - now;
			g.setComposite(left < FADE_MS
				? AlphaComposite.getInstance(AlphaComposite.SRC_OVER, left / (float) FADE_MS)
				: before);
			// One thin row: the bar with the goal's name and today's amount written on it.
			Draw.panel(g, 0, y, WIDTH, ROW);
			Color fill = Draw.toneColour(r.status, r.type, config);
			Draw.bar(g, 2, y + 2, WIDTH - 4, ROW - 4, r.status.fraction, fill);
			String text = PopupOverlay.fit(fm, r.name + ": " + r.status.text, WIDTH - 10);
			int tx = (WIDTH - fm.stringWidth(text)) / 2;
			int ty = y + (ROW + fm.getAscent() - fm.getDescent()) / 2;
			g.setColor(Color.BLACK);
			g.drawString(text, tx + 1, ty + 1);
			g.setColor(Color.WHITE);
			g.drawString(text, tx, ty);
			y += ROW + GAP;
		}
		g.setComposite(before);
		return new Dimension(WIDTH, y - GAP);
	}
}
