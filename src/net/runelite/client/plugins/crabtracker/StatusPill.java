package net.runelite.client.plugins.crabtracker;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComponent;

/** Small rounded status badge in the Hunter card. */
final class StatusPill extends JComponent
{
	private static final long serialVersionUID = 1L;

	private String text = "";
	private Color background = CrabTrackerTheme.CARD_ALT;
	private Color foreground = CrabTrackerTheme.MUTED;
	private final Font font = CrabTrackerFonts.get(8f, Font.BOLD);

	StatusPill()
	{
		setOpaque(false);
		setFont(font);
	}

	void set(String text, Color background, Color foreground)
	{
		if (text.equals(this.text) && background.equals(this.background)
			&& foreground.equals(this.foreground))
		{
			return;
		}
		this.text = text;
		this.background = background;
		this.foreground = foreground;
		revalidate();
		repaint();
	}

	@Override
	public Dimension getPreferredSize()
	{
		FontMetrics fm = getFontMetrics(font);
		return new Dimension(fm.stringWidth(text) + 12, fm.getHeight() + 1);
	}

	@Override
	public Dimension getMinimumSize()
	{
		return getPreferredSize();
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D g2 = (Graphics2D) g.create();
		try
		{
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			int w = getWidth();
			int h = getHeight();
			g2.setColor(background);
			g2.fill(new RoundRectangle2D.Float(0, 0, w, h, h, h));
			g2.setColor(foreground);
			g2.setFont(font);
			FontMetrics fm = g2.getFontMetrics();
			int x = Math.max(0, (w - fm.stringWidth(text)) / 2);
			int y = (h - fm.getHeight()) / 2 + fm.getAscent();
			g2.drawString(text, x, y);
		}
		finally
		{
			g2.dispose();
		}
	}
}
