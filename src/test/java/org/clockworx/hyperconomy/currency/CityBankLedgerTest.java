package org.clockworx.hyperconomy.currency;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Per-player, per-economy bank isolation.
 */
public class CityBankLedgerTest {

	@Test
	public void balancesAreIsolatedByEconomy() {
		CityBankLedger ledger = new CityBankLedger();
		ledger.deposit("Alex", "Westeros", 50);
		ledger.deposit("Alex", "Saxony", 12);

		assertEquals(50, ledger.getBalance("Alex", "Westeros"));
		assertEquals(12, ledger.getBalance("alex", "saxony"));
		assertEquals(0, ledger.getBalance("Alex", "Eastport"));
		assertTrue(ledger.withdraw("Alex", "Westeros", 20));
		assertEquals(30, ledger.getBalance("Alex", "Westeros"));
		assertEquals(12, ledger.getBalance("Alex", "Saxony"));
		assertFalse(ledger.withdraw("Alex", "Eastport", 1));
	}

	@Test
	public void listBalancesReturnsOnlyThatPlayer() {
		CityBankLedger ledger = new CityBankLedger();
		ledger.deposit("Alex", "Westeros", 5);
		ledger.deposit("Sam", "Westeros", 9);
		assertEquals(1, ledger.listBalances("Alex").size());
		assertEquals("westeros", ledger.listBalances("Alex").get(0).getEconomy());
	}
}
