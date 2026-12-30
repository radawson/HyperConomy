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
		return toWholeCoins(amount, 1);
	}

	/**
	 * Converts a HyperConomy money amount into a payable currency value that is
	 * a multiple of {@code unitValue}.
	 *
	 * @param amount decimal price or payment
	 * @param unitValue value of one currency item
	 * @return payable value, never negative
	 */
	public static int toWholeCoins(double amount, int unitValue) {
		int unit = unitValue <= 0 ? 1 : unitValue;
		if (amount <= 0) {
			return 0;
		}
		long rounded = Math.round(amount / (double) unit) * (long) unit;
		if (rounded <= 0) {
			return unit;
		}
		if (rounded > Integer.MAX_VALUE) {
			return Integer.MAX_VALUE - (Integer.MAX_VALUE % unit);
		}
		return (int) rounded;
	}
}
