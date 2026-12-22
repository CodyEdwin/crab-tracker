package net.runelite.client.plugins.crabtracker;

import java.awt.Font;

/** Consistent fonts for the panel; uses the platform UI font so no large font files are bundled. */
final class CrabTrackerFonts
{
	private CrabTrackerFonts()
	{
	}

	static Font get(float size, int style)
	{
		return new Font(Font.SANS_SERIF, style, Math.round(size));
	}

	static Font get(float size, int style, boolean mono)
	{
		return new Font(mono ? Font.MONOSPACED : Font.SANS_SERIF, style, Math.round(size));
	}
}
