package org.clockworx.hyperconomy.currency;

/**
 * Outcome of a physical-currency wallet operation.
 */
public final class WalletResult {

	private final boolean success;
	private final int requested;
	private final int moved;
	private final int overflow;
	private final String message;

	private WalletResult(boolean success, int requested, int moved, int overflow, String message) {
		this.success = success;
		this.requested = requested;
		this.moved = moved;
		this.overflow = overflow;
		this.message = message;
	}

	/**
	 * Creates a successful result.
	 *
	 * @param requested amount requested
	 * @param moved amount placed in or removed from the inventory
	 * @param overflow amount that could not fit and must be dropped
	 * @return a successful result
	 */
	public static WalletResult success(int requested, int moved, int overflow) {
		return new WalletResult(true, requested, moved, overflow, "");
	}

	/**
	 * Creates a failed result. The inventory is left unchanged by the wallet.
	 *
	 * @param requested amount requested
	 * @param message reason the operation failed
	 * @return a failed result
	 */
	public static WalletResult failure(int requested, String message) {
		return new WalletResult(false, requested, 0, 0, message);
	}

	public boolean isSuccess() {
		return success;
	}

	public int getRequested() {
		return requested;
	}

	public int getMoved() {
		return moved;
	}

	public int getOverflow() {
		return overflow;
	}

	public String getMessage() {
		return message;
	}
}
