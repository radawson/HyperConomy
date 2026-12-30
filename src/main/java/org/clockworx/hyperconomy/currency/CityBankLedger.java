package org.clockworx.hyperconomy.currency;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory ledger of per-player, per-economy bank balances.
 *
 * <p>Balances in one economy are never readable or spendable as another
 * economy's funds. Persistence is handled by {@link CityBankManager}.
 */
public class CityBankLedger {

	private final ConcurrentHashMap<String, Double> balances = new ConcurrentHashMap<String, Double>();

	/**
	 * Returns the stored balance for a player in one economy.
	 *
	 * @param player player name
	 * @param economy economy/city name
	 * @return the balance, or {@code 0} if none is stored
	 */
	public double getBalance(String player, String economy) {
		Double value = balances.get(key(player, economy));
		return value == null ? 0.0 : value;
	}

	/**
	 * Sets the stored balance for a player in one economy.
	 *
	 * @param player player name
	 * @param economy economy/city name
	 * @param balance new balance, floored at 0
	 * @return the stored balance
	 */
	public double setBalance(String player, String economy, double balance) {
		double stored = Math.max(0.0, balance);
		balances.put(key(player, economy), stored);
		return stored;
	}

	/**
	 * Adds to a city bank balance.
	 *
	 * @param player player name
	 * @param economy economy/city name
	 * @param amount amount to add
	 * @return the new balance
	 */
	public double deposit(String player, String economy, double amount) {
		if (amount <= 0) {
			return getBalance(player, economy);
		}
		return setBalance(player, economy, getBalance(player, economy) + amount);
	}

	/**
	 * Subtracts from a city bank balance if funds are available.
	 *
	 * @param player player name
	 * @param economy economy/city name
	 * @param amount amount to subtract
	 * @return {@code true} if the withdrawal succeeded
	 */
	public boolean withdraw(String player, String economy, double amount) {
		if (amount <= 0) {
			return true;
		}
		double current = getBalance(player, economy);
		if (current + 1.0e-9 < amount) {
			return false;
		}
		setBalance(player, economy, current - amount);
		return true;
	}

	/**
	 * Returns whether the city bank can cover {@code amount}.
	 *
	 * @param player player name
	 * @param economy economy/city name
	 * @param amount requested amount
	 * @return {@code true} if the balance is at least {@code amount}
	 */
	public boolean hasBalance(String player, String economy, double amount) {
		return getBalance(player, economy) + 1.0e-9 >= amount;
	}

	/**
	 * Lists every stored city-bank row.
	 *
	 * @return immutable snapshot of balances
	 */
	public List<CityBankBalance> listBalances() {
		List<CityBankBalance> rows = new ArrayList<CityBankBalance>();
		for (Map.Entry<String, Double> entry : balances.entrySet()) {
			String[] parts = entry.getKey().split("\n", 2);
			rows.add(new CityBankBalance(parts[0], parts[1], entry.getValue()));
		}
		Collections.sort(rows);
		return rows;
	}

	/**
	 * Lists city-bank balances for one player.
	 *
	 * @param player player name
	 * @return balances for that player
	 */
	public List<CityBankBalance> listBalances(String player) {
		String prefix = normalize(player) + "\n";
		List<CityBankBalance> rows = new ArrayList<CityBankBalance>();
		for (Map.Entry<String, Double> entry : balances.entrySet()) {
			if (entry.getKey().startsWith(prefix)) {
				String economy = entry.getKey().substring(prefix.length());
				rows.add(new CityBankBalance(normalize(player), economy, entry.getValue()));
			}
		}
		Collections.sort(rows);
		return rows;
	}

	/**
	 * Replaces the ledger contents. Used when loading from the database.
	 *
	 * @param rows stored balances
	 */
	public void replaceAll(List<CityBankBalance> rows) {
		balances.clear();
		if (rows == null) {
			return;
		}
		for (CityBankBalance row : rows) {
			setBalance(row.getPlayer(), row.getEconomy(), row.getBalance());
		}
	}

	private static String key(String player, String economy) {
		return normalize(player) + "\n" + normalize(economy);
	}

	private static String normalize(String value) {
		return value == null ? "" : value.toLowerCase(Locale.ROOT);
	}

	/**
	 * One stored city-bank balance.
	 */
	public static final class CityBankBalance implements Comparable<CityBankBalance> {
		private final String player;
		private final String economy;
		private final double balance;

		public CityBankBalance(String player, String economy, double balance) {
			this.player = player;
			this.economy = economy;
			this.balance = balance;
		}

		public String getPlayer() {
			return player;
		}

		public String getEconomy() {
			return economy;
		}

		public double getBalance() {
			return balance;
		}

		@Override
		public int compareTo(CityBankBalance other) {
			int playerCompare = player.compareTo(other.player);
			if (playerCompare != 0) {
				return playerCompare;
			}
			return economy.compareTo(other.economy);
		}
	}
}
