package org.clockworx.hyperconomy.currency;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.clockworx.hyperconomy.HyperConomy;
import org.clockworx.hyperconomy.currency.CityBankLedger.CityBankBalance;
import org.clockworx.hyperconomy.util.TableNames;

import regalowl.simpledatalib.sql.QueryResult;

/**
 * Loads and stores per-player, per-economy bank balances.
 *
 * <p>Rows live in {@code city_banks} with the configured {@code sql.table-prefix}.
 * A balance in one economy is never treated as funds in another economy.
 */
public class CityBankManager {

	private final HyperConomy hc;
	private final CityBankLedger ledger = new CityBankLedger();

	public CityBankManager(HyperConomy hc) {
		this.hc = hc;
	}

	/**
	 * Loads every city-bank row from the database.
	 */
	public void load() {
		ledger.replaceAll(null);
		try {
			QueryResult result = hc.getSQLRead().select("SELECT PLAYER, ECONOMY, BALANCE FROM " + TableNames.table("city_banks"));
			List<CityBankBalance> rows = new ArrayList<CityBankBalance>();
			while (result.next()) {
				rows.add(new CityBankBalance(result.getString("PLAYER"), result.getString("ECONOMY"), result.getDouble("BALANCE")));
			}
			result.close();
			ledger.replaceAll(rows);
		} catch (Exception e) {
			hc.gSDL().getErrorWriter().writeError(e);
		}
	}

	public double getBalance(String player, String economy) {
		return ledger.getBalance(player, economy);
	}

	public boolean hasBalance(String player, String economy, double amount) {
		return ledger.hasBalance(player, economy, amount);
	}

	public double deposit(String player, String economy, double amount) {
		double balance = ledger.deposit(player, economy, amount);
		save(player, economy, balance);
		return balance;
	}

	public boolean withdraw(String player, String economy, double amount) {
		if (!ledger.withdraw(player, economy, amount)) {
			return false;
		}
		save(player, economy, ledger.getBalance(player, economy));
		return true;
	}

	public double setBalance(String player, String economy, double balance) {
		double stored = ledger.setBalance(player, economy, balance);
		save(player, economy, stored);
		return stored;
	}

	public List<CityBankBalance> listBalances() {
		return ledger.listBalances();
	}

	public List<CityBankBalance> listBalances(String player) {
		return ledger.listBalances(player);
	}

	public CityBankLedger getLedger() {
		return ledger;
	}

	private void save(String player, String economy, double balance) {
		if (player == null || economy == null) {
			return;
		}
		String table = TableNames.table("city_banks");
		String playerKey = player.toLowerCase();
		String economyKey = economy.toLowerCase();
		try {
			QueryResult existing = hc.getSQLRead().select("SELECT PLAYER FROM " + table
					+ " WHERE PLAYER = '" + escape(playerKey) + "' AND ECONOMY = '" + escape(economyKey) + "'");
			boolean found = existing.next();
			existing.close();
			if (found) {
				HashMap<String, String> conditions = new HashMap<String, String>();
				HashMap<String, String> values = new HashMap<String, String>();
				conditions.put("PLAYER", playerKey);
				conditions.put("ECONOMY", economyKey);
				values.put("BALANCE", balance + "");
				hc.getSQLWrite().performUpdate(table, values, conditions);
			} else {
				HashMap<String, String> values = new HashMap<String, String>();
				values.put("PLAYER", playerKey);
				values.put("ECONOMY", economyKey);
				values.put("BALANCE", balance + "");
				hc.getSQLWrite().performInsert(table, values);
			}
		} catch (Exception e) {
			hc.gSDL().getErrorWriter().writeError(e);
		}
	}

	private static String escape(String value) {
		return value.replace("'", "''");
	}
}
