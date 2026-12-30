package org.clockworx.hyperconomy.currency;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import org.clockworx.hyperconomy.HyperConomy;
import org.clockworx.hyperconomy.account.HyperAccount;
import org.clockworx.hyperconomy.account.HyperPlayer;
import org.clockworx.hyperconomy.shop.Shop;

import regalowl.simpledatalib.file.FileConfiguration;

/**
 * Loads the configured currency provider and applies item-wallet plus
 * per-city bank payments.
 *
 * <p>Default {@code currency.provider: balance} preserves the historical
 * Vault/ServiceIO or internal-balance behaviour. {@code item} uses the
 * configured {@code currency.item} namespaced id.
 */
public class CurrencyManager {

	private final HyperConomy hc;
	private CurrencyProvider currencyProvider;
	private BukkitItemCurrency itemCurrency;
	private CityBankManager cityBanks;
	private boolean itemBased;
	private boolean perCityBanks;
	private boolean inventoryFirst;
	private boolean salesToBank;

	/**
	 * Creates a manager and loads configuration.
	 *
	 * @param hc HyperConomy instance
	 */
	public CurrencyManager(HyperConomy hc) {
		this.hc = hc;
		this.cityBanks = new CityBankManager(hc);
		loadCurrencyProvider();
	}

	/**
	 * Loads provider, item matching, and city-bank flags from config.
	 */
	private void loadCurrencyProvider() {
		FileConfiguration config = hc.getConf();
		String provider = config.getString("currency.provider");
		if (provider == null || provider.isBlank()) {
			// Legacy currency.type ITEM was never wired into buy/sell, so an
			// unset provider keeps today's balance behaviour.
			provider = "balance";
		}
		provider = provider.trim().toLowerCase();

		perCityBanks = config.getBoolean("economy.per-city-banks");
		String purchaseSource = config.getString("economy.purchase-source");
		inventoryFirst = purchaseSource == null || !purchaseSource.equalsIgnoreCase("bank-then-inventory");
		String saleDestination = config.getString("economy.sale-destination");
		salesToBank = saleDestination != null && saleDestination.equalsIgnoreCase("bank");

		itemBased = false;
		itemCurrency = null;
		currencyProvider = null;

		if ("item".equals(provider)) {
			ItemMatchSettings settings = readItemSettings(config);
			itemCurrency = new BukkitItemCurrency(hc, settings);
			currencyProvider = new ItemCurrencyProvider(hc, settings, itemCurrency);
			itemBased = true;
			hc.getMC().logInfo("[HyperConomy] Currency provider: item (" + settings.getItemId() + ")");
			if ("cotr:coin".equals(settings.getItemId()) || "cotr".equals(settings.getHook())) {
				Plugin cotr = Bukkit.getPluginManager().getPlugin("CoinOfTheRealm");
				if (cotr == null || !cotr.isEnabled()) {
					hc.getMC().logSevere("[HyperConomy] currency.item is " + settings.getItemId()
							+ " but CoinOfTheRealm is not loaded. HyperConomy will match and create coins from the configured item model and PDC key.");
				}
			}
		} else {
			if (!"balance".equals(provider)) {
				hc.getMC().logSevere("[HyperConomy] Unknown currency.provider '" + provider + "', using balance.");
			}
			hc.getDebugMode().syncDebugConsoleMessage("[HyperConomy] Currency system: Balance-based");
		}
	}

	private ItemMatchSettings readItemSettings(FileConfiguration config) {
		String itemId = config.getString("currency.item");
		if (itemId == null || itemId.isBlank() || itemId.contains("material:")) {
			String legacyMaterial = config.getString("currency.item.material");
			itemId = legacyMaterial != null ? legacyMaterial : "minecraft:gold_nugget";
		}
		String match = config.getString("currency.item-match");
		String itemModel = config.getString("currency.item-model");
		String pdcKey = config.getString("currency.item-pdc-key");
		String fallback = config.getString("currency.item-material");
		if (fallback == null) {
			fallback = config.getString("currency.item.material");
		}
		String displayName = config.getString("currency.item-display-name");
		if (displayName == null) {
			displayName = config.getString("currency.item.display-name");
		}
		if (pdcKey == null || pdcKey.isBlank() || "null".equalsIgnoreCase(pdcKey)) {
			pdcKey = config.getString("currency.item-custom-data-key");
		}
		Integer customModelData = parseOptionalInt(config.getString("currency.item-custom-model-data"));
		if (customModelData == null) {
			customModelData = parseOptionalInt(config.getString("currency.item.custom-model-data"));
		}
		int unitValue = 1;
		if (config.isSet("currency.item-value")) {
			unitValue = config.getInt("currency.item-value");
		}
		String hook = config.getString("currency.item-hook");
		return new ItemMatchSettings(itemId, ItemMatchSettings.parseMode(match), itemModel, pdcKey,
				fallback, displayName, customModelData, unitValue, hook);
	}

	public CurrencyProvider getCurrencyProvider() {
		return currencyProvider;
	}

	public boolean isItemBased() {
		return itemBased && itemCurrency != null;
	}

	public boolean isPerCityBanks() {
		return perCityBanks;
	}

	public CityBankManager getCityBanks() {
		return cityBanks;
	}

	public BukkitItemCurrency getItemCurrency() {
		return itemCurrency;
	}

	public void reload() {
		loadCurrencyProvider();
	}

	/**
	 * Resolves the city/economy whose bank may be used for this player.
	 *
	 * @param hp player
	 * @return economy name
	 */
	public String resolveEconomy(HyperPlayer hp) {
		String context = PaymentContext.getEconomy();
		if (context != null && !context.isBlank()) {
			return context;
		}
		if (hp != null && hc.getDataManager() != null && hc.getHyperShopManager() != null) {
			if (hc.getLocationEconomyManager() != null && hc.getLocationEconomyManager().isEnabled()
					&& hp.hasEconomyOverride()) {
				return hc.getLocationEconomyManager().apply(hp).getEconomy();
			}
			Shop shop = hc.getHyperShopManager().getShop(hp);
			if (shop != null && shop.getEconomy() != null
					&& !(shop instanceof org.clockworx.hyperconomy.shop.GlobalShop)) {
				return shop.getEconomy();
			}
			if (hc.getLocationEconomyManager() != null && hc.getLocationEconomyManager().isEnabled()) {
				return hc.getLocationEconomyManager().apply(hp).getEconomy();
			}
			if (hp.getEconomy() != null) {
				return hp.getEconomy();
			}
		}
		return "default";
	}

	/**
	 * @param hp player
	 * @return {@code true} if this account spends and receives configured items
	 */
	public boolean usesItemAccount(HyperPlayer hp) {
		return isItemBased() && hp != null && !isTreasury(hp);
	}

	public boolean usesPhysicalWallet(HyperPlayer hp) {
		return usesItemAccount(hp) && hp.isOnline();
	}

	public boolean isTreasury(HyperPlayer hp) {
		if (hp == null || hp.getName() == null) {
			return true;
		}
		String name = hp.getName();
		String tax = hc.getConf().getString("tax.account");
		String shop = hc.getConf().getString("shop.default-server-shop-account");
		if (tax != null && name.equalsIgnoreCase(tax)) {
			return true;
		}
		if (shop != null && name.equalsIgnoreCase(shop)) {
			return true;
		}
		return false;
	}

	public double walletBalance(HyperPlayer hp) {
		if (usesPhysicalWallet(hp)) {
			return itemCurrency.count(hp);
		}
		return Double.NaN;
	}

	public double cityBankBalance(HyperPlayer hp) {
		if (!perCityBanks || hp == null) {
			return 0;
		}
		return cityBanks.getBalance(hp.getName(), resolveEconomy(hp));
	}

	public boolean hasPurchaseFunds(HyperPlayer hp, double amount) {
		if (!isItemBased() && !perCityBanks) {
			return hp.hasBalance(amount);
		}
		double payable = payableAmount(amount);
		double wallet = walletFunds(hp);
		double bank = perCityBanks ? cityBanks.getBalance(hp.getName(), resolveEconomy(hp)) : 0;
		return PaymentSplit.forPurchase(payable, wallet, bank, inventoryFirst).isAffordable();
	}

	public boolean withdrawPurchase(HyperPlayer hp, double amount) {
		if (!isItemBased() && !perCityBanks) {
			hp.withdraw(amount);
			return true;
		}
		double payable = payableAmount(amount);
		double wallet = walletFunds(hp);
		double bank = perCityBanks ? cityBanks.getBalance(hp.getName(), resolveEconomy(hp)) : 0;
		PaymentSplit split = PaymentSplit.forPurchase(payable, wallet, bank, inventoryFirst);
		if (!split.isAffordable()) {
			return false;
		}
		if (split.getFromWallet() > 0) {
			if (usesPhysicalWallet(hp)) {
				int coins = CurrencyAmounts.toWholeCoins(split.getFromWallet(), unitValue());
				WalletResult result = itemCurrency.withdraw(hp, coins);
				if (!result.isSuccess()) {
					return false;
				}
			} else if (usesItemAccount(hp)) {
				if (hp.getInternalBalance() + 1.0e-9 < split.getFromWallet()) {
					return false;
				}
				hp.adjustInternalBalance(-split.getFromWallet());
			} else {
				legacyWithdraw(hp, split.getFromWallet());
			}
		}
		if (split.getFromBank() > 0) {
			if (!cityBanks.withdraw(hp.getName(), resolveEconomy(hp), split.getFromBank())) {
				if (split.getFromWallet() > 0) {
					depositWallet(hp, split.getFromWallet());
				}
				return false;
			}
		}
		return true;
	}

	public void depositSale(HyperPlayer hp, double amount) {
		if (amount <= 0) {
			return;
		}
		double payable = payableAmount(amount);
		if (perCityBanks && salesToBank && hp != null && !isTreasury(hp)) {
			cityBanks.deposit(hp.getName(), resolveEconomy(hp), payable);
			return;
		}
		depositWallet(hp, payable);
	}

	public void depositWallet(HyperPlayer hp, double amount) {
		if (amount <= 0 || hp == null) {
			return;
		}
		if (usesPhysicalWallet(hp)) {
			itemCurrency.deposit(hp, CurrencyAmounts.toWholeCoins(amount, unitValue()));
			return;
		}
		if (usesItemAccount(hp)) {
			hp.adjustInternalBalance(payableAmount(amount));
			return;
		}
		legacyDeposit(hp, amount);
	}

	public boolean withdrawWallet(HyperPlayer hp, double amount) {
		if (usesPhysicalWallet(hp)) {
			int coins = CurrencyAmounts.toWholeCoins(amount, unitValue());
			return itemCurrency.withdraw(hp, coins).isSuccess();
		}
		if (usesItemAccount(hp)) {
			double payable = payableAmount(amount);
			if (hp.getInternalBalance() + 1.0e-9 < payable) {
				return false;
			}
			hp.adjustInternalBalance(-payable);
			return true;
		}
		if (legacyWallet(hp) + 1.0e-9 < amount) {
			return false;
		}
		legacyWithdraw(hp, amount);
		return true;
	}

	private double walletFunds(HyperPlayer hp) {
		if (usesPhysicalWallet(hp)) {
			return itemCurrency.count(hp);
		}
		if (usesItemAccount(hp)) {
			return hp.getInternalBalance();
		}
		return legacyWallet(hp);
	}

	private double payableAmount(double amount) {
		if (isItemBased()) {
			return CurrencyAmounts.toWholeCoins(amount, unitValue());
		}
		return amount;
	}

	private int unitValue() {
		if (itemCurrency != null) {
			return itemCurrency.getSettings().getUnitValue();
		}
		return 1;
	}

	/**
	 * Converts an offline item account's pending balance into inventory coins.
	 *
	 * @param hp player who just came online
	 */
	public void settlePendingItemBalance(HyperPlayer hp) {
		if (!usesPhysicalWallet(hp)) {
			return;
		}
		double pending = hp.getInternalBalance();
		if (pending <= 0) {
			return;
		}
		hp.adjustInternalBalance(-pending);
		itemCurrency.deposit(hp, CurrencyAmounts.toWholeCoins(pending, unitValue()));
	}

	private static Integer parseOptionalInt(String raw) {
		if (raw == null || raw.isBlank() || "null".equalsIgnoreCase(raw.trim())) {
			return null;
		}
		try {
			return Integer.valueOf(raw.trim());
		} catch (NumberFormatException e) {
			return null;
		}
	}

	public boolean depositCityBank(HyperPlayer hp, double amount) {
		if (!perCityBanks || hp == null || amount <= 0) {
			return false;
		}
		double payable = payableAmount(amount);
		if (!withdrawWallet(hp, payable)) {
			return false;
		}
		cityBanks.deposit(hp.getName(), resolveEconomy(hp), payable);
		return true;
	}

	public boolean withdrawCityBank(HyperPlayer hp, double amount) {
		if (!perCityBanks || hp == null || amount <= 0) {
			return false;
		}
		double payable = payableAmount(amount);
		String economy = resolveEconomy(hp);
		if (!cityBanks.withdraw(hp.getName(), economy, payable)) {
			return false;
		}
		depositWallet(hp, payable);
		return true;
	}

	public boolean hasAccountPurchaseFunds(HyperAccount account, double amount) {
		if (account instanceof HyperPlayer) {
			return hasPurchaseFunds((HyperPlayer) account, amount);
		}
		return account.hasBalance(amount);
	}

	public boolean withdrawAccountPurchase(HyperAccount account, double amount) {
		if (account instanceof HyperPlayer) {
			return withdrawPurchase((HyperPlayer) account, amount);
		}
		if (!account.hasBalance(amount)) {
			return false;
		}
		account.withdraw(amount);
		return true;
	}

	public void depositAccountSale(HyperAccount account, double amount) {
		if (account instanceof HyperPlayer) {
			depositSale((HyperPlayer) account, amount);
			return;
		}
		account.deposit(amount);
	}

	private double legacyWallet(HyperPlayer hp) {
		if (hc.getMC().useExternalEconomy()) {
			return hc.getMC().getEconomyProvider().getAccountBalance(hp.getName());
		}
		return hp.getInternalBalance();
	}

	private void legacyWithdraw(HyperPlayer hp, double amount) {
		if (hc.getMC().useExternalEconomy()) {
			hc.getMC().getEconomyProvider().withdrawAccount(hp.getName(), amount);
			return;
		}
		hp.adjustInternalBalance(-amount);
	}

	private void legacyDeposit(HyperPlayer hp, double amount) {
		if (hc.getMC().useExternalEconomy()) {
			hc.getMC().getEconomyProvider().depositAccount(hp.getName(), amount);
			return;
		}
		hp.adjustInternalBalance(amount);
	}
}
