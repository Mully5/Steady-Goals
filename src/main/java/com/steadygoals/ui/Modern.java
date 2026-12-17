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

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JSeparator;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

/**
 * S10: the modern look for menus, pop-up windows and buttons: rounded corners, icons in menus, the
 * hovered row in blue, red only for Delete, and buttons that say what they do.
 */
final class Modern
{
	static final Color BACKGROUND = new Color(45, 45, 48);
	static final Color BORDER = new Color(70, 70, 75);
	static final Color SELECTED = new Color(60, 90, 150);
	static final Color DANGER = new Color(190, 55, 50);
	static final Color DANGER_TEXT = new Color(235, 110, 100);
	static final Color PRIMARY = new Color(60, 150, 80);
	static final Color SECONDARY = new Color(70, 70, 75);
	static final Color DIM_TEXT = new Color(170, 170, 170);
	static final int ROW = 24;

	/**
	 * Small painted icons for menu rows (no font glyphs, so they look the same on every computer).
	 */
	enum Glyph
	{
		NONE, EDIT, STAR, UP, DOWN, CHECK, UNDO, ARCHIVE, DELETE, CLOCK, NUMBER, EYE, RESTORE, ADD, FILE
	}

	private Modern()
	{
	}

	// ---------------------------------------------------------------- menus

	static JPopupMenu menu()
	{
		JPopupMenu m = new JPopupMenu();
		m.setBackground(BACKGROUND);
		m.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER),
			new EmptyBorder(4, 4, 4, 4)));
		return m;
	}

	static void separator(JPopupMenu m)
	{
		JSeparator s = new JSeparator()
		{
			@Override
			protected void paintComponent(Graphics g)
			{
				g.setColor(BORDER);
				g.fillRect(6, getHeight() / 2, getWidth() - 12, 1);
			}
		};
		s.setPreferredSize(new Dimension(10, 9));
		m.add(s);
	}

	/**
	 * A menu row with an icon; {@code checked} is null for a plain row, or a tick box state.
	 */
	static JMenuItem item(String text, Glyph glyph, boolean danger, Boolean checked)
	{
		JMenuItem item = new JMenuItem(text)
		{
			@Override
			protected void paintComponent(Graphics g)
			{
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g2.setColor(BACKGROUND);
				g2.fillRect(0, 0, getWidth(), getHeight());
				boolean on = isEnabled() && (getModel().isArmed() || getModel().isSelected() && checked == null);
				if (on)
				{
					g2.setColor(danger ? DANGER : SELECTED);
					g2.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 8, 8);
				}
				Color text = !isEnabled() ? new Color(110, 110, 110) : danger && !on ? DANGER_TEXT : Color.WHITE;
				Glyph shown = checked == null ? glyph : checked ? Glyph.CHECK : Glyph.NONE;
				if (checked != null)
				{
					g2.setColor(on ? Color.WHITE : BORDER.brighter());
					g2.drawRoundRect(6, getHeight() / 2 - 6, 12, 12, 4, 4);
				}
				paintGlyph(g2, shown, 12, getHeight() / 2, on || checked != null ? Color.WHITE : DIM_TEXT);
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
				g2.setFont(getFont());
				FontMetrics fm = g2.getFontMetrics();
				g2.setColor(text);
				g2.drawString(getText(), 28, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
				g2.dispose();
			}
		};
		item.setFont(FontManager.getRunescapeFont());
		item.setOpaque(false);
		item.setBorder(new EmptyBorder(0, 0, 0, 0));
		FontMetrics fm = item.getFontMetrics(item.getFont());
		item.setPreferredSize(new Dimension(Math.max(170, fm.stringWidth(text) + 44), ROW));
		item.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		return item;
	}

	/**
	 * A best-guess icon from the row's words.
	 */
	static Glyph glyphFor(String text)
	{
		String t = text.toLowerCase();
		if (t.startsWith("delete"))
		{
			return Glyph.DELETE;
		}
		if (t.startsWith("edit") || t.startsWith("rename"))
		{
			return Glyph.EDIT;
		}
		if (t.contains("favorite"))
		{
			return Glyph.STAR;
		}
		if (t.contains("archive"))
		{
			return Glyph.ARCHIVE;
		}
		if (t.contains("top"))
		{
			return Glyph.UP;
		}
		if (t.contains("bottom"))
		{
			return Glyph.DOWN;
		}
		if (t.startsWith("undo"))
		{
			return Glyph.UNDO;
		}
		if (t.startsWith("mark complete") || t.startsWith("mark as"))
		{
			return Glyph.CHECK;
		}
		if (t.contains("archive"))
		{
			return Glyph.ARCHIVE;
		}
		if (t.startsWith("restore"))
		{
			return Glyph.RESTORE;
		}
		if (t.startsWith("due") || t.startsWith("suggested") || t.startsWith("rebuild"))
		{
			return Glyph.CLOCK;
		}
		if (t.startsWith("set "))
		{
			return Glyph.NUMBER;
		}
		if (t.startsWith("add") || t.startsWith("new"))
		{
			return Glyph.ADD;
		}
		if (t.contains("export") || t.contains("import") || t.contains("backup") || t.contains("fresh"))
		{
			return Glyph.FILE;
		}
		return Glyph.NONE;
	}

	static void paintGlyph(Graphics2D g, Glyph glyph, int cx, int cy, Color c)
	{
		g.setColor(c);
		g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		switch (glyph)
		{
			case EDIT:
				g.drawLine(cx - 5, cy + 5, cx + 4, cy - 4);
				g.drawLine(cx - 5, cy + 5, cx - 5, cy + 2);
				g.drawLine(cx - 5, cy + 5, cx - 2, cy + 5);
				break;
			case STAR:
			{
				int[] xs = new int[10];
				int[] ys = new int[10];
				for (int i = 0; i < 10; i++)
				{
					double r = i % 2 == 0 ? 6 : 2.6;
					double a = Math.PI / 2 + i * Math.PI / 5;
					xs[i] = (int) Math.round(cx + r * Math.cos(a));
					ys[i] = (int) Math.round(cy - r * Math.sin(a));
				}
				g.drawPolygon(xs, ys, 10);
				break;
			}
			case UP:
				g.drawLine(cx, cy + 5, cx, cy - 5);
				g.drawLine(cx - 4, cy - 1, cx, cy - 5);
				g.drawLine(cx + 4, cy - 1, cx, cy - 5);
				break;
			case DOWN:
				g.drawLine(cx, cy - 5, cx, cy + 5);
				g.drawLine(cx - 4, cy + 1, cx, cy + 5);
				g.drawLine(cx + 4, cy + 1, cx, cy + 5);
				break;
			case CHECK:
				g.drawLine(cx - 4, cy, cx - 1, cy + 3);
				g.drawLine(cx - 1, cy + 3, cx + 5, cy - 4);
				break;
			case UNDO:
			case RESTORE:
				g.drawArc(cx - 5, cy - 5, 10, 10, 90, 270);
				g.drawLine(cx, cy - 5, cx - 3, cy - 7);
				g.drawLine(cx, cy - 5, cx - 3, cy - 2);
				break;
			case ARCHIVE:
				g.drawRect(cx - 5, cy - 4, 10, 3);
				g.drawRect(cx - 4, cy - 1, 8, 6);
				g.drawLine(cx - 1, cy + 1, cx + 1, cy + 1);
				break;
			case DELETE:
				g.drawLine(cx - 4, cy - 4, cx + 4, cy + 4);
				g.drawLine(cx + 4, cy - 4, cx - 4, cy + 4);
				break;
			case CLOCK:
				g.drawOval(cx - 5, cy - 5, 10, 10);
				g.drawLine(cx, cy, cx, cy - 3);
				g.drawLine(cx, cy, cx + 3, cy);
				break;
			case NUMBER:
				g.drawLine(cx - 2, cy - 5, cx - 3, cy + 5);
				g.drawLine(cx + 3, cy - 5, cx + 2, cy + 5);
				g.drawLine(cx - 5, cy - 2, cx + 5, cy - 2);
				g.drawLine(cx - 5, cy + 2, cx + 5, cy + 2);
				break;
			case EYE:
				g.drawOval(cx - 6, cy - 3, 12, 6);
				g.fillOval(cx - 2, cy - 2, 4, 4);
				break;
			case ADD:
				g.drawLine(cx - 5, cy, cx + 5, cy);
				g.drawLine(cx, cy - 5, cx, cy + 5);
				break;
			case FILE:
				g.drawRect(cx - 4, cy - 5, 8, 10);
				g.drawLine(cx - 2, cy - 1, cx + 2, cy - 1);
				g.drawLine(cx - 2, cy + 2, cx + 2, cy + 2);
				break;
			default:
				break;
		}
		g.setStroke(new BasicStroke(1f));
	}

	// ---------------------------------------------------------------- buttons

	/**
	 * A rounded button filled with {@code fill} (green for the main action, grey for Cancel, red for Delete).
	 */
	static JButton button(String text, Color fill)
	{
		JButton b = new JButton(text)
		{
			@Override
			protected void paintComponent(Graphics g)
			{
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				Color c = !isEnabled() ? SECONDARY.darker() : getModel().isPressed() ? fill.darker()
					: getModel().isRollover() ? fill.brighter() : fill;
				g2.setColor(c);
				g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
				g2.setFont(getFont());
				FontMetrics fm = g2.getFontMetrics();
				g2.setColor(isEnabled() ? Color.WHITE : Color.GRAY);
				g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2,
					(getHeight() + fm.getAscent() - fm.getDescent()) / 2);
				g2.dispose();
			}
		};
		b.setFont(fill == SECONDARY ? FontManager.getRunescapeFont() : FontManager.getRunescapeBoldFont());
		b.setContentAreaFilled(false);
		b.setBorderPainted(false);
		b.setFocusPainted(false);
		b.setOpaque(false);
		b.setRolloverEnabled(true);
		b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		FontMetrics fm = b.getFontMetrics(b.getFont());
		b.setPreferredSize(new Dimension(Math.max(72, fm.stringWidth(text) + 24), 26));
		return b;
	}

	// ---------------------------------------------------------------- pop-up windows

	/**
	 * Text for a pop-up window: wraps, keeps line breaks.
	 */
	static JLabel text(String message)
	{
		JLabel label = new JLabel("<html><body style='width:240px'>" + Ui.escape(message).replace("\n", "<br>")
			+ "</body></html>");
		label.setForeground(DIM_TEXT);
		return label;
	}

	/**
	 * Show a pop-up window with {@code body} and buttons (the last is the main one, in green, or red when
	 * {@code danger}). Returns the index of the button pressed, or -1 when closed with Escape.
	 */
	static int show(Component parent, String title, JComponent body, String[] buttons, boolean danger)
	{
		Window owner = parent == null ? null : parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
		JDialog dialog = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
		dialog.setUndecorated(true);
		boolean round = translucencySupported();
		if (round)
		{
			dialog.setBackground(new Color(0, 0, 0, 0));
		}
		int[] result = {-1};

		JPanel root = new JPanel(new BorderLayout(0, 10))
		{
			@Override
			protected void paintComponent(Graphics g)
			{
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				if (round)
				{
					g2.setComposite(AlphaComposite.SrcOver);
					g2.setColor(BACKGROUND);
					g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 14, 14));
					g2.setColor(BORDER);
					g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 14, 14));
				}
				else
				{
					g2.setColor(BACKGROUND);
					g2.fillRect(0, 0, getWidth(), getHeight());
					g2.setColor(BORDER);
					g2.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
				}
				g2.dispose();
			}
		};
		root.setOpaque(!round);
		root.setBorder(new EmptyBorder(14, 16, 12, 16));

		JLabel heading = new JLabel(title);
		heading.setFont(FontManager.getRunescapeBoldFont());
		heading.setForeground(Color.WHITE);
		root.add(heading, BorderLayout.NORTH);
		body.setOpaque(false);
		root.add(body, BorderLayout.CENTER);

		JPanel row = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
		row.setOpaque(false);
		for (int i = 0; i < buttons.length; i++)
		{
			boolean main = i == buttons.length - 1;
			JButton b = button(buttons[i], !main ? SECONDARY : danger ? DANGER : PRIMARY);
			int index = i;
			b.addActionListener(e ->
			{
				result[0] = index;
				dialog.dispose();
			});
			row.add(b);
			if (main)
			{
				dialog.getRootPane().setDefaultButton(b);
			}
		}
		root.add(row, BorderLayout.SOUTH);

		root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "close");
		root.getActionMap().put("close", new AbstractAction()
		{
			@Override
			public void actionPerformed(ActionEvent e)
			{
				dialog.dispose();
			}
		});

		// Drag the window by its title.
		MouseAdapter drag = new MouseAdapter()
		{
			private Point start;

			@Override
			public void mousePressed(MouseEvent e)
			{
				start = e.getPoint();
			}

			@Override
			public void mouseDragged(MouseEvent e)
			{
				if (start != null)
				{
					Point at = dialog.getLocation();
					dialog.setLocation(at.x + e.getX() - start.x, at.y + e.getY() - start.y);
				}
			}
		};
		heading.addMouseListener(drag);
		heading.addMouseMotionListener(drag);

		dialog.setContentPane(root);
		dialog.pack();
		dialog.setLocationRelativeTo(parent);
		dialog.setVisible(true);
		return result[0];
	}

	static boolean confirm(Component parent, String title, String message, String action, boolean danger)
	{
		return show(parent, title, text(message), new String[]{"Cancel", action}, danger) == 1;
	}

	static void message(Component parent, String title, String message)
	{
		show(parent, title, text(message), new String[]{"OK"}, false);
	}

	/**
	 * A pop-up window around your own content, with Cancel and a main button. True when the main button was pressed.
	 */
	static boolean ask(Component parent, String title, JComponent content, String action)
	{
		return show(parent, title, content, new String[]{"Cancel", action}, false) == 1;
	}

	private static boolean translucencySupported()
	{
		try
		{
			GraphicsDevice device = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
			return device.isWindowTranslucencySupported(GraphicsDevice.WindowTranslucency.PERPIXEL_TRANSLUCENT);
		}
		catch (RuntimeException e)
		{
			return false;
		}
	}

	/**
	 * An icon that paints a glyph, for places that take a Swing icon.
	 */
	static Icon icon(Glyph glyph, Color colour)
	{
		return new Icon()
		{
			@Override
			public void paintIcon(Component c, Graphics g, int x, int y)
			{
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				paintGlyph(g2, glyph, x + 7, y + 7, colour);
				g2.dispose();
			}

			@Override
			public int getIconWidth()
			{
				return 14;
			}

			@Override
			public int getIconHeight()
			{
				return 14;
			}
		};
	}

	static Font small()
	{
		return FontManager.getRunescapeSmallFont();
	}

	static Color panelText()
	{
		return ColorScheme.LIGHT_GRAY_COLOR;
	}

	// ---------------------------------------------------------------- form pieces

	/**
	 * A small, dim, upper-case label for a form box ("WHAT", "AMOUNT", "DUE").
	 */
	static JLabel caps(String text)
	{
		JLabel label = new JLabel()
		{
			@Override
			public void setText(String t)
			{
				super.setText(t == null ? null : t.toUpperCase());
			}
		};
		label.setText(text);
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(DIM_TEXT);
		return label;
	}

	/**
	 * Two or more buttons side by side where one is picked (e.g. Daily | One-time).
	 */
	static final class Segmented extends JPanel
	{
		private final JButton[] buttons;
		private int selected;

		Segmented(String[] labels, java.util.function.IntConsumer onPick)
		{
			super(new java.awt.GridLayout(1, labels.length, 4, 0));
			setOpaque(false);
			buttons = new JButton[labels.length];
			for (int i = 0; i < labels.length; i++)
			{
				int index = i;
				JButton b = new JButton(labels[i])
				{
					@Override
					protected void paintComponent(Graphics g)
					{
						Graphics2D g2 = (Graphics2D) g.create();
						g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
						boolean on = index == selected;
						Color fill = on ? SELECTED : getModel().isRollover() && isEnabled() ? SECONDARY.brighter() : SECONDARY;
						g2.setColor(isEnabled() ? fill : fill.darker());
						g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
						g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
						g2.setFont(on ? FontManager.getRunescapeBoldFont() : FontManager.getRunescapeFont());
						FontMetrics fm = g2.getFontMetrics();
						g2.setColor(isEnabled() ? Color.WHITE : Color.GRAY);
						g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2,
							(getHeight() + fm.getAscent() - fm.getDescent()) / 2);
						g2.dispose();
					}
				};
				b.setContentAreaFilled(false);
				b.setBorderPainted(false);
				b.setFocusPainted(false);
				b.setRolloverEnabled(true);
				b.setPreferredSize(new Dimension(60, 24));
				b.addActionListener(e ->
				{
					select(index);
					onPick.accept(index);
				});
				buttons[i] = b;
				add(b);
			}
		}

		void select(int index)
		{
			selected = index;
			repaint();
		}

		@Override
		public void setEnabled(boolean enabled)
		{
			super.setEnabled(enabled);
			for (JButton b : buttons)
			{
				b.setEnabled(enabled);
			}
		}
	}

	/**
	 * A small round "quick pick" button, e.g. +100k.
	 */
	static JButton chip(String text, Runnable action)
	{
		JButton b = new JButton(text)
		{
			@Override
			protected void paintComponent(Graphics g)
			{
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g2.setColor(getModel().isRollover() ? SELECTED : SECONDARY);
				g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
				g2.setFont(getFont());
				FontMetrics fm = g2.getFontMetrics();
				g2.setColor(Color.WHITE);
				g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2,
					(getHeight() + fm.getAscent() - fm.getDescent()) / 2);
				g2.dispose();
			}
		};
		b.setFont(FontManager.getRunescapeSmallFont());
		b.setContentAreaFilled(false);
		b.setBorderPainted(false);
		b.setFocusPainted(false);
		b.setRolloverEnabled(true);
		b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		FontMetrics fm = b.getFontMetrics(b.getFont());
		b.setPreferredSize(new Dimension(fm.stringWidth(text) + 16, 18));
		b.addActionListener(e -> action.run());
		return b;
	}
}
