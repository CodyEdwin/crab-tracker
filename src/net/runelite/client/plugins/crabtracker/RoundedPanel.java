package net.runelite.client.plugins.crabtracker;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JPanel;

/** Panel with a rounded background and subtle outline, used for the tracker cards. */
final class RoundedPanel extends JPanel
{
	private static final long serialVersionUID = 1L;

	private final int arc;
	private final Color fill;
	private final Color outline;

	RoundedPanel(LayoutManager layout, int arc, Color fill, Color outline)
	{
		super(layout);
		this.arc = arc;
		this.fill = fill;
		this.outline = outline;
		setOpaque(false);
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D g2 = (Graphics2D) g.create();
		try
		{
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			RoundRectangle2D shape = new RoundRectangle2D.Float(0.5f, 0.5f,
				getWidth() - 1f, getHeight() - 1f, arc, arc);
			g2.setColor(fill);
			g2.fill(shape);
			if (outline != null)
			{
				g2.setColor(outline);
				g2.draw(shape);
			}
		}
		finally
		{
			g2.dispose();
		}
		super.paintComponent(g);
	}
}
