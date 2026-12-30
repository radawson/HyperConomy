package org.clockworx.hyperconomy.currency;

/**
 * Thread-local city/economy for the transaction currently being processed.
 *
 * <p>Purchases draw from the bank of this economy only. When no transaction is
 * active, callers fall back to the shop the player is standing in, then the
 * player's current HyperConomy economy.
 */
public final class PaymentContext {

	private static final ThreadLocal<String> ECONOMY = new ThreadLocal<String>();

	private PaymentContext() {
	}

	/**
	 * Sets the economy for the current thread.
	 *
	 * @param economy economy/city name
	 */
	public static void setEconomy(String economy) {
		ECONOMY.set(economy);
	}

	/**
	 * @return the economy for the current transaction, or {@code null}
	 */
	public static String getEconomy() {
		return ECONOMY.get();
	}

	/**
	 * Clears the economy for the current thread.
	 */
	public static void clear() {
		ECONOMY.remove();
	}
}
