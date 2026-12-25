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

import com.steadygoals.SteadyGoalsConfig;
import com.steadygoals.model.OverlaySize;
import com.steadygoals.ui.GoalIcons;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.Deque;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * The pop-up (v1.4): a small card with a ring around the goal's icon that slides out from the left edge of
 * the game, fills its ring, then slides back. Green for done for today, gold for a finished goal.
 * It sits at the middle of the left edge, away from the chat box and split private chat.
 */
@Singleton
public class PopupOverlay extends Overlay
{
	static final int WIDTH = 200;
	static final int HEIGHT = 52;
	static final long SLIDE_MS = 300;
	static final long FILL_MS = 1000;
	/**
	 * At most this many pop-ups wait their turn; older ones are dropped (e.g. many dailies done at once at login).
	 */
	static final int MAX_QUEUED = 5;

	private final Client client;
	private final SteadyGoalsConfig config;
	private final GoalIcons icons;

	private final Deque<Popup> queue = new ArrayDeque<>();
	private Popup current;
	private long started;

	public static final class Popup
	{
		final String ref;
		final String name;
		final boolean complete;
		/**
		 * A farming or bird house run whose crops are grown (1.5.1): blue, "Run ready".
		 */
		final boolean ready;

		public Popup(String ref, String name, boolean complete)
		{
			this(ref, name, complete, false);
		}

		private Popup(String ref, String name, boolean complete, boolean ready)
		{
			this.ref = ref;
			this.name = name;
			this.complete = complete;
			this.ready = ready;
		}

		public static Popup runReady(String ref, String name)
		{
			return new Popup(ref, name, false, true);
		}

		String title()
		{
			return ready ? "Run ready" : complete ? "Goal complete!" : "Done for today";
		}
	}

	/**
	 * Ring and accent color of a "Run ready" pop-up.
	 */
	public static final Color READY = new Color(90, 170, 255);

	@Inject
	PopupOverlay(Client client, SteadyGoalsConfig config, GoalIcons icons)
	{
		this.client = client;
		this.config = config;
		this.icons = icons;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
		setPriority(PRIORITY_HIGH);
	}

	public synchronized void show(Popup popup)
	{
		if (queue.size() >= MAX_QUEUED)
		{
			queue.pollFirst();
		}
		queue.addLast(popup);
	}

	public synchronized void clear()
	{
		queue.clear();
		current = null;
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		Popup popup;
		long t;
		// How long each pop-up stays, from the "Pop-up time" setting (1.4.2).
		long showMs = Math.max(2, Math.min(10, config.popupSeconds())) * 1000L;
		synchronized (this)
		{
			long now = System.currentTimeMillis();
			if (current != null && now - started >= showMs)
			{
				current = null;
			}
			if (current == null)
			{
				current = queue.pollFirst();
				started = now;
			}
			popup = current;
			t = now - started;
		}
		if (popup == null)
		{
			return null;
		}

		// Slide in, hold, slide out.
		double out;
		if (t < SLIDE_MS)
		{
			out = 1 - ease(t / (double) SLIDE_MS);
		}
		else if (t > showMs - SLIDE_MS)
		{
			out = ease((t - (showMs - SLIDE_MS)) / (double) SLIDE_MS);
		}
		else
		{
			out = 0;
		}
		// The "Pop-up size" setting: each size is laid out at its real size with the game's own fonts (1.4.4;
		// scaling the drawing made the text grainy).
		OverlaySize size = config.popupSize();
		boolean large = size == OverlaySize.LARGE;
		int width = large ? WIDTH : size == OverlaySize.MEDIUM ? 170 : 140;
		int height = large ? HEIGHT : size == OverlaySize.MEDIUM ? 42 : 34;
		int r = large ? 19 : size == OverlaySize.MEDIUM ? 15 : 12;
		int iconSize = large ? 0 : size == OverlaySize.MEDIUM ? 22 : 18;
		int ringLeft = large ? 28 : r + 7;
		int x = (int) Math.round(-width * out);
		int y = (int) (client.getCanvasHeight() * 0.35);
		double fill = Math.max(0, Math.min(1, (t - SLIDE_MS) / (double) FILL_MS));
		Color colour = popup.ready ? READY : popup.complete ? config.favoriteColour() : config.aheadColour();

		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		Draw.panel(g, x, y, width, height);
		g.setColor(colour);
		g.fillRect(x + width - 3, y, 3, height);

		// The ring around the icon.
		int cx = x + ringLeft;
		int cy = y + height / 2;
		g.setStroke(new BasicStroke(large ? 4f : 3f));
		g.setColor(Draw.TRACK);
		g.drawOval(cx - r, cy - r, r * 2, r * 2);
		g.setColor(colour);
		g.drawArc(cx - r, cy - r, r * 2, r * 2, 90, -(int) Math.round(360 * fill));
		g.setStroke(new BasicStroke(1f));
		BufferedImage img = icons.image(popup.ref);
		if (img != null)
		{
			if (large)
			{
				g.drawImage(img, cx - img.getWidth() / 2, cy - img.getHeight() / 2, null);
			}
			else
			{
				Draw.icon(g, img, cx - iconSize / 2, cy - iconSize / 2, iconSize);
			}
		}

		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
		Font title = size == OverlaySize.SMALL ? FontManager.getRunescapeSmallFont() : FontManager.getRunescapeBoldFont();
		Font small = FontManager.getRunescapeSmallFont();
		int tx = cx + r + 9;
		int room = x + width - 8 - tx;
		g.setFont(title);
		int titleY = large ? y + 20 : y + height / 2 - 3;
		shadowed(g, popup.title(), tx, titleY, colour);
		g.setFont(small);
		shadowed(g, fit(g.getFontMetrics(), popup.name, room), tx, large ? y + 38 : titleY + (size == OverlaySize.SMALL ? 12 : 15),
			Color.WHITE);
		return new Dimension(width, height);
	}

	private static double ease(double v)
	{
		double c = Math.max(0, Math.min(1, v));
		return c * c * (3 - 2 * c);
	}

	private static void shadowed(Graphics2D g, String text, int x, int y, Color colour)
	{
		g.setColor(Color.BLACK);
		g.drawString(text, x + 1, y + 1);
		g.setColor(colour);
		g.drawString(text, x, y);
	}

	static String fit(FontMetrics fm, String text, int room)
	{
		if (fm.stringWidth(text) <= room)
		{
			return text;
		}
		String cut = text;
		while (cut.length() > 1 && fm.stringWidth(cut + "...") > room)
		{
			cut = cut.substring(0, cut.length() - 1);
		}
		return cut + "...";
	}
}
