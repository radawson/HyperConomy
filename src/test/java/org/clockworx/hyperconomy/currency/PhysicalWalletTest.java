package org.clockworx.hyperconomy.currency;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for physical-currency counting, change-making, withdrawal,
 * deposit, and full-inventory overflow.
 */
public class PhysicalWalletTest {

	@Test
	public void countsCurrencyAndIgnoresOtherItems() {
		CoinSlot[] slots = new CoinSlot[] {
			CoinSlot.currency(10, 1, 64),
			CoinSlot.occupied(),
			CoinSlot.empty(64),
			CoinSlot.currency(4, 1, 64)
		};
		assertEquals(14, PhysicalWallet.countValue(slots));
	}

	@Test
	public void withdrawsExactCoins() {
		CoinSlot[] slots = new CoinSlot[] {
			CoinSlot.currency(10, 1, 64),
			CoinSlot.empty(64)
		};
		WalletResult result = PhysicalWallet.withdraw(slots, 7, new int[] {1}, 64);
		assertTrue(result.isSuccess());
		assertEquals(3, PhysicalWallet.countValue(slots));
	}

	@Test
	public void withdrawMakesChangeWhenALargerCoinIsBroken() {
		CoinSlot[] slots = new CoinSlot[] {
			CoinSlot.currency(1, 5, 64),
			CoinSlot.empty(64)
		};
		WalletResult result = PhysicalWallet.withdraw(slots, 3, new int[] {1, 5}, 64);
		assertTrue(result.isSuccess());
		assertEquals(2, PhysicalWallet.countValue(slots));
	}

	@Test
	public void withdrawFailsWhenTheWalletCannotPay() {
		CoinSlot[] slots = new CoinSlot[] {
			CoinSlot.currency(2, 1, 64)
		};
		WalletResult result = PhysicalWallet.withdraw(slots, 5, new int[] {1}, 64);
		assertFalse(result.isSuccess());
		assertEquals(2, PhysicalWallet.countValue(slots));
	}

	@Test
	public void depositFillsExistingStacksThenEmptySlots() {
		CoinSlot[] slots = new CoinSlot[] {
			CoinSlot.currency(60, 1, 64),
			CoinSlot.empty(64)
		};
		WalletResult result = PhysicalWallet.deposit(slots, 10, new int[] {1}, 64);
		assertTrue(result.isSuccess());
		assertEquals(0, result.getOverflow());
		assertEquals(70, PhysicalWallet.countValue(slots));
		assertEquals(64, slots[0].getCount());
		assertEquals(6, slots[1].getCount());
	}

	@Test
	public void depositReportsOverflowWhenInventoryIsFull() {
		CoinSlot[] slots = new CoinSlot[] {
			CoinSlot.currency(64, 1, 64),
			CoinSlot.occupied()
		};
		WalletResult result = PhysicalWallet.deposit(slots, 5, new int[] {1}, 64);
		assertTrue(result.isSuccess());
		assertEquals(5, result.getOverflow());
		assertEquals(64, PhysicalWallet.countValue(slots));
	}
}
