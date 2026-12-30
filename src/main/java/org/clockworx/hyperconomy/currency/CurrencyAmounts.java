package org.clockworx.hyperconomy.currency;

/**
 * Converts HyperConomy's decimal prices into whole physical-currency units.
 *
 * <p>Coin of the Realm coins and the generic item provider are discrete items,
 * so fractional prices are rounded to the nearest whole coin. A positive price
 * that would otherwise round to zero is charged as one coin.
 */
public final class CurrencyAmounts {

	private CurrencyAmounts() {
	}

	/**
	 * Converts a HyperConomy money amount into whole coins.
	 *
	 * @param amount decimal price or payment
	 * @return whole coin amount, never negative
	 */
	public static int toWholeCoins(double amount) {
		if (amount <= 0) {
			return 0;
		}
		long rounded = Math.round(amount);
		if (rounded <= 0) {
			return 1;
		}
		if (rounded > Integer.MAX_VALUE) {
			return Integer.MAX_VALUE;
		}
		return (int) rounded;
	}
}
