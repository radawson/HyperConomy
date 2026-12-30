package org.clockworx.hyperconomy.currency;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Counts, withdraws, and deposits physical currency in a slot inventory.
 *
 * <p>Withdrawals take the smallest combination of coins that covers the price.
 * If that combination overpays, the wallet returns change using the configured
 * denominations. Deposits fill matching stacks first, then empty slots. Any
 * amount that still does not fit is reported as overflow so the caller can drop
 * it at the player's feet.
 */
public final class PhysicalWallet {

	private PhysicalWallet() {
	}

	/**
	 * Sums the currency value of every slot.
	 *
	 * @param slots inventory slots
	 * @return total currency value
	 */
	public static int countValue(CoinSlot[] slots) {
		int total = 0;
		if (slots == null) {
			return 0;
		}
		for (CoinSlot slot : slots) {
			if (slot != null) {
				total += slot.getValue();
			}
		}
		return total;
	}

	/**
	 * Withdraws {@code amount} currency from the inventory, making change when
	 * the removed coins are worth more than the price.
	 *
	 * @param slots inventory slots, mutated on success
	 * @param amount value to withdraw
	 * @param denominations available denominations, any order
	 * @param maxStackSize maximum items per currency stack
	 * @return success, or failure if the inventory cannot pay the exact amount
	 */
	public static WalletResult withdraw(CoinSlot[] slots, int amount, int[] denominations, int maxStackSize) {
		if (amount < 0) {
			return WalletResult.failure(amount, "Cannot withdraw a negative amount");
		}
		if (amount == 0) {
			return WalletResult.success(0, 0, 0);
		}
		if (slots == null) {
			return WalletResult.failure(amount, "No inventory");
		}
		int available = countValue(slots);
		if (available < amount) {
			return WalletResult.failure(amount, "Insufficient coins");
		}

		int[] denoms = normalizeDenominations(denominations);
		CoinSlot[] working = copySlots(slots);
		int remaining = amount;
		int removedValue = 0;

		// First take coins that do not exceed the remaining price, largest first.
		removedValue += takeCoins(working, remaining, true, maxStackSize);
		remaining = amount - removedValue;

		// If the price is still unpaid, break a larger coin and make change.
		if (remaining > 0) {
			int broken = takeCoins(working, remaining, false, maxStackSize);
			removedValue += broken;
			remaining = amount - removedValue;
		}

		if (removedValue < amount) {
			return WalletResult.failure(amount, "Insufficient coins");
		}

		int change = removedValue - amount;
		if (change > 0) {
			WalletResult changeResult = deposit(working, change, denoms, maxStackSize);
			if (!changeResult.isSuccess() || changeResult.getOverflow() > 0) {
				return WalletResult.failure(amount, "Cannot make change");
			}
		}

		System.arraycopy(working, 0, slots, 0, slots.length);
		return WalletResult.success(amount, amount, 0);
	}

	/**
	 * Deposits {@code amount} currency into the inventory.
	 *
	 * <p>The operation always succeeds. Coins that do not fit are returned as
	 * overflow rather than refused, matching the configured drop-at-feet policy.
	 *
	 * @param slots inventory slots, mutated to hold the deposited coins that fit
	 * @param amount value to deposit
	 * @param denominations available denominations, any order
	 * @param maxStackSize maximum items per currency stack
	 * @return success with overflow for any coins that did not fit
	 */
	public static WalletResult deposit(CoinSlot[] slots, int amount, int[] denominations, int maxStackSize) {
		if (amount < 0) {
			return WalletResult.failure(amount, "Cannot deposit a negative amount");
		}
		if (amount == 0) {
			return WalletResult.success(0, 0, 0);
		}
		if (slots == null) {
			return WalletResult.failure(amount, "No inventory");
		}

		int[] denoms = normalizeDenominations(denominations);
		int remaining = amount;
		int deposited = 0;

		for (int denomination : denoms) {
			if (remaining < denomination) {
				continue;
			}
			int coinsNeeded = remaining / denomination;
			int placed = placeCoins(slots, coinsNeeded, denomination, maxStackSize);
			deposited += placed * denomination;
			remaining -= placed * denomination;
		}

		int overflow = remaining;
		return WalletResult.success(amount, deposited, overflow);
	}

	/**
	 * Removes every currency item from the inventory.
	 *
	 * @param slots inventory slots
	 * @param maxStackSize stack size used for emptied slots
	 * @return value removed
	 */
	public static int clearCurrency(CoinSlot[] slots, int maxStackSize) {
		int removed = 0;
		if (slots == null) {
			return 0;
		}
		for (int i = 0; i < slots.length; i++) {
			CoinSlot slot = slots[i];
			if (slot != null && slot.isCurrency()) {
				removed += slot.getValue();
				slots[i] = CoinSlot.empty(maxStackSize);
			}
		}
		return removed;
	}

	/**
	 * Removes currency from {@code slots} toward {@code remaining}.
	 *
	 * @param slots working inventory
	 * @param remaining unpaid amount
	 * @param exactOnly if true, skip coins larger than the remaining amount
	 * @param maxStackSize stack size for emptied slots
	 * @return value removed
	 */
	private static int takeCoins(CoinSlot[] slots, int remaining, boolean exactOnly, int maxStackSize) {
		int removedValue = 0;
		List<Integer> order = currencySlotOrder(slots);
		for (int slotIndex : order) {
			if (remaining <= 0) {
				break;
			}
			CoinSlot slot = slots[slotIndex];
			int unitValue = slot.getUnitValue();
			if (exactOnly && unitValue > remaining) {
				continue;
			}
			int count = slot.getCount();
			int take = 0;
			while (take < count && remaining > 0) {
				if (exactOnly && unitValue > remaining) {
					break;
				}
				take++;
				remaining -= unitValue;
				removedValue += unitValue;
				if (!exactOnly) {
					// Breaking one larger coin is enough; change is returned later.
					break;
				}
			}
			int leftover = count - take;
			if (take <= 0) {
				continue;
			}
			if (leftover <= 0) {
				slots[slotIndex] = CoinSlot.empty(maxStackSize);
			} else {
				slots[slotIndex] = CoinSlot.currency(leftover, unitValue, slot.getMaxStackSize());
			}
			if (!exactOnly && removedValue > 0) {
				break;
			}
		}
		return removedValue;
	}

	private static int placeCoins(CoinSlot[] slots, int coinsNeeded, int denomination, int maxStackSize) {
		int placed = 0;
		for (int i = 0; i < slots.length && placed < coinsNeeded; i++) {
			CoinSlot slot = slots[i] == null ? CoinSlot.empty(maxStackSize) : slots[i];
			int space = slot.freeCurrencySpace(denomination, maxStackSize);
			if (space <= 0) {
				continue;
			}
			int add = Math.min(space, coinsNeeded - placed);
			int newCount = (slot.isCurrency() ? slot.getCount() : 0) + add;
			int stackLimit = slot.isCurrency() ? slot.getMaxStackSize() : maxStackSize;
			slots[i] = CoinSlot.currency(newCount, denomination, stackLimit);
			placed += add;
		}
		return placed;
	}

	private static List<Integer> currencySlotOrder(CoinSlot[] slots) {
		List<Integer> indexes = new ArrayList<Integer>();
		for (int i = 0; i < slots.length; i++) {
			if (slots[i] != null && slots[i].isCurrency() && slots[i].getCount() > 0) {
				indexes.add(i);
			}
		}
		indexes.sort(Comparator.comparingInt((Integer index) -> slots[index].getUnitValue()).reversed());
		return indexes;
	}

	private static int[] normalizeDenominations(int[] denominations) {
		if (denominations == null || denominations.length == 0) {
			return new int[] {1};
		}
		int[] copy = Arrays.copyOf(denominations, denominations.length);
		Arrays.sort(copy);
		int[] descending = new int[copy.length];
		for (int i = 0; i < copy.length; i++) {
			descending[i] = copy[copy.length - 1 - i];
		}
		return descending;
	}

	private static CoinSlot[] copySlots(CoinSlot[] slots) {
		CoinSlot[] copy = new CoinSlot[slots.length];
		System.arraycopy(slots, 0, copy, 0, slots.length);
		return copy;
	}
}
