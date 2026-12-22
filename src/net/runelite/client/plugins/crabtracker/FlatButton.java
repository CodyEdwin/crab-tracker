package net.runelite.client.plugins.crabtracker;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JButton;
import javax.swing.border.EmptyBorder;

/** Compact rounded button with hover and pressed states for the Crab Tracker controls. */
final class FlatButton extends JButton
{
	private static final long serialVersionUID = 1L;

	private final Color normal;
	private final Color hover;
	private final Color pressed;
	private boolean over;
	private boolean down;

	FlatButton(String text, Color normal, Color hover, Color foreground)
	{
		super(text);
		this.normal = normal;
		this.hover = hover;
		this.pressed = hover.darker();
		setForeground(foreground);
		setFont(CrabTrackerFonts.get(10f, Font.BOLD));
		setContentAreaFilled(false);
		setFocusPainted(false);
		setBorderPainted(false);
		setOpaque(false);
		setBorder(new EmptyBorder(6, 8, 6, 8));
		setRolloverEnabled(true);

		addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseEntered(MouseEvent e)
			{
				over = true;
				repaint();
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				over = false;
				down = false;
				repaint();
			}

			@Override
			public void mousePressed(MouseEvent e)
			{
				down = true;
				repaint();
			}

			@Override
			public void mouseReleased(MouseEvent e)
			{
				down = false;
				repaint();
			}
		});
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D g2 = (Graphics2D) g.create();
		try
		{
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(down && over ? pressed : over ? hover : normal);
			g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 9, 9));
		}
		finally
		{
			g2.dispose();
		}
		super.paintComponent(g);
	}
}
