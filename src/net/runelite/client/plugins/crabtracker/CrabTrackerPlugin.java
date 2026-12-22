package net.runelite.client.plugins.crabtracker;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.InventoryID;
import net.runelite.api.Skill;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.StatChanged;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;

/**
 * Tracks crab trapping catches in a side panel.
 *
 * A catch is counted when a crab appears in the inventory shortly after the player clicks "Empty"
 * on a full crab trap. The panel shows Hunter level/XP progress, time and per-species catches to
 * the next level, session catches/XP per hour, per-species counts and persistent all-time totals.
 */
@SuppressWarnings("deprecation") // InventoryID enum is the API available to hot-loaded plugins.
@PluginDescriptor(
	name = "Crab Tracker",
	description = "Tracks crab trapping catches, XP per hour and time to the next Hunter level",
	tags = {"hunter", "crab", "crab trapping", "tracker", "xp", "skilling"},
	enabledByDefault = true)
public class CrabTrackerPlugin extends Plugin
{
	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private EventBus eventBus;

	private CrabTrackerLogic logic;
	private CrabTrackerStore store;
	private CrabTrackerPanel panel;
	private NavigationButton navButton;
	private ExecutorService io;
	private EventBus.Subscriber menuSub;
	private EventBus.Subscriber inventorySub;
	private EventBus.Subscriber statSub;
	private EventBus.Subscriber gameStateSub;

	@Override
	protected void startUp()
	{
		store = new CrabTrackerStore();
		io = Executors.newSingleThreadExecutor(r ->
		{
			Thread thread = new Thread(r, "CrabTrackerIO");
			thread.setDaemon(true);
			return thread;
		});
		logic = new CrabTrackerLogic();
		logic.loadLifetime(store.load());
		panel = new CrabTrackerPanel(logic, this::resetLifetime);

		navButton = NavigationButton.builder()
			.tooltip("Crab Tracker")
			.icon(icon())
			.priority(8)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navButton);

		// Registered by hand rather than with @Subscribe: this JVM cannot turn reflective
		// subscriber methods of a hot-loaded plugin class into consumers (LambdaConversionException).
		menuSub = eventBus.register(MenuOptionClicked.class, e ->
		{
			CrabTrackerLogic current = logic;
			if (current != null)
			{
				// Param0/param1 are the clicked object's scene location for game-object actions; include
				// them so rapid Empty clicks on two traps sharing a full-trap object ID are not merged.
				long locationKey = ((long) e.getParam0() << 32) | (e.getParam1() & 0xFFFFFFFFL);
				current.onMenuOptionClicked(e.getMenuOption(), e.getMenuTarget(), e.getId(), locationKey);
			}
		}, 0);
		inventorySub = eventBus.register(ItemContainerChanged.class, this::onItemContainerChanged, 0);
		statSub = eventBus.register(StatChanged.class, this::onStatChanged, 0);
		gameStateSub = eventBus.register(GameStateChanged.class, e -> onGameStateChanged(e.getGameState()), 0);

		// The plugin may be hot-loaded while already logged in.
		clientThread.invokeLater(this::syncState);
		System.out.println("CrabTracker: started");
	}

	@Override
	protected void shutDown()
	{
		if (menuSub != null)
		{
			eventBus.unregister(menuSub);
			menuSub = null;
		}
		if (inventorySub != null)
		{
			eventBus.unregister(inventorySub);
			inventorySub = null;
		}
		if (statSub != null)
		{
			eventBus.unregister(statSub);
			statSub = null;
		}
		if (gameStateSub != null)
		{
			eventBus.unregister(gameStateSub);
			gameStateSub = null;
		}
		if (navButton != null)
		{
			clientToolbar.removeNavigation(navButton);
			navButton = null;
		}
		if (panel != null)
		{
			panel.stopTimer();
			panel = null;
		}
		if (io != null)
		{
			io.shutdown();
			try
			{
				if (!io.awaitTermination(1, TimeUnit.SECONDS))
				{
					io.shutdownNow();
				}
			}
			catch (InterruptedException e)
			{
				Thread.currentThread().interrupt();
				io.shutdownNow();
			}
			io = null;
		}
		logic = null;
		store = null;
		System.out.println("CrabTracker: stopped");
	}

	// ------------------------------------------------------------------ events

	private void onItemContainerChanged(ItemContainerChanged event)
	{
		CrabTrackerLogic current = logic;
		if (current == null || event.getContainerId() != InventoryID.INVENTORY.getId())
		{
			return;
		}
		int[] counts = countCrabs(event.getItemContainer());
		List<CrabSpecies> caught = current.onInventoryChanged(counts[0], counts[1], counts[2]);
		if (caught.isEmpty())
		{
			return;
		}
		saveLifetimeAsync();
		for (CrabSpecies species : caught)
		{
			System.out.println("CrabTracker: caught " + species.displayName()
				+ " (+" + species.xpPerCatch() + " XP), session total=" + current.sessionTotal());
		}
		refreshAsync();
	}

	private void onStatChanged(StatChanged event)
	{
		CrabTrackerLogic current = logic;
		if (current == null || event.getSkill() != Skill.HUNTER)
		{
			return;
		}
		current.updateHunter(event.getXp(), event.getLevel());
		refreshAsync();
	}

	private void onGameStateChanged(GameState state)
	{
		CrabTrackerLogic current = logic;
		if (current == null)
		{
			return;
		}
		if (state == GameState.LOGGED_IN)
		{
			clientThread.invokeLater(this::syncState);
		}
		else if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING || state == GameState.CONNECTION_LOST)
		{
			current.setLoggedIn(false);
			refreshAsync();
		}
	}

	/** Runs on the client thread. Loads Hunter stats and the inventory baseline after login. */
	private void syncState()
	{
		CrabTrackerLogic current = logic;
		if (current == null)
		{
			return;
		}
		if (client.getGameState() == GameState.LOGGED_IN)
		{
			current.setLoggedIn(true);
			current.updateHunter(client.getSkillExperience(Skill.HUNTER), client.getRealSkillLevel(Skill.HUNTER));
			int[] counts = countCrabs(client.getItemContainer(InventoryID.INVENTORY));
			current.setInventoryBaseline(counts[0], counts[1], counts[2]);
		}
		else
		{
			current.setLoggedIn(false);
		}
		refreshAsync();
	}

	// ------------------------------------------------------------------ helpers

	private static int[] countCrabs(ItemContainer container)
	{
		int[] counts = new int[CrabSpecies.values().length];
		if (container == null)
		{
			return counts;
		}
		Item[] items = container.getItems();
		if (items == null)
		{
			return counts;
		}
		for (Item item : items)
		{
			if (item == null)
			{
				continue;
			}
			CrabSpecies species = CrabSpecies.fromItemId(item.getId());
			if (species != null)
			{
				counts[species.ordinal()] += Math.max(0, item.getQuantity());
			}
		}
		return counts;
	}

	private void resetLifetime()
	{
		CrabTrackerLogic current = logic;
		if (current == null)
		{
			return;
		}
		current.resetLifetime();
		saveLifetimeAsync();
		refreshAsync();
	}

	private void saveLifetimeAsync()
	{
		CrabTrackerLogic current = logic;
		ExecutorService executor = io;
		CrabTrackerStore currentStore = store;
		if (current == null || executor == null || currentStore == null)
		{
			return;
		}
		if (executor.isShutdown())
		{
			return;
		}
		EnumMap<CrabSpecies, Long> snapshot = current.lifetimeSnapshot();
		try
		{
			executor.execute(() -> currentStore.save(snapshot));
		}
		catch (RejectedExecutionException ignored)
		{
			// Plugin is shutting down; the previous save already contains everything before this catch.
		}
	}

	private void refreshAsync()
	{
		CrabTrackerPanel current = panel;
		if (current != null)
		{
			SwingUtilities.invokeLater(current::refresh);
		}
	}

	private static BufferedImage icon()
	{
		BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		try
		{
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setColor(new Color(0xFF981F));
			// Claws and legs around a rounded body.
			g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g.drawLine(4, 10, 1, 12);
			g.drawLine(5, 11, 3, 14);
			g.drawLine(12, 10, 15, 12);
			g.drawLine(11, 11, 13, 14);
			g.fillOval(1, 4, 4, 4);
			g.fillOval(11, 4, 4, 4);
			g.fillOval(3, 6, 10, 7);
			g.setColor(new Color(0xF1F3F4));
			g.fillOval(5, 4, 2, 2);
			g.fillOval(9, 4, 2, 2);
			g.setColor(new Color(0x1E1E1E));
			g.fillOval(6, 5, 1, 1);
			g.fillOval(10, 5, 1, 1);
		}
		finally
		{
			g.dispose();
		}
		return image;
	}
}
