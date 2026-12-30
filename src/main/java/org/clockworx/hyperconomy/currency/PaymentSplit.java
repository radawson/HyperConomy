package org.clockworx.hyperconomy.currency;

/**
 * Splits a payment between a player's universal wallet (inventory coins or
 * account balance) and one city's bank account.
 *
 * <p>A bank balance from another city is never included.
 */
public final class PaymentSplit {

	private final boolean affordable;
	private final double fromWallet;
	private final double fromBank;

	private PaymentSplit(boolean affordable, double fromWallet, double fromBank) {
		this.affordable = affordable;
		this.fromWallet = fromWallet;
		this.fromBank = fromBank;
	}

	/**
	 * Computes how a purchase should be funded.
	 *
	 * @param amount total price including tax
	 * @param walletAvailable inventory coins or wallet balance
	 * @param cityBankAvailable balance of the current city's bank only
	 * @param inventoryFirst {@code true} to spend wallet funds before the city bank
	 * @return the split, marked unaffordable if the two sources together cannot pay
	 */
	public static PaymentSplit forPurchase(double amount, double walletAvailable, double cityBankAvailable, boolean inventoryFirst) {
		if (amount <= 0) {
			return new PaymentSplit(true, 0, 0);
		}
		double wallet = Math.max(0, walletAvailable);
		double bank = Math.max(0, cityBankAvailable);
		if (wallet + bank + 1.0e-9 < amount) {
			return new PaymentSplit(false, 0, 0);
		}
		if (inventoryFirst) {
			double fromWallet = Math.min(wallet, amount);
			return new PaymentSplit(true, fromWallet, amount - fromWallet);
		}
		double fromBank = Math.min(bank, amount);
		return new PaymentSplit(true, amount - fromBank, fromBank);
	}

	public boolean isAffordable() {
		return affordable;
	}

	public double getFromWallet() {
		return fromWallet;
	}

	public double getFromBank() {
		return fromBank;
	}
}
