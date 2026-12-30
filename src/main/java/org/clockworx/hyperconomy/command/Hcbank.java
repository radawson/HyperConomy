package org.clockworx.hyperconomy.command;



import java.util.ArrayList;




import org.clockworx.hyperconomy.HyperConomy;
import org.clockworx.hyperconomy.HyperEconomy;
import org.clockworx.hyperconomy.account.HyperBank;
import org.clockworx.hyperconomy.account.HyperBankManager;
import org.clockworx.hyperconomy.account.HyperPlayer;
import org.clockworx.hyperconomy.shop.Shop;



public class Hcbank extends BaseCommand implements HyperCommand {
	
	public Hcbank(HyperConomy hc) {
		super(hc, true);
	}

	@Override
	public CommandData onCommand(CommandData data) {
		if (!validate(data)) return data;
		HyperBankManager hbm = dm.getHyperBankManager();
		if (args.length == 0) {
			data.addResponse(L.get("HCBANK_HELP"));
			return data;
		}
		if (handleCityBankCommand(data)) {
			return data;
		}
		if (args[0].equalsIgnoreCase("create") || args[0].equalsIgnoreCase("c")) {
			if (args.length != 2) {
				data.addResponse(L.get("HCBANK_CREATE_HELP"));
				return data;
			}
			String bankName = args[1].replaceAll("[^A-Za-z0-9 ]", "");
			if (hbm.hasBank(bankName)) {
				data.addResponse(L.get("BANK_ALREADY_EXISTS"));
				return data;
			}
			if (hc.getDataManager().accountExists(bankName)) {
				data.addResponse(L.get("ACCOUNT_ALREADY_EXISTS"));
				return data;
			}
			ArrayList<HyperBank> allBanks = hbm.getHyperBanks();
			int bankOwnerships = 0;
			for (HyperBank hb:allBanks) {
				if (hb.isOwner(hp)) {
					bankOwnerships++;
				}
			}
			if (bankOwnerships > hc.getConf().getInt("bank.max-ownerships-per-player") && !hp.hasPermission("hyperconomy.admin")) {
				data.addResponse(L.get("CANNOT_OWN_MORE_BANKS"));
				return data;
			}
			HyperBank hb = new HyperBank(hc, bankName, hp);
			hbm.addHyperBank(hb);
			data.addResponse(L.get("BANK_CREATED"));
		} else if (args[0].equalsIgnoreCase("delete")) {
			if (args.length != 2) {
				data.addResponse(L.get("HCBANK_DELETE_HELP"));
				return data;
			}
			if (!hbm.hasBank(args[1])) {
				data.addResponse(L.get("BANK_NOT_EXIST"));
				return data;
			}
			HyperBank hb = hbm.getHyperBank(args[1]);
			if (!hb.isOwner(hp)) {
				data.addResponse(L.get("DONT_OWN_THIS_BANK"));
				return data;
			}
			for (HyperEconomy he:hc.getDataManager().getEconomies()) {
				if (he.getDefaultAccount() == hb) {
					data.addResponse(L.get("BANK_IN_USE_BY_ECONOMY"));
					return data;
				}
			}
			for (Shop s:hc.getHyperShopManager().getShops()) {
				if (s.getOwner() == hb) {
					data.addResponse(L.get("BANK_IN_USE_BY_SHOP"));
					return data;
				}
			}
			if (hb.getBalance() > 0) {
				hb.delete();
				data.addResponse(L.get("BANK_DELETED_DISTRIBUTED"));
			} else {
				hb.delete();
				data.addResponse(L.get("BANK_DELETED"));
			}
		} else if (args[0].equalsIgnoreCase("rename")) {
			if (args.length != 3) {
				data.addResponse(L.get("HCBANK_RENAME_HELP"));
				return data;
			}
			if (!hbm.hasBank(args[1])) {
				data.addResponse(L.get("BANK_NOT_EXIST"));
				return data;
			}
			HyperBank hb = hbm.getHyperBank(args[1]);
			if (!hb.isOwner(hp)) {
				data.addResponse(L.get("DONT_OWN_THIS_BANK"));
				return data;
			}
			String bankName = args[2].replaceAll("[^A-Za-z0-9 ]", "");
			hb.setName(bankName);
			data.addResponse(L.get("BANK_RENAMED"));
		} else if (args[0].equalsIgnoreCase("addmember") || args[0].equalsIgnoreCase("am")) {
			if (args.length != 3) {
				data.addResponse(L.get("HCBANK_ADDMEMBER_HELP"));
				return data;
			}
			if (!hbm.hasBank(args[1])) {
				data.addResponse(L.get("BANK_NOT_EXIST"));
				return data;
			}
			if (!hc.getHyperPlayerManager().hyperPlayerExists(args[2])) {
				data.addResponse(L.get("ACCOUNT_NOT_EXIST"));
				return data;
			}
			HyperBank hb = hbm.getHyperBank(args[1]);
			HyperPlayer account = hc.getHyperPlayerManager().getHyperPlayer(args[2]);
			if (!hb.isOwner(hp)) {
				data.addResponse(L.get("DONT_OWN_THIS_BANK"));
				return data;
			}
			if (hb.isMember(account)) {
				data.addResponse(L.get("BANK_ALREADY_MEMBER"));
				return data;
			}
			hb.addMember(account);
			data.addResponse(L.get("MEMBER_ADDED_BANK"));
		} else if (args[0].equalsIgnoreCase("removemember") || args[0].equalsIgnoreCase("rm")) {
			if (args.length != 3) {
				data.addResponse(L.get("HCBANK_REMOVEMEMBER_HELP"));
				return data;
			}
			if (!hbm.hasBank(args[1])) {
				data.addResponse(L.get("BANK_NOT_EXIST"));
				return data;
			}
			if (!hc.getHyperPlayerManager().hyperPlayerExists(args[2])) {
				data.addResponse(L.get("ACCOUNT_NOT_EXIST"));
				return data;
			}
			HyperBank hb = hbm.getHyperBank(args[1]);
			HyperPlayer account = hc.getHyperPlayerManager().getHyperPlayer(args[2]);
			if (!hb.isOwner(hp)) {
				data.addResponse(L.get("DONT_OWN_THIS_BANK"));
				return data;
			}
			if (!hb.isMember(account)) {
				data.addResponse(L.get("BANK_NOT_MEMBER"));
				return data;
			}
			hb.removeMember(account);
			data.addResponse(L.get("MEMBER_REMOVED_BANK"));
		} else  if (args[0].equalsIgnoreCase("addowner") || args[0].equalsIgnoreCase("ao")) {
			if (args.length != 3) {
				data.addResponse(L.get("HCBANK_ADDOWNER_HELP"));
				return data;
			}
			if (!hbm.hasBank(args[1])) {
				data.addResponse(L.get("BANK_NOT_EXIST"));
				return data;
			}
			if (!hc.getHyperPlayerManager().hyperPlayerExists(args[2])) {
				data.addResponse(L.get("ACCOUNT_NOT_EXIST"));
				return data;
			}
			HyperBank hb = hbm.getHyperBank(args[1]);
			HyperPlayer account = hc.getHyperPlayerManager().getHyperPlayer(args[2]);
			if (!hb.isOwner(hp)) {
				data.addResponse(L.get("DONT_OWN_THIS_BANK"));
				return data;
			}
			if (hb.isOwner(account)) {
				data.addResponse(L.get("BANK_ALREADY_OWNER"));
				return data;
			}
			hb.addOwner(account);
			data.addResponse(L.get("OWNER_ADDED_BANK"));
		} else if (args[0].equalsIgnoreCase("removeowner") || args[0].equalsIgnoreCase("ro")) {
			if (args.length != 3) {
				data.addResponse(L.get("HCBANK_REMOVEOWNER_HELP"));
				return data;
			}
			if (!hbm.hasBank(args[1])) {
				data.addResponse(L.get("BANK_NOT_EXIST"));
				return data;
			}
			if (!hc.getHyperPlayerManager().hyperPlayerExists(args[2])) {
				data.addResponse(L.get("ACCOUNT_NOT_EXIST"));
				return data;
			}
			HyperBank hb = hbm.getHyperBank(args[1]);
			HyperPlayer account = hc.getHyperPlayerManager().getHyperPlayer(args[2]);
			if (!hb.isOwner(hp)) {
				data.addResponse(L.get("DONT_OWN_THIS_BANK"));
				return data;
			}
			if (!hb.isOwner(account)) {
				data.addResponse(L.get("BANK_NOT_OWNER"));
				return data;
			}
			if (hb.getOwners().size() == 1) {
				hb.delete();
				data.addResponse(L.get("BANK_DELETED_DISTRIBUTED"));
			} else {
				hb.removeOwner(account);
				data.addResponse(L.get("OWNER_REMOVED_BANK"));
			}
		} else if (args[0].equalsIgnoreCase("deposit") || args[0].equalsIgnoreCase("d")) {
			if (args.length != 3) {
				data.addResponse(L.get("HCBANK_DEPOSIT_HELP"));
				return data;
			}
			if (!hbm.hasBank(args[1])) {
				data.addResponse(L.get("BANK_NOT_EXIST"));
				return data;
			}
			double amount = 0.0;
			try {
				amount = Double.parseDouble(args[2]);
			} catch (Exception e) {
				data.addResponse(L.get("HCBANK_DEPOSIT_HELP"));
				return data;
			}
			if (amount <= 0.0) {
				data.addResponse(L.get("TRANSFER_GREATER_THAN_ZERO"));
				return data;
			}
			if (!hp.hasBalance(amount)) {
				data.addResponse(L.get("INSUFFICIENT_FUNDS"));
				return data;
			}
			HyperBank hb = hbm.getHyperBank(args[1]);
			hp.withdraw(amount);
			hb.deposit(amount);
			data.addResponse(L.get("DEPOSIT_SUCCESSFUL"));
		} else if (args[0].equalsIgnoreCase("withdraw") || args[0].equalsIgnoreCase("w")) {
			if (args.length != 3) {
				data.addResponse(L.get("HCBANK_WITHDRAW_HELP"));
				return data;
			}
			if (!hbm.hasBank(args[1])) {
				data.addResponse(L.get("BANK_NOT_EXIST"));
				return data;
			}
			double amount = 0.0;
			try {
				amount = Double.parseDouble(args[2]);
			} catch (Exception e) {
				data.addResponse(L.get("HCBANK_WITHDRAW_HELP"));
				return data;
			}
			if (amount <= 0.0) {
				data.addResponse(L.get("TRANSFER_GREATER_THAN_ZERO"));
				return data;
			}
			HyperBank hb = hbm.getHyperBank(args[1]);
			if (!hb.isOwner(hp) && !hb.isMember(hp)) {
				data.addResponse(L.get("NOT_MEMBER_OF_BANK"));
				return data;
			}
			if (!hb.hasBalance(amount)) {
				data.addResponse(L.get("BANK_INSUFFICIENT_FUNDS"));
				return data;
			}
			hb.withdraw(amount);
			hp.deposit(amount);
			data.addResponse(L.get("WITHDRAWAL_SUCCESSFUL"));
		} else if (args[0].equalsIgnoreCase("info") || args[0].equalsIgnoreCase("i")) {
			if (args.length == 1) {
				ArrayList<HyperBank> allBanks = hbm.getHyperBanks();
				String ownerBanks = "";
				String memberBanks = "";
				for (HyperBank hb:allBanks) {
					if (hb.isOwner(hp)) {
						ownerBanks += hb.getName() + ",";
					}
					if (hb.isMember(hp)) {
						memberBanks += hb.getName() + ",";
					}
				}
				if (ownerBanks.length() > 0) {
					ownerBanks = ownerBanks.substring(0, ownerBanks.length() - 1);
				}
				if (memberBanks.length() > 0) {
					memberBanks = memberBanks.substring(0, memberBanks.length() - 1);
				}
				data.addResponse(L.get("LINE_BREAK"));
				data.addResponse(L.f(L.get("BANK_OWNER_OF"), ownerBanks));
				data.addResponse(L.f(L.get("BANK_MEMBER_OF"), memberBanks));
				data.addResponse(L.get("LINE_BREAK"));
			}
			if (args.length == 2) {
				if (!hbm.hasBank(args[1])) {
					data.addResponse(L.get("BANK_NOT_EXIST"));
					return data;
				}
				HyperBank hb = hbm.getHyperBank(args[1]);
				if (hb.isOwner(hp) || hp.hasPermission("hyperconomy.viewbanks")) {
					data.addResponse(L.get("LINE_BREAK"));
					data.addResponse("&b&o" + hb.getName());
					data.addResponse(L.f(L.get("BANK_BALANCE"), hb.getBalance()));
					data.addResponse(L.f(L.get("BANK_OWNERS"), hb.getOwnersList()));
					data.addResponse(L.f(L.get("BANK_MEMBERS"), hb.getMembersList()));
					data.addResponse(L.get("LINE_BREAK"));
				} else if (hb.isMember(hp)) {
					data.addResponse(L.f(L.get("BANK_BALANCE"), hb.getBalance()));
				} else {
					data.addResponse(L.get("YOU_DONT_HAVE_PERMISSION"));
				}
			}
		} else if (args[0].equalsIgnoreCase("top")) {
			if (!hp.hasPermission("hyperconomy.viewbanks")) {
				data.addResponse(L.get("YOU_DONT_HAVE_PERMISSION"));
				return data;
			}
			int pe = 1;
			if (args.length == 2) {
				try {
					pe = Integer.parseInt(args[1]);
				} catch (Exception e) {
					pe = 1;
				}
			}
			ArrayList<String> banks = new ArrayList<String>();
			ArrayList<Double> balances = new ArrayList<Double>();
			for (HyperBank hb:hbm.getHyperBanks()) {
				banks.add(hb.getName());
				balances.add(hb.getBalance());
			}
			ArrayList<String> sbanks = new ArrayList<String>();
			ArrayList<Double> sbalances = new ArrayList<Double>();
			while (balances.size() > 0) {
				int topBalanceIndex = 0;
				double topBalance = 0;
				for (int i = 0; i < balances.size(); i++) {
					double curBal = balances.get(i);
					if (curBal > topBalance) {
						topBalance = curBal;
						topBalanceIndex = i;
					}
				}
				sbalances.add(topBalance);
				sbanks.add(banks.get(topBalanceIndex));
				balances.remove(topBalanceIndex);
				banks.remove(topBalanceIndex);
			}
			double serverTotal = 0.0;
			for (int i = 0; i < sbalances.size(); i++) {
				serverTotal += sbalances.get(i);
			}
			data.addResponse(L.get("TOP_BALANCE"));
			data.addResponse(L.f(L.get("TOP_BALANCE_PAGE"), pe, (int)Math.ceil(sbalances.size()/10.0)));
			data.addResponse(L.f(L.get("TOP_BALANCE_TOTAL"), L.formatMoney(serverTotal)));
			int ps = pe - 1;
			ps *= 10;
			pe *= 10;
			for (int i = ps; i < pe; i++) {
				if (i > (sbalances.size() - 1)) {
					data.addResponse(L.get("REACHED_END"));
					return data;
				}
				data.addResponse(L.f(L.get("TOP_BALANCE_BALANCE"), sbanks.get(i), L.formatMoney(sbalances.get(i)), (i + 1)));
			}
		} else {
			data.addResponse(L.get("HCBANK_HELP"));
			return data;
		}

		
		
		return data;
	}

	/**
	 * Handles per-city bank commands when {@code economy.per-city-banks} is enabled.
	 *
	 * <p>Supported forms:
	 * <ul>
	 *   <li>{@code /hcbank balance [economy]}</li>
	 *   <li>{@code /hcbank deposit <amount>}</li>
	 *   <li>{@code /hcbank withdraw <amount>}</li>
	 *   <li>{@code /hcbank cities}</li>
	 *   <li>{@code /hcbank admin <player> [economy]}</li>
	 * </ul>
	 *
	 * @param data command data
	 * @return {@code true} if the command was a city-bank command
	 */
	private boolean handleCityBankCommand(CommandData data) {
		String sub = args[0];
		boolean cityWord = sub.equalsIgnoreCase("balance") || sub.equalsIgnoreCase("bal")
				|| sub.equalsIgnoreCase("cities") || sub.equalsIgnoreCase("city")
				|| sub.equalsIgnoreCase("admin");
		boolean amountDeposit = (sub.equalsIgnoreCase("deposit") || sub.equalsIgnoreCase("d")) && args.length == 2;
		boolean amountWithdraw = (sub.equalsIgnoreCase("withdraw") || sub.equalsIgnoreCase("w")) && args.length == 2;
		if (!cityWord && !amountDeposit && !amountWithdraw) {
			return false;
		}
		if (hc.getCurrencyManager() == null || !hc.getCurrencyManager().isPerCityBanks()) {
			data.addResponse("Per-city banks are disabled. Set economy.per-city-banks: true to use this command.");
			return true;
		}
		org.clockworx.hyperconomy.currency.CityBankManager banks = hc.getCurrencyManager().getCityBanks();
		String economy = hc.getCurrencyManager().resolveEconomy(hp);
		if (sub.equalsIgnoreCase("balance") || sub.equalsIgnoreCase("bal")) {
			if (args.length >= 2) {
				economy = args[1];
			}
			double bank = banks.getBalance(hp.getName(), economy);
			data.addResponse("City bank (" + economy + "): " + L.formatMoney(bank));
			data.addResponse("Wallet: " + L.formatMoney(hp.getBalance()));
			return true;
		}
		if (sub.equalsIgnoreCase("cities") || sub.equalsIgnoreCase("city")) {
			data.addResponse("City banks for " + hp.getName() + ":");
			java.util.List<org.clockworx.hyperconomy.currency.CityBankLedger.CityBankBalance> rows = banks.listBalances(hp.getName());
			if (rows.isEmpty()) {
				data.addResponse("None");
			}
			for (org.clockworx.hyperconomy.currency.CityBankLedger.CityBankBalance row : rows) {
				data.addResponse(row.getEconomy() + ": " + L.formatMoney(row.getBalance()));
			}
			return true;
		}
		if (amountDeposit) {
			double amount = parseAmount(args[1]);
			if (amount <= 0) {
				data.addResponse(L.get("TRANSFER_GREATER_THAN_ZERO"));
				return true;
			}
			if (!hc.getCurrencyManager().depositCityBank(hp, amount)) {
				data.addResponse(L.get("INSUFFICIENT_FUNDS"));
				return true;
			}
			data.addResponse("Deposited " + L.formatMoney(amount) + " into the " + economy + " bank.");
			return true;
		}
		if (amountWithdraw) {
			double amount = parseAmount(args[1]);
			if (amount <= 0) {
				data.addResponse(L.get("TRANSFER_GREATER_THAN_ZERO"));
				return true;
			}
			if (!hc.getCurrencyManager().withdrawCityBank(hp, amount)) {
				data.addResponse("The " + economy + " bank does not have enough funds.");
				return true;
			}
			data.addResponse("Withdrew " + L.formatMoney(amount) + " from the " + economy + " bank.");
			return true;
		}
		if (sub.equalsIgnoreCase("admin")) {
			if (!hp.hasPermission("hyperconomy.admin")) {
				data.addResponse(L.get("YOU_DONT_HAVE_PERMISSION"));
				return true;
			}
			if (args.length == 1) {
				data.addResponse("City bank balances:");
				for (org.clockworx.hyperconomy.currency.CityBankLedger.CityBankBalance row : banks.listBalances()) {
					data.addResponse(row.getPlayer() + " / " + row.getEconomy() + ": " + L.formatMoney(row.getBalance()));
				}
				return true;
			}
			String player = args[1];
			if (args.length >= 3) {
				data.addResponse(player + " / " + args[2] + ": " + L.formatMoney(banks.getBalance(player, args[2])));
				return true;
			}
			data.addResponse("City banks for " + player + ":");
			for (org.clockworx.hyperconomy.currency.CityBankLedger.CityBankBalance row : banks.listBalances(player)) {
				data.addResponse(row.getEconomy() + ": " + L.formatMoney(row.getBalance()));
			}
			return true;
		}
		return true;
	}

	private double parseAmount(String raw) {
		try {
			return Double.parseDouble(raw);
		} catch (Exception e) {
			return -1;
		}
	}

}
