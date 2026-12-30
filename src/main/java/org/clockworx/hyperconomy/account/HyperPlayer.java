package org.clockworx.hyperconomy.account;

import java.util.HashMap;
import java.util.UUID;

import regalowl.simpledatalib.CommonFunctions;
import regalowl.simpledatalib.sql.SQLWrite;
import org.clockworx.hyperconomy.DataManager;
import org.clockworx.hyperconomy.HyperConomy;
import org.clockworx.hyperconomy.HyperEconomy;
import org.clockworx.hyperconomy.event.HyperPlayerModificationEvent;
import org.clockworx.hyperconomy.inventory.HInventory;
import org.clockworx.hyperconomy.inventory.HItemStack;
import org.clockworx.hyperconomy.minecraft.HLocation;
import org.clockworx.hyperconomy.shop.Shop;
import org.clockworx.hyperconomy.transaction.PlayerTransaction;
import org.clockworx.hyperconomy.transaction.TransactionProcessor;
import org.clockworx.hyperconomy.transaction.TransactionResponse;
import org.clockworx.hyperconomy.util.TableNames;



public class HyperPlayer implements HyperAccount {

	private transient HyperConomy hc;
	
	private static final long serialVersionUID = -5665733095958448373L;
	private String name;
	private String uuid;
	private String economy;
	private String economyOverride;
	private double balance;
	private HLocation location;
	private String hash;
	private String salt;
	private boolean validUUID;
	
	
	public HyperPlayer(HyperConomy hc, String player) {
		this.hc = hc;
		if (player == null) return;
		name = player;
		if (hc.getMC() != null && hc.getMC().isNpc(player)) {
			return;
		}
		name = hc.getMC().getName(this);
		SQLWrite sw = hc.getSQLWrite();
		balance = hc.getConf().getDouble("economy-plugin.starting-player-account-balance");
		economy = "default";
		economyOverride = "";
		if (hc.getMC().isOnline(this)) {
			if (hc.getHyperPlayerManager().uuidSupport()) uuid = hc.getMC().getUUID(this).toString();
			this.location = hc.getMC().getLocation(this);
			if (this.location == null) {
				this.location = new HLocation("", 0, 0, 0);
			}
			HashMap<String,String> values = new HashMap<String,String>();
			values.put("NAME", name);
			values.put("UUID", uuid);
			values.put("ECONOMY", economy);
			values.put("ECONOMY_OVERRIDE", economyOverride);
			values.put("BALANCE", balance+"");
			values.put("X", location.getX()+"");
			values.put("Y", location.getY()+"");
			values.put("Z", location.getZ()+"");
			values.put("WORLD", location.getWorld() == null ? "" : location.getWorld());
			values.put("HASH", "");
			values.put("SALT", "");
			sw.performInsert(TableNames.table("players"), values);
		} else {
			name = player;
			HashMap<String,String> values = new HashMap<String,String>();
			values.put("NAME", name);
			values.put("ECONOMY", economy);
			values.put("ECONOMY_OVERRIDE", economyOverride);
			values.put("BALANCE", balance+"");
			values.put("X", "0");
			values.put("Y", "0");
			values.put("Z", "0");
			values.put("WORLD", "world");
			values.put("HASH", "");
			values.put("SALT", "");
			sw.performInsert(TableNames.table("players"), values);
		}
		validate();
		hc.getHyperEventHandler().fireEvent(new HyperPlayerModificationEvent(this));
	}
	
	
	public HyperPlayer(HyperConomy hc, String name, String uuid, String economy, double balance, HLocation location, String hash, String salt) {
		this(hc, name, uuid, economy, balance, location, hash, salt, "");
	}

	/**
	 * Loads a stored player, including a {@code /seteconomy} location override.
	 *
	 * @param hc HyperConomy instance
	 * @param name player name
	 * @param uuid player UUID
	 * @param economy stored economy
	 * @param balance stored balance
	 * @param location stored location
	 * @param hash account hash
	 * @param salt account salt
	 * @param economyOverride pinned economy, or blank when location hierarchy applies
	 */
	public HyperPlayer(HyperConomy hc, String name, String uuid, String economy, double balance, HLocation location, String hash, String salt, String economyOverride) {
		this.hc = hc;
		this.name = name;
		this.uuid = uuid;
		this.economy = economy;
		this.balance = balance;
		this.location = location;
		this.hash = hash;
		this.salt = salt;
		this.economyOverride = economyOverride == null ? "" : economyOverride;
	}
	
	
	
	public void setHyperConomy(HyperConomy hc) {
		this.hc = hc;
	}

	
	public void validate() {
		checkUUID();
		checkForNameChange();
		checkExternalAccount();
	}
	
	private void checkExternalAccount() {
		if (!hc.getMC().useExternalEconomy()) return;
		if (name == null) return;
		if (!hc.getMC().getEconomyProvider().hasAccount(name)) {
			hc.getMC().getEconomyProvider().createAccount(name);
			hc.getMC().getEconomyProvider().depositAccount(name, balance);
		}
	}
	
	private void checkUUID() {
		this.validUUID = false;
		if (!hc.getHyperPlayerManager().uuidSupport()) return;
		if (name == null) return;
		if (uuid == null || uuid == "") {
			if (!hc.getMC().isOnline(this)) return;
			setUUID(hc.getMC().getUUID(this).toString());
			if (uuid == null || uuid == "") return;
		}
		this.validUUID = true;
	}
	
	private void checkForNameChange() {
		hc.getMC().checkForNameChange(this);
	}
	
	public boolean validUUID() {
		return validUUID;
	}
	
	public String getName() {
		if (name == null || name == "") {
			return uuid;
		}
		return name;
	}
	public UUID getUUID() {
		if (uuid == null || uuid == "") {return null;}
		try {
			return UUID.fromString(uuid);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}
	public String getUUIDString() {
		return uuid;
	}
	public String getEconomy() {
		return economy;
	}

	/**
	 * @return pinned {@code /seteconomy} economy, or blank when none is set
	 */
	public String getEconomyOverride() {
		return economyOverride;
	}

	/**
	 * @return {@code true} when {@code /seteconomy} has pinned an economy
	 */
	public boolean hasEconomyOverride() {
		return economyOverride != null && !economyOverride.isBlank();
	}

	/**
	 * Pins a manual economy that overrides location defaults until
	 * {@link #clearEconomyOverride()} or {@code /seteconomy default}.
	 *
	 * @param economy economy name to pin
	 */
	public void setEconomyOverride(String economy) {
		HashMap<String,String> conditions = new HashMap<String,String>();
		HashMap<String,String> values = new HashMap<String,String>();
		conditions.put("NAME", name);
		String pinned = economy == null ? "" : economy;
		values.put("ECONOMY_OVERRIDE", pinned);
		hc.getSQLWrite().performUpdate(TableNames.table("players"), values, conditions);
		this.economyOverride = pinned;
		if (!pinned.isBlank()) {
			setEconomy(pinned);
		}
		hc.getHyperEventHandler().fireEvent(new HyperPlayerModificationEvent(this));
	}

	/**
	 * Clears a {@code /seteconomy} pin so location resolution applies again.
	 */
	public void clearEconomyOverride() {
		HashMap<String,String> conditions = new HashMap<String,String>();
		HashMap<String,String> values = new HashMap<String,String>();
		conditions.put("NAME", name);
		values.put("ECONOMY_OVERRIDE", "");
		hc.getSQLWrite().performUpdate(TableNames.table("players"), values, conditions);
		this.economyOverride = "";
		hc.getHyperEventHandler().fireEvent(new HyperPlayerModificationEvent(this));
	}
	public HyperEconomy getHyperEconomy() {
		DataManager em = hc.getDataManager();
		return em.getEconomy(economy);
	}

	public double getBalance() {
		if (hc.getCurrencyManager() != null && hc.getCurrencyManager().usesItemAccount(this)) {
			if (hc.getCurrencyManager().usesPhysicalWallet(this)) {
				return hc.getCurrencyManager().walletBalance(this);
			}
			return balance;
		}
		if (hc.getMC().useExternalEconomy()) {
			checkExternalAccount();
			return hc.getMC().getEconomyProvider().getAccountBalance(name);
		} else {
			return balance;
		}
	}

	/**
	 * Returns the stored numeric balance, ignoring item wallets.
	 *
	 * @return the internal account balance
	 */
	public double getInternalBalance() {
		return balance;
	}

	/**
	 * Adds {@code delta} to the internal numeric balance and persists it.
	 *
	 * @param delta amount to add; may be negative
	 */
	public void adjustInternalBalance(double delta) {
		this.balance += delta;
		HashMap<String,String> conditions = new HashMap<String,String>();
		HashMap<String,String> values = new HashMap<String,String>();
		conditions.put("NAME", name);
		values.put("BALANCE", balance+"");
		hc.getSQLWrite().performUpdate(TableNames.table("players"), values, conditions);
		hc.getHyperEventHandler().fireEvent(new HyperPlayerModificationEvent(this));
	}

	/**
	 * Returns whether this account can fund a shop purchase, including the
	 * current city's bank when per-city banks are enabled.
	 *
	 * @param amount purchase total
	 * @return {@code true} if wallet plus the current city bank can pay
	 */
	public boolean hasPurchaseFunds(double amount) {
		if (hc.getCurrencyManager() != null && (hc.getCurrencyManager().isItemBased() || hc.getCurrencyManager().isPerCityBanks())) {
			return hc.getCurrencyManager().hasPurchaseFunds(this, amount);
		}
		return hasBalance(amount);
	}

	/**
	 * Withdraws a shop purchase from inventory/wallet first, then the current
	 * city's bank, according to configuration.
	 *
	 * @param amount purchase total
	 * @return {@code true} if the withdrawal succeeded
	 */
	public boolean withdrawPurchase(double amount) {
		if (hc.getCurrencyManager() != null && (hc.getCurrencyManager().isItemBased() || hc.getCurrencyManager().isPerCityBanks())) {
			return hc.getCurrencyManager().withdrawPurchase(this, amount);
		}
		if (!hasBalance(amount)) {
			return false;
		}
		withdraw(amount);
		return true;
	}

	/**
	 * Pays a sale into inventory/wallet, or into the current city's bank when
	 * {@code economy.sale-destination} is {@code bank}.
	 *
	 * @param amount sale proceeds
	 */
	public void depositSale(double amount) {
		if (hc.getCurrencyManager() != null && (hc.getCurrencyManager().isItemBased() || hc.getCurrencyManager().isPerCityBanks())) {
			hc.getCurrencyManager().depositSale(this, amount);
			return;
		}
		deposit(amount);
	}
	public double getX() {
		return location == null ? 0 : location.getX();
	}
	public double getY() {
		return location == null ? 0 : location.getY();
	}
	public double getZ() {
		return location == null ? 0 : location.getZ();
	}
	public String getWorld() {
		return location == null ? null : location.getWorld();
	}
	public String getHash() {
		return hash;
	}
	public String getSalt() {
		return salt;
	}
	
	public boolean safeToDelete() {
		DataManager em = hc.getDataManager();
		if (balance > 0) {return false;}
		if (hc.getMC().isOnline(this)) {return false;}
		if (em.getHyperShopManager().getShops(this).size() > 0) return false;
		if (hc.getDataManager().getChestShopHandler().getChestShops(this).size() > 0) return false;
		for (HyperEconomy he:em.getEconomies()) {
			if (he.getDefaultAccount().equals(this)) return false;
		}
		for (HyperBank hb:em.getHyperBankManager().getHyperBanks()) {
			if (hb.isOwner(this) || hb.isMember(this)) return false;
		}
		return true;
	}
	
	public void delete() {
		hc.getHyperPlayerManager().removeHyperPlayer(this);
		HashMap<String,String> conditions = new HashMap<String,String>();
		conditions.put("NAME", name);
		hc.getSQLWrite().performDelete(TableNames.table("players"), conditions);
	}
	
	public void setName(String name) {
		hc.getHyperPlayerManager().removeHyperPlayer(this);
		HashMap<String,String> conditions = new HashMap<String,String>();
		HashMap<String,String> values = new HashMap<String,String>();
		conditions.put("NAME", this.name);
		values.put("NAME", name);
		hc.getSQLWrite().performUpdate(TableNames.table("players"), values, conditions);
		this.name = name;
		hc.getHyperPlayerManager().addHyperPlayer(this);
		hc.getHyperEventHandler().fireEvent(new HyperPlayerModificationEvent(this));
	}
	public void setUUID(String uuid) {
		hc.getHyperPlayerManager().removeHyperPlayer(this);
		HashMap<String,String> conditions = new HashMap<String,String>();
		HashMap<String,String> values = new HashMap<String,String>();
		conditions.put("NAME", this.name);
		values.put("UUID", uuid);
		hc.getSQLWrite().performUpdate(TableNames.table("players"), values, conditions);
		this.uuid = uuid;
		hc.getHyperPlayerManager().addHyperPlayer(this);
		hc.getHyperEventHandler().fireEvent(new HyperPlayerModificationEvent(this));
	}
	
	public void setEconomy(String economy) {
		HashMap<String,String> conditions = new HashMap<String,String>();
		HashMap<String,String> values = new HashMap<String,String>();
		conditions.put("NAME", name);
		values.put("ECONOMY", economy);
		hc.getSQLWrite().performUpdate(TableNames.table("players"), values, conditions);
		this.economy = economy;
		hc.getHyperEventHandler().fireEvent(new HyperPlayerModificationEvent(this));
	}
	public void setLocation(HLocation loc) {
		if (loc == null) return;
		HashMap<String,String> conditions = new HashMap<String,String>();
		HashMap<String,String> values = new HashMap<String,String>();
		conditions.put("NAME", name);
		values.put("X", loc.getX()+"");
		values.put("Y", loc.getY()+"");
		values.put("Z", loc.getZ()+"");
		values.put("WORLD", loc.getWorld() == null ? "" : loc.getWorld());
		hc.getSQLWrite().performUpdate(TableNames.table("players"), values, conditions);
		location = loc;
		hc.getHyperEventHandler().fireEvent(new HyperPlayerModificationEvent(this));
	}
	public void setHash(String hash) {
		HashMap<String,String> conditions = new HashMap<String,String>();
		HashMap<String,String> values = new HashMap<String,String>();
		conditions.put("NAME", name);
		values.put("HASH", hash);
		hc.getSQLWrite().performUpdate(TableNames.table("players"), values, conditions);
		this.hash = hash;
		hc.getHyperEventHandler().fireEvent(new HyperPlayerModificationEvent(this));
	}
	public void setSalt(String salt) {
		HashMap<String,String> conditions = new HashMap<String,String>();
		HashMap<String,String> values = new HashMap<String,String>();
		conditions.put("NAME", name);
		values.put("SALT", salt);
		hc.getSQLWrite().performUpdate(TableNames.table("players"), values, conditions);
		this.salt = salt;
		hc.getHyperEventHandler().fireEvent(new HyperPlayerModificationEvent(this));
	}
	
	

	public HInventory getInventory() {
		return hc.getMC().getInventory(this);
	}

	public void sendMessage(String message) {
		hc.getMC().sendMessage(this, message);
	}
	
	public boolean hasPermission(String permission) {
		if (hc.getMC().isOnline(this)) {
			return hc.getMC().hasPermission(this, permission);
		}
		return false;
	}
	
	public double getSalesTax(Double price) {
		double salestax = 0;
		if (hc.getConf().getBoolean("tax.dynamic.enable")) {
			double moneyfloor = hc.getConf().getDouble("tax.dynamic.money-floor");
			double moneycap = hc.getConf().getDouble("tax.dynamic.money-cap");
			double cbal = getBalance();
			if (hc.getCurrencyManager() != null && hc.getCurrencyManager().isPerCityBanks()) {
				cbal += hc.getCurrencyManager().cityBankBalance(this);
			}
			double maxtaxrate = hc.getConf().getDouble("tax.dynamic.max-tax-percent") / 100.0;
			if (cbal >= moneycap) {
				salestax = price * maxtaxrate;
			} else if (cbal <= moneyfloor) {
				salestax = 0;
			} else {
				double taxrate = ((cbal - moneyfloor) / (moneycap - moneyfloor));
				if (taxrate > maxtaxrate) {
					taxrate = maxtaxrate;
				}
				salestax = price * taxrate;
			}
		} else {
			double salestaxpercent = hc.getConf().getDouble("tax.sales");
			salestax = CommonFunctions.twoDecimals((salestaxpercent / 100) * price);
		}
		return salestax;
	}
	
	
	public TransactionResponse processTransaction(PlayerTransaction playerTransaction) {
		TransactionProcessor tp = new TransactionProcessor(hc, this);
		return tp.processTransaction(playerTransaction);
	}
	
	
	public boolean hasSellPermission(Shop s) {
		if (!hc.getConf().getBoolean("enable-feature.per-shop-permissions")) {
			return true;
		}
		boolean hasPermission = false;
		if (hc.getMC().isPermissionSet(this, "hyperconomy.shop")) {
			hasPermission = hc.getMC().hasPermission(this, "hyperconomy.shop");
		}
		if (hc.getMC().isPermissionSet(this, "hyperconomy.shop." + s.getName())) {
			hasPermission = hc.getMC().hasPermission(this, "hyperconomy.shop." + s.getName());
		}
		if (hc.getMC().isPermissionSet(this, "hyperconomy.shop." + s.getName() + ".sell")) {
			hasPermission = hc.getMC().hasPermission(this, "hyperconomy.shop." + s.getName() + ".sell");
		}
		return hasPermission;
	}
	
	public boolean hasBuyPermission(Shop s) {
		if (!(hc.getConf().getBoolean("enable-feature.per-shop-permissions"))) {
			return true;
		}
		boolean hasPermission = false;
		if (hc.getMC().isPermissionSet(this, "hyperconomy.shop")) {
			hasPermission = hc.getMC().hasPermission(this, "hyperconomy.shop");
		}
		if (hc.getMC().isPermissionSet(this, "hyperconomy.shop." + s.getName())) {
			hasPermission = hc.getMC().hasPermission(this, "hyperconomy.shop." + s.getName());
		}
		if (hc.getMC().isPermissionSet(this, "hyperconomy.shop." + s.getName() + ".buy")) {
			hasPermission = hc.getMC().hasPermission(this, "hyperconomy.shop." + s.getName() + ".buy");
		}
		return hasPermission;
	}
	
	
	public boolean hasBalance(double amount) {
		if ((getBalance() - amount) >= 0) {
			return true;
		}
		return false;
	}


	public void setBalance(double balance) {
		if (hc.getCurrencyManager() != null && hc.getCurrencyManager().usesItemAccount(this)) {
			if (hc.getCurrencyManager().usesPhysicalWallet(this)) {
				hc.getCurrencyManager().getItemCurrency().clear(this);
				if (balance > 0) {
					hc.getCurrencyManager().depositWallet(this, balance);
				}
			} else {
				setInternalBalance(balance);
			}
			hc.getLog().writeAuditLog(name, "setbalance", balance, "item");
			return;
		}
		if (hc.getMC().useExternalEconomy()) {
			checkExternalAccount();
			hc.getMC().getEconomyProvider().withdrawAccount(name, hc.getMC().getEconomyProvider().getAccountBalance(name));
			hc.getMC().getEconomyProvider().depositAccount(name, balance);
			hc.getLog().writeAuditLog(name, "setbalance", balance, hc.getMC().getEconomyProvider().getEconomyName());
		} else {
			setInternalBalance(balance);
		}
	}
	public void setInternalBalance(double balance) {
		this.balance = balance;
		HashMap<String,String> conditions = new HashMap<String,String>();
		HashMap<String,String> values = new HashMap<String,String>();
		conditions.put("NAME", name);
		values.put("BALANCE", balance+"");
		hc.getSQLWrite().performUpdate(TableNames.table("players"), values, conditions);
		hc.getLog().writeAuditLog(name, "setbalance", balance, "HyperConomy");
		hc.getHyperEventHandler().fireEvent(new HyperPlayerModificationEvent(this));
	}

	public void deposit(double amount) {
		if (hc.getCurrencyManager() != null && hc.getCurrencyManager().usesItemAccount(this)) {
			hc.getCurrencyManager().depositWallet(this, amount);
			hc.getLog().writeAuditLog(name, "deposit", amount, "item");
			return;
		}
		if (hc.getMC().useExternalEconomy()) {
			checkExternalAccount();
			hc.getMC().getEconomyProvider().depositAccount(name, amount);
			hc.getLog().writeAuditLog(name, "deposit", amount, hc.getMC().getEconomyProvider().getEconomyName());
		} else {
			this.balance += amount;
			HashMap<String,String> conditions = new HashMap<String,String>();
			HashMap<String,String> values = new HashMap<String,String>();
			conditions.put("NAME", name);
			values.put("BALANCE", balance+"");
			hc.getSQLWrite().performUpdate(TableNames.table("players"), values, conditions);
			hc.getLog().writeAuditLog(name, "deposit", amount, "HyperConomy");
			hc.getHyperEventHandler().fireEvent(new HyperPlayerModificationEvent(this));
		}
	}
	

	public void withdraw(double amount) {
		if (hc.getCurrencyManager() != null && hc.getCurrencyManager().usesItemAccount(this)) {
			hc.getCurrencyManager().withdrawWallet(this, amount);
			hc.getLog().writeAuditLog(name, "withdrawal", amount, "item");
			return;
		}
		if (hc.getMC().useExternalEconomy()) {
			checkExternalAccount();
			hc.getMC().getEconomyProvider().withdrawAccount(name, amount);
			hc.getLog().writeAuditLog(name, "withdrawal", amount, hc.getMC().getEconomyProvider().getEconomyName());
		} else {
			this.balance -= amount;
			HashMap<String,String> conditions = new HashMap<String,String>();
			HashMap<String,String> values = new HashMap<String,String>();
			conditions.put("NAME", name);
			values.put("BALANCE", balance+"");
			hc.getSQLWrite().performUpdate(TableNames.table("players"), values, conditions);
			hc.getLog().writeAuditLog(name, "withdrawal", amount, "HyperConomy");
			hc.getHyperEventHandler().fireEvent(new HyperPlayerModificationEvent(this));
		}
	}
	
	
	public int getBarXpPoints() {
		int lvl = hc.getMC().getLevel(this);
		int exppoints = (int) Math.floor(((3.5 * lvl) + 6.7) * hc.getMC().getExp(this) + .5);
		return exppoints;
	}

	public int getXpForNextLvl(int lvl) {
		int exppoints = (int) Math.floor(((3.5 * lvl) + 6.7) + .5);
		return exppoints;
	}

	public int getLvlXpPoints(int lvl) {
		int exppoints = (int) Math.floor((1.75 * Math.pow(lvl, 2)) + (5 * lvl) + .5);
		return exppoints;
	}

	public int getTotalXpPoints() {
		int lvl = hc.getMC().getLevel(this);
		int lvlxp = getLvlXpPoints(lvl);
		int barxp = getBarXpPoints();
		int totalxp = lvlxp + barxp;
		return totalxp;
	}

	public int getLvlFromXP(int exp) {
		double lvlraw = (Math.sqrt((exp * 7.0) + 25.0) - 5.0) * (2.0 / 7.0);
		int lvl = (int) Math.floor(lvlraw);
		if ((double) lvl > lvlraw) {
			lvl = lvl - 1;
		}
		return lvl;
	}
	
	public boolean addXp(int amount) {
		if (!hc.getMC().isOnline(this) || amount < 0) {return false;}
		int totalxp = getTotalXpPoints();
		int newxp = totalxp + amount;
		int newlvl = getLvlFromXP(newxp);
		newxp = newxp - getLvlXpPoints(newlvl);
		float xpbarxp = (float) newxp / (float) getXpForNextLvl(newlvl);
		hc.getMC().setLevel(this, newlvl);
		hc.getMC().setExp(this, xpbarxp);
		return true;
	}
	
	public boolean removeXp(int amount) {
		if (!hc.getMC().isOnline(this) || amount < 0) {return false;}
		int totalxp = getTotalXpPoints();
		int newxp = totalxp - amount;
		if (newxp < 0) {return false;}
		int newlvl = getLvlFromXP(newxp);
		newxp = newxp - getLvlXpPoints(newlvl);
		float xpbarxp = (float) newxp / (float) getXpForNextLvl(newlvl);
		hc.getMC().setLevel(this, newlvl);
		hc.getMC().setExp(this, xpbarxp);
		return true;
	}
	
	public HLocation getTargetLocation() {
		return hc.getMC().getTargetLocation(this);
	}
	
	public HLocation getLocationBeforeTargetLocation() {
		return hc.getMC().getLocationBeforeTargetLocation(this);
	}
	
	public HLocation getLocation() {
		return hc.getMC().getLocation(this);
	}

	public int getHeldItemSlot() {
		return hc.getMC().getHeldItemSlot(this);
	}
	
	public HItemStack getItemInHand() {
		return hc.getMC().getItem(this, getHeldItemSlot());
	}
	
	public void setItemOnCursor(HItemStack stack) {
		hc.getMC().setItemOnCursor(this, stack);
	}
	
	public void setItem(HItemStack stack, int slot) {
		hc.getMC().setItem(this, stack, slot);
	}
	
	public void teleport(HLocation newLocation) {
		hc.getMC().teleport(this, newLocation);
	}

	public boolean isInCreativeMode() {
		return hc.getMC().isInCreativeMode(this);
	}
	
	public void kickPlayer(String message) {
		hc.getMC().kickPlayer(this, message);
	}
	
	public boolean isSneaking() {
		return hc.getMC().isSneaking(this);
	}
	
	public int getLevel() {
		return hc.getMC().getLevel(this);
	}
	
	public void setLevel(int level) {
		hc.getMC().setLevel(this, level);
	}
	
	public void setExp(float exp) {
		hc.getMC().setExp(this, exp);
	}
	
	public boolean isOnline() {
		return hc.getMC().isOnline(this);
	}


	@Override
	public int hashCode() {
		final int prime = 31;
		int result = 1;
		result = prime * result + ((name == null) ? 0 : name.hashCode());
		result = prime * result + ((uuid == null) ? 0 : uuid.hashCode());
		return result;
	}


	@Override
	public boolean equals(Object obj) {
		if (this == obj) return true;
		if (obj == null) return false;
		if (getClass() != obj.getClass()) return false;
		HyperPlayer other = (HyperPlayer) obj;
		if (name == null) {
			if (other.name != null) return false;
		} else if (!name.equals(other.name)) return false;
		if (uuid == null) {
			if (other.uuid != null) return false;
		} else if (!uuid.equals(other.uuid)) return false;
		return true;
	}
	
}
