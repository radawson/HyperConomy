package org.clockworx.hyperconomy.account;

/**
 * Parses stored HyperConomy account keys.
 *
 * <p>Shop and chest-shop owners are stored as {@code PLAYER:name} or
 * {@code BANK:name}. Economy names such as {@code world:world} also contain a
 * colon, so a colon alone must not be treated as an account type prefix.
 */
public final class AccountNames {

	private AccountNames() {
	}

	/**
	 * @param value stored owner or account key
	 * @return {@code true} when {@code value} is {@code PLAYER:name} or {@code BANK:name}
	 */
	public static boolean isTypedAccount(String value) {
		if (value == null) {
			return false;
		}
		int colon = value.indexOf(':');
		if (colon <= 0 || colon == value.length() - 1) {
			return false;
		}
		String prefix = value.substring(0, colon);
		return prefix.equalsIgnoreCase("PLAYER") || prefix.equalsIgnoreCase("BANK");
	}

	/**
	 * @param value typed account key
	 * @return {@code PLAYER} or {@code BANK}, or {@code null} when {@code value} is not typed
	 */
	public static String typePrefix(String value) {
		if (!isTypedAccount(value)) {
			return null;
		}
		return value.substring(0, value.indexOf(':'));
	}

	/**
	 * @param value typed account key, or a raw player/bank name
	 * @return account name without the {@code PLAYER:}/{@code BANK:} prefix
	 */
	public static String accountName(String value) {
		if (value == null) {
			return null;
		}
		if (!isTypedAccount(value)) {
			return value;
		}
		return value.substring(value.indexOf(':') + 1);
	}

	/**
	 * @param value typed account key
	 * @return {@code true} when the prefix is {@code PLAYER}
	 */
	public static boolean isPlayerAccount(String value) {
		String prefix = typePrefix(value);
		return prefix != null && prefix.equalsIgnoreCase("PLAYER");
	}

	/**
	 * @param value typed account key
	 * @return {@code true} when the prefix is {@code BANK}
	 */
	public static boolean isBankAccount(String value) {
		String prefix = typePrefix(value);
		return prefix != null && prefix.equalsIgnoreCase("BANK");
	}
}
