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

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import javax.swing.JComponent;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

/**
 * The "today" progress bar. The full bar is the larger of the original daily amount and the
 * adjusted amount; a white marker shows the other one:
 * <ul>
 *   <li>Behind: full bar = original + catch-up, marker at the original amount.</li>
 *   <li>Ahead: full bar = original amount, marker at the minimum needed to stay on schedule.</li>
 * </ul>
 * The label is drawn in two parts so the "(+10k)" / "(-30k)" part can have its own colour.
 */
class TodayBar extends JComponent
{
	private static final int HEIGHT = 16;

	private final long progress;
	private final long full;
	private final long marker;
	private final Color fill;
	private final String text;
	private String shortText;
	private final String adjustText;
	private final Color adjustColour;
	private final boolean adjustBold;
	/**
	 * S21: where each earlier day ended (in the same units as progress), and where today began; null / -1 for none.
	 */
	private long[] dayEnds;
	private long todayFrom = -1;

	TodayBar(long progress, long full, long marker, Color fill, String text,
		String adjustText, Color adjustColour, boolean adjustBold)
	{
		this.progress = progress;
		this.full = full;
		this.marker = marker;
		this.fill = fill;
		this.text = text;
		this.adjustText = adjustText;
		this.adjustColour = adjustColour;
		this.adjustBold = adjustBold;
		this.shortText = text;
		setPreferredSize(new Dimension(100, HEIGHT));
		setMinimumSize(new Dimension(10, HEIGHT));
		// Registers the bar for hover text; getToolTipText decides when there is any.
		setToolTipText("");
	}

	/**
	 * The whole text on hover, but only when it had to be shortened or cut off to fit (B7).
	 */
	@Override
	public String getToolTipText(MouseEvent e)
	{
		String main = text == null ? "" : text;
		String extra = adjustText == null || adjustText.isEmpty() ? "" : " " + adjustText;
		FontMetrics fm = getFontMetrics(FontManager.getRunescapeSmallFont());
		FontMetrics afm = getFontMetrics(adjustBold ? FontManager.getRunescapeBoldFont() : FontManager.getRunescapeSmallFont());
		boolean fits = fm.stringWidth(main) + afm.stringWidth(extra) <= getWidth() - 4;
		return fits || main.isEmpty() ? null : main + extra;
	}

	/**
	 * A shorter label to use when the normal one doesn't fit the bar.
	 */
	TodayBar withShortText(String shortText)
	{
		this.shortText = shortText;
		return this;
	}

	/**
	 * Show each day's progress as a tick, with today's part brighter and its tick larger (S21).
	 */
	TodayBar withDayMarks(long[] dayEnds, long todayFrom)
	{
		this.dayEnds = dayEnds;
		this.todayFrom = todayFrom;
		return this;
	}

	@Override
	protected void paintComponent(Graphics graphics)
	{
		Graphics2D g = (Graphics2D) graphics.create();
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
		int w = getWidth();
		int h = getHeight();

		g.setColor(ColorScheme.DARK_GRAY_COLOR);
		g.fillRect(0, 0, w, h);

		if (full > 0)
		{
			int filled = (int) Math.min(w, Math.round((double) Math.max(0, progress) / full * w));
			g.setColor(fill);
			g.fillRect(0, 0, filled, h);

			if (todayFrom >= 0)
			{
				int from = (int) Math.min(w, Math.round((double) Math.max(0, todayFrom) / full * w));
				g.setColor(fill.brighter());
				g.fillRect(from, 0, Math.max(0, filled - from), h);
				g.setColor(new Color(0, 0, 0, 200));
				for (long end : dayEnds)
				{
					int x = (int) Math.round((double) end / full * w);
					if (x > 0 && x < filled)
					{
						g.fillRect(x, 0, 1, h);
					}
				}
				if (filled > 0 && progress > todayFrom)
				{
					// Today's mark: wider and the full height of the bar.
					g.setColor(Color.WHITE);
					g.fillRect(Math.max(0, Math.min(w - 3, filled - 2)), 0, 3, h);
				}
			}

			if (marker > 0 && marker < full)
			{
				int x = (int) Math.round((double) marker / full * w);
				g.setColor(Color.WHITE);
				g.fillRect(Math.max(0, x - 1), 0, 2, h);
			}
		}

		Font normal = FontManager.getRunescapeSmallFont();
		Font adjustFont = adjustBold ? FontManager.getRunescapeBoldFont() : normal;
		FontMetrics fm = g.getFontMetrics(normal);
		FontMetrics afm = g.getFontMetrics(adjustFont);
		String main = text == null ? "" : text;
		String extra = adjustText == null || adjustText.isEmpty() ? "" : " " + adjustText;
		int total = fm.stringWidth(main) + afm.stringWidth(extra);
		if (total > w - 4 && shortText != null)
		{
			main = shortText;
			total = fm.stringWidth(main) + afm.stringWidth(extra);
		}
		if (total > w - 4)
		{
			// Still too long: cut it with "..." (hover shows the whole text).
			main = cut(main, fm, w - 4 - afm.stringWidth(extra));
			total = fm.stringWidth(main) + afm.stringWidth(extra);
		}
		int x = Math.max(2, (w - total) / 2);
		int y = (h - fm.getHeight()) / 2 + fm.getAscent();

		drawShadowed(g, main, x, y, normal, Color.WHITE);
		if (!extra.isEmpty())
		{
			drawShadowed(g, extra, x + fm.stringWidth(main), y, adjustFont, adjustColour);
		}
		g.dispose();
	}

	private static String cut(String s, FontMetrics fm, int width)
	{
		String dots = "...";
		if (fm.stringWidth(s) <= width)
		{
			return s;
		}
		int end = s.length();
		while (end > 0 && fm.stringWidth(s.substring(0, end).trim() + dots) > width)
		{
			end--;
		}
		return s.substring(0, end).trim() + dots;
	}

	private static void drawShadowed(Graphics2D g, String s, int x, int y, Font font, Color colour)
	{
		g.setFont(font);
		g.setColor(Color.BLACK);
		g.drawString(s, x + 1, y + 1);
		g.setColor(colour);
		g.drawString(s, x, y);
	}
}
