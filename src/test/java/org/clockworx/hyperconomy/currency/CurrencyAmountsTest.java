package org.clockworx.hyperconomy.currency;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Whole-coin rounding for discrete item currency.
 */
public class CurrencyAmountsTest {

	@Test
	public void roundsToNearestWholeCoin() {
		assertEquals(0, CurrencyAmounts.toWholeCoins(0));
		assertEquals(1, CurrencyAmounts.toWholeCoins(0.4));
		assertEquals(10, CurrencyAmounts.toWholeCoins(10.4));
		assertEquals(11, CurrencyAmounts.toWholeCoins(10.5));
	}

	@Test
	public void roundsToAMultipleOfItemValue() {
		assertEquals(5, CurrencyAmounts.toWholeCoins(0.4, 5));
		assertEquals(5, CurrencyAmounts.toWholeCoins(7, 5));
		assertEquals(10, CurrencyAmounts.toWholeCoins(8, 5));
	}
}
