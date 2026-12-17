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
import com.steadygoals.model.TodayStatus;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * Drawing shared by the overlay, the pop-up ring and the bar under the XP drops.
 */
final class Draw
{
	/**
	 * RuneLite's standard overlay background.
	 */
	static final Color BACKGROUND = new Color(70, 61, 50, 156);
	static final Color BORDER = new Color(56, 48, 35, 255);
	static final Color SLOT = new Color(40, 35, 28, 200);
	static final Color TRACK = new Color(25, 25, 25, 220);

	private Draw()
	{
	}

	static Color toneColour(TodayStatus status, Color type, SteadyGoalsConfig config)
	{
		switch (status.tone)
		{
			case BEHIND:
			case OVERDUE:
				return config.behindColour();
			case AHEAD:
			case DONE:
				return config.aheadColour();
			default:
				return type;
		}
	}

	/**
	 * The card's schedule shade on a dark box: slight green ahead or done, slight red behind, stronger red overdue.
	 */
	static Color shade(Color base, TodayStatus.Tone tone, SteadyGoalsConfig config)
	{
		switch (tone)
		{
			case AHEAD:
			case DONE:
				return mix(base, config.aheadColour(), 0.22f);
			case BEHIND:
				return mix(base, config.behindColour(), 0.24f);
			case OVERDUE:
				return mix(base, config.behindColour(), 0.45f);
			default:
				return base;
		}
	}

	static Color mix(Color a, Color b, float t)
	{
		return new Color(
			Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
			Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
			Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t),
			a.getAlpha());
	}

	/**
	 * Draw an icon scaled smoothly into a size x size square.
	 */
	static void icon(Graphics2D g, BufferedImage img, int x, int y, int size)
	{
		Object before = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g.drawImage(img, x, y, size, size, null);
		if (before != null)
		{
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, before);
		}
	}

	static void panel(Graphics2D g, int x, int y, int w, int h)
	{
		g.setColor(BACKGROUND);
		g.fillRect(x, y, w, h);
		g.setColor(BORDER);
		g.drawRect(x, y, w - 1, h - 1);
	}

	static void bar(Graphics2D g, int x, int y, int w, int h, double fraction, Color fill)
	{
		g.setColor(TRACK);
		g.fillRect(x, y, w, h);
		int filled = (int) Math.round((w - 2) * Math.max(0, Math.min(1, fraction)));
		if (filled > 0)
		{
			g.setColor(fill);
			g.fillRect(x + 1, y + 1, filled, h - 2);
		}
	}

	/**
	 * A small check mark in the top-right corner of a box.
	 */
	static void check(Graphics2D g, int right, int top, Color colour)
	{
		g.setColor(colour);
		g.setStroke(new BasicStroke(2f));
		g.drawLine(right - 8, top + 5, right - 6, top + 7);
		g.drawLine(right - 6, top + 7, right - 2, top + 2);
		g.setStroke(new BasicStroke(1f));
	}

	static String hex(Color c)
	{
		return String.format("%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
	}
}
