package org.clockworx.hyperconomy.sql;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import regalowl.simpledatalib.SimpleDataLib;
import regalowl.simpledatalib.sql.QueryResult;
import regalowl.simpledatalib.sql.SQLManager;
import regalowl.simpledatalib.sql.SQLWrite;

/**
 * Reproduces HyperConomy's lost MySQL writes: overlapping economy-creation
 * {@code writeSync} sessions used to leave later stock and initiation updates
 * queued forever. After the SimpleDataLib fix, those updates persist and a
 * disable-style flush writes anything still pending.
 */
public class QueuedSqlWritePersistenceTest {

	@Test
	public void overlappingEconomyCreationDoesNotDropLaterStockUpdates() throws Exception {
		SimpleDataLib sdl = open("hc-queued-writes");
		SQLWrite sw = sdl.getSQLManager().getSQLWrite();
		createObjectsTable(sw);
		insertDefaultStone(sw);
		sw.flushPendingWrites();

		createEconomiesLikeStartup(sw);

		assertFalse(sw.writeSync());
		sw.addToQueue("UPDATE hyperconomy_objects SET STOCK='100', INITIATION='false' WHERE NAME='STONE' AND ECONOMY='westeros'");
		waitForColumn(sdl, "STOCK", "100.0", 2000L);
		assertEquals("false", readColumn(sdl, "INITIATION"));

		sdl.shutDown();
	}

	@Test
	public void disableFlushWritesPendingStockAndInitiationUpdates() throws Exception {
		SimpleDataLib sdl = open("hc-queued-writes-disable");
		SQLWrite sw = sdl.getSQLManager().getSQLWrite();
		createObjectsTable(sw);
		insertDefaultStone(sw);
		sw.flushPendingWrites();

		createEconomiesLikeStartup(sw);
		sw.addToQueue("UPDATE hyperconomy_objects SET STOCK='100', INITIATION='false' WHERE NAME='STONE' AND ECONOMY='westeros'");
		sw.flushPendingWrites();

		assertEquals("100.0", readColumn(sdl, "STOCK"));
		assertEquals("false", readColumn(sdl, "INITIATION"));
		assertEquals(0, sw.getPendingWriteCount());

		sdl.shutDown();

		SimpleDataLib reloaded = open("hc-queued-writes-disable");
		assertEquals("100.0", readColumn(reloaded, "STOCK"));
		assertEquals("false", readColumn(reloaded, "INITIATION"));
		reloaded.shutDown();
	}

	private static SimpleDataLib open(String name) {
		SimpleDataLib sdl = new SimpleDataLib(name);
		sdl.initialize();
		SQLManager sm = sdl.getSQLManager();
		sm.setWriteTaskInterval(50L);
		sm.createDatabase();
		return sdl;
	}

	private static void createObjectsTable(SQLWrite sw) {
		sw.writeSync(true);
		try {
			sw.addToQueue("CREATE TABLE IF NOT EXISTS hyperconomy_objects ("
					+ "NAME VARCHAR(255), ECONOMY VARCHAR(255), STOCK DOUBLE, INITIATION VARCHAR(16))");
			sw.writeSyncQueue();
		} finally {
			sw.writeSync(false);
		}
	}

	private static void insertDefaultStone(SQLWrite sw) {
		sw.addToQueue("INSERT INTO hyperconomy_objects (NAME, ECONOMY, STOCK, INITIATION) VALUES ('STONE', 'westeros', '0', 'true')");
	}

	private static void createEconomiesLikeStartup(SQLWrite sw) throws Exception {
		CountDownLatch start = new CountDownLatch(1);
		AtomicReference<Throwable> error = new AtomicReference<Throwable>();
		Thread world = economyCreateThread(sw, start, error, "DIRT", "world");
		Thread nether = economyCreateThread(sw, start, error, "COBBLESTONE", "world_nether");
		world.start();
		nether.start();
		start.countDown();
		world.join(10000L);
		nether.join(10000L);
		if (error.get() != null) {
			throw new RuntimeException(error.get());
		}
		assertFalse(world.isAlive());
		assertFalse(nether.isAlive());
	}

	private static Thread economyCreateThread(SQLWrite sw, CountDownLatch start,
			AtomicReference<Throwable> error, String objectName, String economy) {
		return new Thread(() -> {
			try {
				assertTrue(start.await(5, TimeUnit.SECONDS));
				sw.writeSync(true);
				try {
					sw.addToQueue("INSERT INTO hyperconomy_objects (NAME, ECONOMY, STOCK, INITIATION) VALUES ('"
							+ objectName + "', '" + economy + "', '0', 'true')");
					sw.writeSyncQueue();
				} finally {
					sw.writeSync(false);
				}
			} catch (Throwable t) {
				error.set(t);
			}
		}, "economy-builder-" + economy);
	}

	private static void waitForColumn(SimpleDataLib sdl, String column, String expected, long timeoutMs)
			throws InterruptedException {
		long deadline = System.currentTimeMillis() + timeoutMs;
		String value = readColumn(sdl, column);
		while (!expected.equals(value) && System.currentTimeMillis() < deadline) {
			Thread.sleep(50L);
			value = readColumn(sdl, column);
		}
		assertEquals(expected, value);
	}

	private static String readColumn(SimpleDataLib sdl, String column) {
		QueryResult qr = sdl.getSQLManager().getSQLRead()
				.select("SELECT " + column + " FROM hyperconomy_objects WHERE NAME='STONE' AND ECONOMY='westeros'");
		assertTrue(qr.next());
		return qr.getString(column);
	}
}
