package org.clockworx.hyperconomy.currency;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Purchase routing between the universal wallet and one city's bank.
 */
public class PaymentSplitTest {

	@Test
	public void inventoryThenBankSpendsWalletFirst() {
		PaymentSplit split = PaymentSplit.forPurchase(10, 4, 20, true);
		assertTrue(split.isAffordable());
		assertEquals(4, split.getFromWallet());
		assertEquals(6, split.getFromBank());
	}

	@Test
	public void bankThenInventorySpendsCityBankFirst() {
		PaymentSplit split = PaymentSplit.forPurchase(10, 20, 4, false);
		assertTrue(split.isAffordable());
		assertEquals(6, split.getFromWallet());
		assertEquals(4, split.getFromBank());
	}

	@Test
	public void otherCityFundsAreNotIncluded() {
		PaymentSplit split = PaymentSplit.forPurchase(10, 3, 2, true);
		assertFalse(split.isAffordable());
	}
}
