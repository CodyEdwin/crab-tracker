package net.runelite.client.plugins.crabtracker;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComponent;

/** Thin rounded progress bar for progress towards the next Hunter level. */
final class CrabProgressBar extends JComponent
{
	private static final long serialVersionUID = 1L;

	private double progress;
	private boolean complete;

	CrabProgressBar()
	{
		setOpaque(false);
		setPreferredSize(new Dimension(140, 7));
		setMinimumSize(new Dimension(60, 7));
		setMaximumSize(new Dimension(Integer.MAX_VALUE, 7));
	}

	void setProgress(double progress, boolean complete)
	{
		double clamped = Math.max(0.0, Math.min(1.0, progress));
		if (Math.abs(clamped - this.progress) < 0.0005 && complete == this.complete)
		{
			return;
		}
		this.progress = clamped;
		this.complete = complete;
		repaint();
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
			g2.setColor(CrabTrackerTheme.TRACK);
			g2.fill(new RoundRectangle2D.Float(0, 0, w, h, h, h));
			int fill = (int) Math.round(w * progress);
			if (fill > 0)
			{
				g2.setColor(complete ? CrabTrackerTheme.GREEN : CrabTrackerTheme.ACCENT);
				g2.fill(new RoundRectangle2D.Float(0, 0, Math.max(h, fill), h, h, h));
			}
		}
		finally
		{
			g2.dispose();
		}
	}
}
