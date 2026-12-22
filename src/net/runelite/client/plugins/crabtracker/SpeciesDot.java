package net.runelite.client.plugins.crabtracker;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JComponent;

/** Small coloured circle used beside a crab species. */
final class SpeciesDot extends JComponent
{
	private static final long serialVersionUID = 1L;

	private final Color color;

	SpeciesDot(CrabSpecies species, Color color)
	{
		this.color = color;
		setOpaque(false);
		setPreferredSize(new Dimension(10, 10));
		setMinimumSize(new Dimension(10, 10));
		setMaximumSize(new Dimension(10, 10));
		setToolTipText(species.displayName());
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D g2 = (Graphics2D) g.create();
		try
		{
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(color);
			g2.fillOval(1, 1, getWidth() - 2, getHeight() - 2);
		}
		finally
		{
			g2.dispose();
		}
	}
}
