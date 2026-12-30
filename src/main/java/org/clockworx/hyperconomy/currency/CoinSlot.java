package org.clockworx.hyperconomy.currency;

/**
 * One inventory slot as seen by the physical-currency wallet.
 *
 * <p>The wallet logic is independent of Bukkit so coin counting, change-making,
 * withdrawal, deposit, and full-inventory behaviour can be unit tested.
 */
public final class CoinSlot {

	private final boolean empty;
	private final boolean currency;
	private final int count;
	private final int unitValue;
	private final int maxStackSize;

	private CoinSlot(boolean empty, boolean currency, int count, int unitValue, int maxStackSize) {
		this.empty = empty;
		this.currency = currency;
		this.count = count;
		this.unitValue = unitValue;
		this.maxStackSize = maxStackSize;
	}

	/**
	 * Creates an empty slot that can receive currency.
	 *
	 * @param maxStackSize maximum items that fit in a currency stack
	 * @return an empty slot
	 */
	public static CoinSlot empty(int maxStackSize) {
		return new CoinSlot(true, false, 0, 0, maxStackSize);
	}

	/**
	 * Creates a slot holding non-currency items.
	 *
	 * @return an occupied non-currency slot
	 */
	public static CoinSlot occupied() {
		return new CoinSlot(false, false, 0, 0, 0);
	}

	/**
	 * Creates a slot holding currency items of one denomination.
	 *
	 * @param count number of items in the stack
	 * @param unitValue value of one item
	 * @param maxStackSize maximum items that fit in the stack
	 * @return a currency slot
	 */
	public static CoinSlot currency(int count, int unitValue, int maxStackSize) {
		if (count <= 0) {
			return empty(maxStackSize);
		}
		return new CoinSlot(false, true, count, unitValue, maxStackSize);
	}

	public boolean isEmpty() {
		return empty;
	}

	public boolean isCurrency() {
		return currency;
	}

	public int getCount() {
		return count;
	}

	public int getUnitValue() {
		return unitValue;
	}

	public int getMaxStackSize() {
		return maxStackSize;
	}

	/**
	 * Returns the total currency value stored in this slot.
	 *
	 * @return {@code count * unitValue} for currency slots, otherwise {@code 0}
	 */
	public int getValue() {
		if (!currency) {
			return 0;
		}
		return count * unitValue;
	}

	/**
	 * Returns how many more currency items of the given denomination can fit.
	 *
	 * @param denomination unit value being deposited
	 * @param stackLimit maximum stack size for that denomination
	 * @return free item capacity in this slot
	 */
	public int freeCurrencySpace(int denomination, int stackLimit) {
		if (empty) {
			return stackLimit;
		}
		if (currency && unitValue == denomination) {
			return Math.max(0, maxStackSize - count);
		}
		return 0;
	}
}
