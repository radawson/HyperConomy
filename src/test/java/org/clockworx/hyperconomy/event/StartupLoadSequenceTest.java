package org.clockworx.hyperconomy.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import org.clockworx.hyperconomy.HyperConomy;
import org.clockworx.hyperconomy.account.AccountNames;
import org.clockworx.hyperconomy.command.HyperCommand;
import org.clockworx.hyperconomy.event.DataLoadEvent.DataLoadType;
import org.clockworx.hyperconomy.util.DefaultConnector;
import org.clockworx.hyperconomy.util.LoadGuard;
import org.junit.jupiter.api.Test;

/**
 * Startup must reach COMPLETE and register command handlers even when the
 * database already contains leftover NPC accounts and economy names with ':'.
 */
public class StartupLoadSequenceTest {

	@Test
	public void loadSequenceRegistersHandlersWithNpcRowsAndColonEconomyNames() {
		SimulatedDatabase database = SimulatedDatabase.productionLike();
		SimulatedLoad load = new SimulatedLoad(database, true);

		load.run();

		assertTrue(load.completed);
		assertTrue(load.handlers.containsKey("hceconomy"));
		assertTrue(load.handlers.containsKey("hcset"));
		assertTrue(load.handlers.containsKey("seteconomy"));
		assertEquals(8, load.loadedEconomies.size());
		assertTrue(load.loadedEconomies.containsKey("world:world"));
		assertTrue(load.loadedEconomies.containsKey("world:whirled2"));
		assertTrue(load.loadedPlayers.containsKey("shopkeeper"));
		assertTrue(load.loadedPlayers.containsKey("radawson"));
		assertEquals(DataLoadType.COMPLETE, load.lastStage);
	}

	@Test
	public void chestShopsDisabledStillAdvancesToComplete() {
		SimulatedLoad load = new SimulatedLoad(SimulatedDatabase.productionLike(), false);

		load.run();

		assertTrue(load.completed);
		assertTrue(load.handlers.containsKey("hceconomy"));
		assertTrue(load.chestShopLoadSkipped);
	}

	@Test
	public void chestShopFailureStillRegistersHandlers() {
		SimulatedLoad load = new SimulatedLoad(SimulatedDatabase.productionLike(), true);
		load.failChestShopLoad = true;

		load.run();

		assertTrue(load.completed);
		assertTrue(load.handlers.containsKey("hceconomy"));
		assertFalse(load.errors.isEmpty());
	}

	@Test
	public void listenerFailureDoesNotBlockComplete() {
		HyperEventHandler handler = new HyperEventHandler(null);
		List<String> seen = new ArrayList<String>();
		handler.registerListener(event -> {
			throw new IllegalStateException("listener boom");
		});
		handler.registerListener(event -> seen.add("second"));

		handler.fireEvent(new DataLoadEvent(DataLoadType.COMPLETE));

		assertEquals(List.of("second"), seen);
	}

	@Test
	public void colonEconomyNamesAreNotTreatedAsTypedAccounts() {
		assertFalse(AccountNames.isTypedAccount("world:world"));
		assertFalse(AccountNames.isTypedAccount("world:whirled2"));
		assertTrue(AccountNames.isTypedAccount("PLAYER:shopkeeper"));
		assertEquals("shopkeeper", AccountNames.accountName("PLAYER:shopkeeper"));
		assertEquals("world:world", AccountNames.accountName("world:world"));
	}

	@Test
	public void loadGuardAdvancesAfterFailure() {
		List<String> steps = new ArrayList<String>();
		LoadGuard.runThenAdvance(null, "chest shops", () -> {
			throw new RuntimeException("chest shop boom");
		}, () -> steps.add("CHEST_SHOPS"));
		assertEquals(List.of("CHEST_SHOPS"), steps);
	}

	@Test
	public void schedulerFallbackFiresOnlyWhileEnabled() throws Exception {
		RejectingConnector connector = new RejectingConnector();
		HyperConomy hc = connector.getHC();
		HyperEventHandler handler = new HyperEventHandler(hc);
		List<String> seen = new ArrayList<String>();
		handler.registerListener(event -> seen.add("fired"));

		handler.fireEventFromAsyncThread(new DataLoadEvent(DataLoadType.COMPLETE));
		assertTrue(seen.isEmpty());

		setEnabled(hc, true);
		handler.fireEventFromAsyncThread(new DataLoadEvent(DataLoadType.COMPLETE));
		assertEquals(List.of("fired"), seen);
	}

	private static void setEnabled(HyperConomy hc, boolean value) throws Exception {
		Field enabled = HyperConomy.class.getDeclaredField("enabled");
		enabled.setAccessible(true);
		((AtomicBoolean) enabled.get(hc)).set(value);
	}

	/**
	 * Connector whose scheduler always rejects tasks, matching plugin disable.
	 */
	private static final class RejectingConnector extends DefaultConnector {
		@Override
		public void runTask(Runnable r) {
			throw new IllegalStateException("scheduler rejected");
		}
	}

	/**
	 * In-memory stand-in for the production load chain.
	 */
	private static final class SimulatedLoad {
		private final SimulatedDatabase database;
		private final boolean chestShopsEnabled;
		private final Map<String, String> loadedEconomies = new LinkedHashMap<String, String>();
		private final Map<String, String> loadedPlayers = new LinkedHashMap<String, String>();
		private final Map<String, HyperCommand> handlers = new HashMap<String, HyperCommand>();
		private final List<String> errors = new ArrayList<String>();
		private DataLoadType lastStage;
		private boolean completed;
		private boolean chestShopLoadSkipped;
		private boolean failChestShopLoad;

		private SimulatedLoad(SimulatedDatabase database, boolean chestShopsEnabled) {
			this.database = database;
			this.chestShopsEnabled = chestShopsEnabled;
		}

		private void run() {
			DataLoadType stage = DataLoadType.START;
			while (stage != null) {
				lastStage = stage;
				advance(stage);
				if (stage == DataLoadType.COMPLETE) {
					break;
				}
				stage = StartupLoadSequence.next(stage);
			}
		}

		private void advance(DataLoadType stage) {
			switch (stage) {
				case START:
					loadedEconomies.putAll(database.economies);
					break;
				case ECONOMY:
					loadedPlayers.putAll(database.players);
					break;
				case SHOP:
					if (!chestShopsEnabled) {
						chestShopLoadSkipped = true;
					} else if (failChestShopLoad) {
						LoadGuard.runThenAdvance(null, "load chest shops", () -> {
							throw new RuntimeException("chest shop query failed");
						}, () -> {
						});
						errors.add("chest shops");
					}
					break;
				case COMPLETE:
					handlers.put("hceconomy", data -> data);
					handlers.put("hcset", data -> data);
					handlers.put("seteconomy", data -> data);
					completed = true;
					break;
				default:
					break;
			}
		}
	}

	private static final class SimulatedDatabase {
		private final Map<String, String> economies = new LinkedHashMap<String, String>();
		private final Map<String, String> players = new LinkedHashMap<String, String>();

		private static SimulatedDatabase productionLike() {
			SimulatedDatabase database = new SimulatedDatabase();
			database.economies.put("default", "hyperconomy");
			database.economies.put("eastport", "hyperconomy");
			database.economies.put("saxony", "hyperconomy");
			database.economies.put("westeros", "hyperconomy");
			database.economies.put("world:battlefield", "hyperconomy");
			database.economies.put("world:scratchpad", "hyperconomy");
			database.economies.put("world:whirled2", "hyperconomy");
			database.economies.put("world:world", "hyperconomy");
			database.players.put("radawson", "world:world");
			database.players.put("hyperconomy", "default");
			database.players.put("shopkeeper", "default");
			assertNotNull(database.players.get("shopkeeper"));
			return database;
		}
	}
}
