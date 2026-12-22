package net.runelite.client.plugins.crabtracker;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.text.NumberFormat;
import java.util.Locale;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.PluginPanel;

/** Sidebar panel: Hunter progress, session catches/rates and per-species tracking. */
final class CrabTrackerPanel extends PluginPanel
{
	private static final long serialVersionUID = 1L;
	private static final NumberFormat NUMBERS = NumberFormat.getIntegerInstance(Locale.US);

	private final CrabTrackerLogic logic;
	private final Runnable onResetLifetime;

	private final StatusPill statusPill = new StatusPill();
	private final JLabel hunterLevelLabel = new JLabel("Level —");
	private final CrabProgressBar hunterBar = new CrabProgressBar();
	private final JLabel xpToNextLabel = new JLabel("Log in to load Hunter XP");
	private final JLabel etaLabel = new JLabel("Time to next level: —");
	private final JLabel[] toNextLabels = new JLabel[CrabSpecies.values().length];

	private final JLabel sessionTimeLabel = new JLabel("00:00:00");
	private final JLabel totalCaughtLabel = new JLabel("0");
	private final JLabel catchesPerHourLabel = new JLabel("0");
	private final JLabel sessionXpLabel = new JLabel("0");
	private final JLabel xpHourLabel = new JLabel("0");
	private final JLabel lastCatchLabel = new JLabel("Last catch: —");

	private final JLabel[] speciesCountLabels = new JLabel[CrabSpecies.values().length];
	private final JLabel[] speciesRateLabels = new JLabel[CrabSpecies.values().length];

	private final JLabel lifetimeTotalLabel = new JLabel("0 crabs");
	private final JLabel lifetimeBreakdownLabel = new JLabel("Red 0  ·  Blue 0  ·  Rainbow 0");

	private final Timer timer;

	CrabTrackerPanel(CrabTrackerLogic logic, Runnable onResetLifetime)
	{
		super(true);
		this.logic = logic;
		this.onResetLifetime = onResetLifetime;

		setLayout(new BorderLayout());
		setBackground(CrabTrackerTheme.BACKGROUND);
		setBorder(new EmptyBorder(8, 8, 8, 8));
		JScrollPane scroll = getScrollPane();
		if (scroll != null)
		{
			scroll.setBorder(null);
			scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
			scroll.getViewport().setBackground(CrabTrackerTheme.BACKGROUND);
			scroll.getVerticalScrollBar().setUnitIncrement(16);
		}

		JPanel content = new JPanel();
		content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
		content.setOpaque(false);
		content.setAlignmentX(Component.LEFT_ALIGNMENT);

		content.add(header());
		content.add(Box.createVerticalStrut(8));
		content.add(hunterCard());
		content.add(Box.createVerticalStrut(8));
		content.add(sessionCard());
		content.add(Box.createVerticalStrut(8));
		content.add(speciesCard());
		content.add(Box.createVerticalStrut(8));
		content.add(lifetimeCard());
		content.add(Box.createVerticalStrut(8));
		content.add(buttons());
		content.add(Box.createVerticalStrut(4));

		add(content, BorderLayout.NORTH);

		timer = new Timer(1000, e -> refresh());
		timer.start();
		refresh();
	}

	void stopTimer()
	{
		timer.stop();
	}

	// ------------------------------------------------------------------ layout

	private JPanel header()
	{
		JPanel titleRow = new JPanel(new BorderLayout());
		titleRow.setOpaque(false);
		titleRow.setAlignmentX(Component.LEFT_ALIGNMENT);

		JPanel left = new JPanel();
		left.setLayout(new BoxLayout(left, BoxLayout.X_AXIS));
		left.setOpaque(false);
		JPanel accentBar = new JPanel();
		accentBar.setBackground(CrabTrackerTheme.ACCENT);
		accentBar.setPreferredSize(new Dimension(3, 22));
		accentBar.setMaximumSize(new Dimension(3, 22));
		JLabel title = new JLabel("Crab Tracker");
		title.setForeground(CrabTrackerTheme.TEXT);
		title.setFont(CrabTrackerFonts.get(18f, Font.BOLD));
		left.add(accentBar);
		left.add(Box.createHorizontalStrut(7));
		left.add(title);
		titleRow.add(left, BorderLayout.WEST);

		JLabel subtitle = new JLabel("Crab trapping  ·  Hunter tracker");
		subtitle.setForeground(CrabTrackerTheme.MUTED);
		subtitle.setFont(CrabTrackerFonts.get(10f, Font.PLAIN));
		subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

		JPanel panel = new JPanel();
		panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
		panel.setOpaque(false);
		panel.setAlignmentX(Component.LEFT_ALIGNMENT);
		panel.add(titleRow);
		panel.add(Box.createVerticalStrut(3));
		panel.add(subtitle);
		return panel;
	}

	private JPanel hunterCard()
	{
		RoundedPanel card = card();
		card.add(sectionLabel("HUNTER"));

		JPanel top = new JPanel(new BorderLayout(4, 0));
		top.setOpaque(false);
		top.setAlignmentX(Component.LEFT_ALIGNMENT);
		top.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
		hunterLevelLabel.setForeground(CrabTrackerTheme.TEXT);
		hunterLevelLabel.setFont(CrabTrackerFonts.get(22f, Font.BOLD));
		top.add(hunterLevelLabel, BorderLayout.WEST);
		top.add(statusPill, BorderLayout.EAST);
		card.add(Box.createVerticalStrut(2));
		card.add(top);

		card.add(Box.createVerticalStrut(4));
		hunterBar.setAlignmentX(Component.LEFT_ALIGNMENT);
		card.add(hunterBar);
		card.add(Box.createVerticalStrut(5));
		xpToNextLabel.setForeground(CrabTrackerTheme.MUTED);
		xpToNextLabel.setFont(CrabTrackerFonts.get(9.5f, Font.PLAIN));
		xpToNextLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
		card.add(xpToNextLabel);
		card.add(Box.createVerticalStrut(2));
		etaLabel.setForeground(CrabTrackerTheme.MUTED);
		etaLabel.setFont(CrabTrackerFonts.get(9.5f, Font.PLAIN));
		etaLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
		card.add(etaLabel);

		card.add(Box.createVerticalStrut(9));
		JLabel nextCaption = new JLabel("CATCHES TO NEXT LEVEL");
		nextCaption.setForeground(CrabTrackerTheme.MUTED);
		nextCaption.setFont(CrabTrackerFonts.get(8f, Font.BOLD));
		nextCaption.setAlignmentX(Component.LEFT_ALIGNMENT);
		card.add(nextCaption);
		card.add(Box.createVerticalStrut(4));

		JPanel nextRow = new JPanel(new GridLayout(1, 3, 4, 0));
		nextRow.setOpaque(false);
		nextRow.setAlignmentX(Component.LEFT_ALIGNMENT);
		nextRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
		for (CrabSpecies species : CrabSpecies.values())
		{
			JPanel column = new JPanel();
			column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
			column.setOpaque(false);
			JLabel name = new JLabel(species.shortName().toUpperCase(Locale.ROOT));
			name.setForeground(new Color(species.rgb()));
			name.setFont(CrabTrackerFonts.get(7.5f, Font.BOLD));
			JLabel value = new JLabel("—");
			value.setForeground(CrabTrackerTheme.TEXT);
			value.setFont(CrabTrackerFonts.get(12f, Font.BOLD));
			toNextLabels[species.ordinal()] = value;
			column.add(name);
			column.add(Box.createVerticalStrut(1));
			column.add(value);
			nextRow.add(column);
		}
		card.add(nextRow);
		return card;
	}

	private JPanel sessionCard()
	{
		RoundedPanel card = card();
		JPanel head = new JPanel(new BorderLayout());
		head.setOpaque(false);
		head.setAlignmentX(Component.LEFT_ALIGNMENT);
		head.add(sectionLabel("SESSION"), BorderLayout.WEST);
		sessionTimeLabel.setForeground(CrabTrackerTheme.MUTED);
		sessionTimeLabel.setFont(CrabTrackerFonts.get(9f, Font.BOLD, true));
		head.add(sessionTimeLabel, BorderLayout.EAST);
		card.add(head);
		card.add(Box.createVerticalStrut(3));

		totalCaughtLabel.setForeground(CrabTrackerTheme.TEXT);
		totalCaughtLabel.setFont(CrabTrackerFonts.get(28f, Font.BOLD));
		totalCaughtLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
		card.add(totalCaughtLabel);
		JLabel caughtCaption = new JLabel("CRABS CAUGHT");
		caughtCaption.setForeground(CrabTrackerTheme.MUTED);
		caughtCaption.setFont(CrabTrackerFonts.get(8f, Font.BOLD));
		caughtCaption.setAlignmentX(Component.LEFT_ALIGNMENT);
		card.add(caughtCaption);
		card.add(Box.createVerticalStrut(8));

		JPanel stats = new JPanel(new GridLayout(1, 3, 4, 0));
		stats.setOpaque(false);
		stats.setAlignmentX(Component.LEFT_ALIGNMENT);
		stats.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
		stats.add(statBox("CRABS / HR", catchesPerHourLabel));
		stats.add(statBox("XP GAINED", sessionXpLabel));
		stats.add(statBox("XP / HR", xpHourLabel));
		card.add(stats);

		card.add(Box.createVerticalStrut(6));
		lastCatchLabel.setForeground(CrabTrackerTheme.MUTED);
		lastCatchLabel.setFont(CrabTrackerFonts.get(9f, Font.PLAIN));
		lastCatchLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
		card.add(lastCatchLabel);
		return card;
	}

	private JPanel speciesCard()
	{
		RoundedPanel card = card();
		JLabel caption = sectionLabel("SPECIES CAUGHT");
		card.add(caption);
		card.add(Box.createVerticalStrut(5));
		CrabSpecies[] species = CrabSpecies.values();
		for (int i = 0; i < species.length; i++)
		{
			if (i > 0)
			{
				card.add(Box.createVerticalStrut(6));
			}
			card.add(speciesRow(species[i]));
		}
		return card;
	}

	private JPanel speciesRow(CrabSpecies species)
	{
		JPanel row = new JPanel(new BorderLayout(6, 0));
		row.setOpaque(false);
		row.setAlignmentX(Component.LEFT_ALIGNMENT);
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));

		JPanel left = new JPanel(new BorderLayout(7, 0));
		left.setOpaque(false);
		JPanel dotWrap = new JPanel();
		dotWrap.setLayout(new BoxLayout(dotWrap, BoxLayout.Y_AXIS));
		dotWrap.setOpaque(false);
		dotWrap.add(Box.createVerticalGlue());
		dotWrap.add(new SpeciesDot(species, new Color(species.rgb())));
		dotWrap.add(Box.createVerticalGlue());
		left.add(dotWrap, BorderLayout.WEST);

		JPanel text = new JPanel();
		text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
		text.setOpaque(false);
		JLabel name = new JLabel(species.displayName());
		name.setForeground(CrabTrackerTheme.TEXT);
		name.setFont(CrabTrackerFonts.get(11.5f, Font.BOLD));
		JLabel meta = new JLabel(species.xpPerCatch() + " XP  ·  Lv " + species.levelRequired());
		meta.setForeground(CrabTrackerTheme.MUTED);
		meta.setFont(CrabTrackerFonts.get(8.5f, Font.PLAIN));
		text.add(name);
		text.add(Box.createVerticalStrut(1));
		text.add(meta);
		left.add(text, BorderLayout.CENTER);
		row.add(left, BorderLayout.CENTER);

		JPanel right = new JPanel();
		right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
		right.setOpaque(false);
		JLabel count = new JLabel("0");
		count.setForeground(CrabTrackerTheme.TEXT);
		count.setFont(CrabTrackerFonts.get(13f, Font.BOLD));
		count.setHorizontalAlignment(SwingConstants.RIGHT);
		count.setAlignmentX(Component.RIGHT_ALIGNMENT);
		JLabel rate = new JLabel("0/hr");
		rate.setForeground(CrabTrackerTheme.MUTED);
		rate.setFont(CrabTrackerFonts.get(8.5f, Font.PLAIN));
		rate.setHorizontalAlignment(SwingConstants.RIGHT);
		rate.setAlignmentX(Component.RIGHT_ALIGNMENT);
		speciesCountLabels[species.ordinal()] = count;
		speciesRateLabels[species.ordinal()] = rate;
		right.add(count);
		right.add(Box.createVerticalStrut(1));
		right.add(rate);
		row.add(right, BorderLayout.EAST);
		return row;
	}

	private JPanel lifetimeCard()
	{
		RoundedPanel card = card();
		card.add(sectionLabel("ALL-TIME"));
		card.add(Box.createVerticalStrut(3));
		lifetimeTotalLabel.setForeground(CrabTrackerTheme.TEXT);
		lifetimeTotalLabel.setFont(CrabTrackerFonts.get(15f, Font.BOLD));
		lifetimeTotalLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
		card.add(lifetimeTotalLabel);
		card.add(Box.createVerticalStrut(2));
		lifetimeBreakdownLabel.setForeground(CrabTrackerTheme.MUTED);
		lifetimeBreakdownLabel.setFont(CrabTrackerFonts.get(9f, Font.PLAIN));
		lifetimeBreakdownLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
		card.add(lifetimeBreakdownLabel);
		return card;
	}

	private JPanel buttons()
	{
		JPanel buttons = new JPanel(new GridLayout(1, 2, 6, 0));
		buttons.setOpaque(false);
		buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
		buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));

		FlatButton resetSession = new FlatButton("Reset session", CrabTrackerTheme.CARD_ALT, CrabTrackerTheme.HOVER, CrabTrackerTheme.TEXT);
		resetSession.setToolTipText("Reset session catches, XP and timer (all-time totals stay)");
		resetSession.addActionListener(e ->
		{
			logic.resetSession();
			refresh();
		});
		FlatButton resetLifetime = new FlatButton("Reset all-time", CrabTrackerTheme.CARD_ALT, CrabTrackerTheme.RED_BG, CrabTrackerTheme.RED);
		resetLifetime.setToolTipText("Reset all-time crab totals");
		resetLifetime.addActionListener(e ->
		{
			int result = JOptionPane.showConfirmDialog(this,
				"Reset all-time crab totals?", "Crab Tracker", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
			if (result == JOptionPane.OK_OPTION)
			{
				onResetLifetime.run();
				refresh();
			}
		});
		buttons.add(resetSession);
		buttons.add(resetLifetime);
		return buttons;
	}

	private static RoundedPanel card()
	{
		RoundedPanel card = new RoundedPanel(null, 14, CrabTrackerTheme.CARD, CrabTrackerTheme.BORDER);
		card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
		card.setBorder(new EmptyBorder(9, 10, 10, 10));
		card.setAlignmentX(Component.LEFT_ALIGNMENT);
		return card;
	}

	private static JLabel sectionLabel(String text)
	{
		JLabel label = new JLabel(text);
		label.setForeground(CrabTrackerTheme.ACCENT);
		label.setFont(CrabTrackerFonts.get(8.5f, Font.BOLD));
		label.setAlignmentX(Component.LEFT_ALIGNMENT);
		return label;
	}

	private static JPanel statBox(String label, JLabel value)
	{
		JPanel box = new JPanel();
		box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
		box.setOpaque(false);
		JLabel caption = new JLabel(label);
		caption.setForeground(CrabTrackerTheme.MUTED);
		caption.setFont(CrabTrackerFonts.get(7f, Font.BOLD));
		value.setForeground(CrabTrackerTheme.TEXT);
		value.setFont(CrabTrackerFonts.get(11.5f, Font.BOLD));
		box.add(caption);
		box.add(Box.createVerticalStrut(2));
		box.add(value);
		return box;
	}

	// ------------------------------------------------------------------ refresh

	void refresh()
	{
		if (logic == null)
		{
			return;
		}

		boolean loggedIn = logic.isLoggedIn();
		boolean known = logic.hunterKnown() && loggedIn;
		int level = logic.hunterLevel();
		if (!known)
		{
			hunterLevelLabel.setText("Level —");
			statusPill.set("LOG IN", CrabTrackerTheme.CARD_ALT, CrabTrackerTheme.MUTED);
			hunterBar.setProgress(0.0, false);
			xpToNextLabel.setText("Log in to load Hunter level and XP");
			etaLabel.setText("Time to next level: —");
			for (CrabSpecies species : CrabSpecies.values())
			{
				toNextLabels[species.ordinal()].setText("—");
				toNextLabels[species.ordinal()].setForeground(CrabTrackerTheme.TEXT);
			}
		}
		else if (level >= 99)
		{
			hunterLevelLabel.setText("Level 99");
			statusPill.set("MAXED", CrabTrackerTheme.GREEN_BG, CrabTrackerTheme.GREEN);
			hunterBar.setProgress(1.0, true);
			xpToNextLabel.setText(formatNumber(logic.hunterXp()) + " Hunter XP");
			etaLabel.setText("Max Hunter level reached");
			for (CrabSpecies species : CrabSpecies.values())
			{
				toNextLabels[species.ordinal()].setText("MAX");
				toNextLabels[species.ordinal()].setForeground(CrabTrackerTheme.GREEN);
			}
		}
		else
		{
			hunterLevelLabel.setText("Level " + level);
			statusPill.set("LOGGED IN", CrabTrackerTheme.GREEN_BG, CrabTrackerTheme.GREEN);
			hunterBar.setProgress(logic.hunterProgress(), false);
			xpToNextLabel.setText(formatNumber(logic.xpRemainingToNextLevel()) + " XP to level " + (level + 1));
			long etaMs = logic.timeToNextLevelMs();
			etaLabel.setText(etaMs < 0L
				? "Time to level " + (level + 1) + ": — (need catch rate)"
				: "Time to level " + (level + 1) + ": ~" + formatEta(etaMs));
			for (CrabSpecies species : CrabSpecies.values())
			{
				toNextLabels[species.ordinal()].setText(formatNumber(logic.catchesToNextLevel(species)));
				toNextLabels[species.ordinal()].setForeground(CrabTrackerTheme.TEXT);
			}
		}

		long sessionTotal = logic.sessionTotal();
		long elapsed = logic.sessionElapsedMs();
		sessionTimeLabel.setText(sessionTotal == 0 ? "00:00:00" : formatDuration(elapsed));
		totalCaughtLabel.setText(formatNumber(sessionTotal));
		catchesPerHourLabel.setText(formatRate(logic.catchesPerHour()));
		sessionXpLabel.setText(formatCompact(logic.xpGained()));
		xpHourLabel.setText(formatCompact((long) Math.round(logic.xpPerHour())));
		CrabSpecies last = logic.lastCaught();
		lastCatchLabel.setText("Last catch: " + (last == null ? "—" : last.displayName()));

		for (CrabSpecies species : CrabSpecies.values())
		{
			long count = logic.sessionCount(species);
			speciesCountLabels[species.ordinal()].setText(formatNumber(count));
			speciesRateLabels[species.ordinal()].setText(formatCountRate(logic.speciesPerHour(species)) + "/hr");
		}

		lifetimeTotalLabel.setText(formatNumber(logic.lifetimeTotal()) + (logic.lifetimeTotal() == 1 ? " crab" : " crabs"));
		lifetimeBreakdownLabel.setText(
			"Red " + formatCompact(logic.lifetimeCount(CrabSpecies.RED))
				+ "  ·  Blue " + formatCompact(logic.lifetimeCount(CrabSpecies.BLUE))
				+ "  ·  Rainbow " + formatCompact(logic.lifetimeCount(CrabSpecies.RAINBOW)));

		revalidate();
		repaint();
	}

	// ------------------------------------------------------------------ formatting

	static String formatNumber(long value)
	{
		return NUMBERS.format(Math.max(0L, value));
	}

	static String formatCompact(long value)
	{
		long v = Math.max(0L, value);
		if (v < 1_000L)
		{
			return Long.toString(v);
		}
		if (v < 1_000_000L)
		{
			return trim(v / 1_000.0) + "K";
		}
		if (v < 1_000_000_000L)
		{
			return trim(v / 1_000_000.0) + "M";
		}
		return trim(v / 1_000_000_000.0) + "B";
	}

	private static String trim(double value)
	{
		String s = String.format(Locale.US, "%.1f", value);
		return s.endsWith(".0") ? s.substring(0, s.length() - 2) : s;
	}

	private static String formatRate(double value)
	{
		if (value <= 0.0)
		{
			return "0";
		}
		if (value < 100_000.0)
		{
			return formatNumber(Math.round(value));
		}
		return formatCompact(Math.round(value));
	}

	private static String formatCountRate(double value)
	{
		if (value <= 0.0)
		{
			return "0";
		}
		if (value < 100_000.0)
		{
			return formatNumber(Math.round(value));
		}
		return formatCompact(Math.round(value));
	}

	static String formatEta(long millis)
	{
		long minutes = Math.max(1L, (Math.max(0L, millis) + 59_999L) / 60_000L);
		long hours = minutes / 60L;
		long mins = minutes % 60L;
		if (hours >= 99L)
		{
			return "99h+";
		}
		return hours > 0L ? hours + "h " + mins + "m" : mins + "m";
	}

	private static String formatDuration(long millis)
	{
		long totalSeconds = Math.max(0L, millis / 1000L);
		long hours = totalSeconds / 3600L;
		long minutes = (totalSeconds % 3600L) / 60L;
		long seconds = totalSeconds % 60L;
		return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds);
	}
}
