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

import com.steadygoals.model.DayRecord;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JComponent;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

/**
 * Small bar chart of daily gains for a goal with a due date, with a steady dashed line at the
 * original daily amount. Days with no record (not played) show as empty.
 */
class HistoryChart extends JComponent
{
	private static final int MAX_DAYS = 14;
	private static final int HEIGHT = 40;

	private final Map<Long, Long> gains = new HashMap<>();
	private final long firstDay;
	private final long today;
	private final long baseLine;
	private final Color barColour;
	private final String lineLabel;

	/**
	 * @param lineLabel the original daily amount as text (e.g. "23.4k XP"), shown at the left end of the dashed line
	 */
	HistoryChart(List<DayRecord> history, long startDay, long today, long todayGain, long baseLine, Color barColour,
		String lineLabel)
	{
		this.lineLabel = lineLabel;
		if (history != null)
		{
			for (DayRecord r : history)
			{
				gains.put(r.day, r.gained);
			}
		}
		gains.put(today, todayGain);
		this.today = today;
		this.firstDay = Math.max(startDay, today - MAX_DAYS + 1);
		this.baseLine = baseLine;
		this.barColour = barColour;
		setPreferredSize(new Dimension(100, HEIGHT));
		setFont(FontManager.getRunescapeSmallFont());
		setToolTipText("Daily progress (last " + MAX_DAYS + " days). Dashed line: original daily amount"
			+ (lineLabel == null ? "" : " (" + lineLabel + ")") + ".");
	}

	@Override
	protected void paintComponent(Graphics graphics)
	{
		Graphics2D g = (Graphics2D) graphics.create();
		int fullWidth = getWidth();
		int h = getHeight();
		g.setColor(ColorScheme.DARK_GRAY_COLOR);
		g.fillRect(0, 0, fullWidth, h);
		// The line's amount sits in a column on the left; the bars use the rest.
		g.setFont(getFont());
		boolean showLabel = lineLabel != null && baseLine > 0;
		int labelWidth = showLabel ? g.getFontMetrics().stringWidth(lineLabel) + 6 : 0;
		int w = Math.max(MAX_DAYS, fullWidth - labelWidth);
		g.translate(labelWidth, 0);

		int days = (int) (today - firstDay + 1);
		if (days <= 0)
		{
			g.dispose();
			return;
		}

		long max = baseLine;
		for (long d = firstDay; d <= today; d++)
		{
			max = Math.max(max, gains.getOrDefault(d, 0L));
		}
		double scale = max <= 0 ? 0 : (h - 4) / (max * 1.1);

		int slot = Math.max(1, w / MAX_DAYS);
		int barWidth = Math.max(1, slot - 2);
		for (int i = 0; i < days; i++)
		{
			long gain = gains.getOrDefault(firstDay + i, 0L);
			int barHeight = (int) Math.round(gain * scale);
			g.setColor(firstDay + i == today ? barColour.brighter() : barColour);
			g.fillRect(i * slot + 1, h - barHeight, barWidth, barHeight);
		}

		if (baseLine > 0)
		{
			int y = h - (int) Math.round(baseLine * scale);
			g.setColor(Color.WHITE);
			g.setStroke(new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float[]{3, 3}, 0));
			g.drawLine(0, y, w, y);
			if (showLabel)
			{
				int ascent = g.getFontMetrics().getAscent();
				int textY = Math.max(ascent, Math.min(h - 1, y + ascent / 2 - 1));
				g.setColor(ColorScheme.LIGHT_GRAY_COLOR);
				g.drawString(lineLabel, -labelWidth + 2, textY);
			}
		}
		g.dispose();
	}
}
