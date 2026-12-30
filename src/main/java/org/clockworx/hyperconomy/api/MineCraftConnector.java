package org.clockworx.hyperconomy.api;


import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.clockworx.hyperconomy.HyperConomy;
import org.clockworx.hyperconomy.account.HyperPlayer;
import org.clockworx.hyperconomy.command.HyperCommand;
import org.clockworx.hyperconomy.display.FrameShopHandler;
import org.clockworx.hyperconomy.inventory.HEnchantment;
import org.clockworx.hyperconomy.inventory.HInventory;
import org.clockworx.hyperconomy.inventory.HItemStack;
import org.clockworx.hyperconomy.minecraft.HBlock;
import org.clockworx.hyperconomy.minecraft.HItem;
import org.clockworx.hyperconomy.minecraft.HLocation;
import org.clockworx.hyperconomy.minecraft.HSign;

public interface MineCraftConnector {
	
	public HyperConomy getHC();
	public boolean isEnabled();
	public void disablePlugin();
	public String getVersion();
	public ServerConnectionType getServerConnectionType();
	
	public void registerCommand(String command, HyperCommand hCommand);
	
	
	public void unregisterAllListeners();
	public void registerListeners();
	public void setListenerState(boolean minimal);
	
	
	public void runTask(Runnable r);
	public void runTaskLater(Runnable r, Long delayTicks);
	public long runRepeatingTask(Runnable r, Long delayTicks, Long intervalTicks);
	public void cancelTask(long id);
	public void cancelAllTasks();
	

	public boolean useExternalEconomy();
	public String getEconomyName();
	public void checkExternalEconomyRegistration();
	public void unRegisterAsExternalEconomy();
	public void setupHEconomyProvider();
	public HEconomyProvider getEconomyProvider();
	
	
	public boolean isInCreativeMode(HyperPlayer hp);
	public HLocation getLocation(HyperPlayer hp);
	public HLocation getTargetLocation(HyperPlayer hp);
	public HLocation getLocationBeforeTargetLocation(HyperPlayer hp);
	public boolean isOnline(HyperPlayer hp);
	/**
	 * @param name player or NPC name
	 * @return {@code true} when HyperConomy must not treat this name as a player
	 */
	public boolean isNpc(String name);
	/**
	 * @param uuid player or NPC UUID
	 * @return {@code true} when HyperConomy must not treat this UUID as a player
	 */
	public boolean isNpc(UUID uuid);
	public UUID getUUID(HyperPlayer hp);
	public void teleport(HyperPlayer hp, HLocation sl);
	public void sendMessage(HyperPlayer hp, String message);
	public void kickPlayer(HyperPlayer hp, String message);
	public boolean isSneaking(HyperPlayer hp);
	public boolean hasPermission(HyperPlayer hp, String permission);
	public boolean isPermissionSet(HyperPlayer hp, String permission);
	public HyperPlayer getPlayer(UUID uuid);
	public boolean playerExists(UUID uuid);
	public int getLevel(HyperPlayer hp);
	public float getExp(HyperPlayer hp);
	public void setLevel(HyperPlayer hp, int level);
	public void setExp(HyperPlayer hp, float exp);
	public String getName(HyperPlayer hp);
	public void checkForNameChange(HyperPlayer hp);
	public HItemStack getItem(HyperPlayer hp, int slot);
	public int getHeldItemSlot(HyperPlayer hp);
	public HInventory getInventory(HyperPlayer hp);
	public void setItem(HyperPlayer player, HItemStack item, int slot);
	public void setItem(HLocation location, HItemStack item, int slot);
	public void setItemQuantity(HLocation location, int amount, int slot);
	public void setItemQuantity(HyperPlayer hp, int amount, int slot);
	public void setItemLore(HInventory inventory, List<String> lore, int slot);
	public void setItemOnCursor(HyperPlayer p, HItemStack stack);
	public String getMinecraftItemName(HItemStack stack);
	
	public HInventory getChestInventory(HLocation l);
	public void setInventory(HInventory inventory);
	public void openInventory(HInventory inventory, HyperPlayer player, String name);
	public void closeActiveInventory(HyperPlayer p);
	public boolean conflictsWith(HEnchantment e1, HEnchantment e2);
	public boolean canEnchantItem(HItemStack item);
	
	
	public ArrayList<HyperPlayer> getOnlinePlayers();
	public ArrayList<String> getOnlinePlayerNames();
	public boolean worldExists(String world);
	
	
	public boolean isLoaded(HLocation l);
	public void load(HLocation l);

	
	public void logInfo(String message);
	public void logSevere(String message);
	public String applyColor(String text);
	public String removeColor(String text);
	
	
	public boolean isTransactionSign(HLocation l);
	public boolean isInfoSign(HLocation l);
	public boolean isChestShopSign(HLocation l);
	public boolean isChestShopSignBlock(HLocation l);
	public boolean isChestShopChest(HLocation l);
	public boolean isPartOfChestShop(HLocation l);
	//public ChestShop getChestShop(HLocation location);
	public HSign getSign(HLocation location);
	public void setSign(HSign sign);
	public HBlock getAttachedBlock(HSign sign);
	public boolean isChest(HLocation l);
	public boolean canHoldChestShopSign(HLocation l);
	
	
	public HItem dropItemDisplay(HLocation location, HItemStack item);
	public void removeItem(HItem item);
	public void clearNearbyNonDisplayItems(HItem item, double radius);
	public void zeroVelocity(HItem item);
	public HBlock getFirstNonAirBlockInColumn(HLocation location);
	public boolean canFall(HBlock block);
	
	
	public FrameShopHandler getFrameShopHandler();
	
}
