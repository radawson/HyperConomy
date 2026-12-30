package org.clockworx.hyperconomy.currency;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;

import org.clockworx.hyperconomy.HyperConomy;
import org.clockworx.hyperconomy.account.HyperPlayer;

/**
 * Bukkit adapter that counts, withdraws, deposits, and creates configured
 * currency items in a player's inventory.
 *
 * <p>Custom items such as {@code cotr:coin} are created through an optional
 * Coin of the Realm hook when that plugin is present. Otherwise a template
 * stack is built from the configured fallback material, item model, and PDC key.
 */
public class BukkitItemCurrency {

	private final HyperConomy hc;
	private final ItemMatchSettings settings;
	private final ItemCurrencyMatcher matcher;

	public BukkitItemCurrency(HyperConomy hc, ItemMatchSettings settings) {
		this.hc = hc;
		this.settings = settings;
		this.matcher = new ItemCurrencyMatcher(settings);
	}

	public ItemMatchSettings getSettings() {
		return settings;
	}

	public boolean isCurrency(ItemStack stack) {
		if (useCotrHook() && cotrIsCoin(stack)) {
			return true;
		}
		return matcher.matches(identify(stack));
	}

	public int count(HyperPlayer hp) {
		Player player = bukkitPlayer(hp);
		if (player == null) {
			return 0;
		}
		int total = 0;
		for (ItemStack stack : allSlots(player.getInventory())) {
			if (isCurrency(stack)) {
				total += stack.getAmount() * settings.getUnitValue();
			}
		}
		return total;
	}

	public WalletResult withdraw(HyperPlayer hp, int amount) {
		Player player = bukkitPlayer(hp);
		if (player == null) {
			return WalletResult.failure(amount, "Player is offline");
		}
		PlayerInventory inventory = player.getInventory();
		ItemStack[] slots = allSlots(inventory);
		CoinSlot[] wallet = toWallet(slots);
		WalletResult result = PhysicalWallet.withdraw(wallet, amount, new int[] {settings.getUnitValue()}, maxStackSize());
		if (!result.isSuccess()) {
			return result;
		}
		applyWallet(inventory, slots, wallet);
		player.updateInventory();
		return result;
	}

	public WalletResult deposit(HyperPlayer hp, int amount) {
		Player player = bukkitPlayer(hp);
		if (player == null) {
			return WalletResult.failure(amount, "Player is offline");
		}
		PlayerInventory inventory = player.getInventory();
		ItemStack[] slots = allSlots(inventory);
		CoinSlot[] wallet = toWallet(slots);
		WalletResult result = PhysicalWallet.deposit(wallet, amount, new int[] {settings.getUnitValue()}, maxStackSize());
		applyWallet(inventory, slots, wallet);
		if (result.getOverflow() > 0) {
			drop(player, result.getOverflow() / Math.max(1, settings.getUnitValue()));
		}
		player.updateInventory();
		return result;
	}

	public void clear(HyperPlayer hp) {
		Player player = bukkitPlayer(hp);
		if (player == null) {
			return;
		}
		PlayerInventory inventory = player.getInventory();
		ItemStack[] slots = allSlots(inventory);
		for (int i = 0; i < slots.length; i++) {
			if (isCurrency(slots[i])) {
				slots[i] = null;
			}
		}
		writeSlots(inventory, slots);
		player.updateInventory();
	}

	public ItemStack createStack(int amount) {
		if (amount <= 0) {
			return null;
		}
		int size = Math.min(maxStackSize(), amount);
		if (useCotrHook()) {
			ItemStack hooked = cotrCreate(size);
			if (hooked != null) {
				return hooked;
			}
		}
		return createTemplate(size);
	}

	public ItemIdentity identify(ItemStack stack) {
		if (stack == null || stack.getType() == Material.AIR || stack.getAmount() <= 0) {
			return null;
		}
		String materialKey = stack.getType().getKey().toString();
		String itemModel = null;
		String pdcKey = null;
		Integer customModelData = null;
		ItemMeta meta = stack.getItemMeta();
		if (meta != null) {
			try {
				if (meta.hasItemModel() && meta.getItemModel() != null) {
					itemModel = meta.getItemModel().toString();
				}
			} catch (Throwable ignored) {
				// Older APIs may not expose item models.
			}
			if (meta.hasCustomModelData()) {
				customModelData = meta.getCustomModelData();
			}
			String expectedPdc = settings.getPdcKey();
			if (expectedPdc != null && hasCustomMark(meta.getPersistentDataContainer(), expectedPdc)) {
				pdcKey = expectedPdc;
			}
			if (pdcKey == null && expectedPdc != null && hasCustomDataComponent(stack, expectedPdc)) {
				pdcKey = expectedPdc;
			}
		}
		return new ItemIdentity(materialKey, itemModel, pdcKey, customModelData, stack.getAmount());
	}

	private ItemStack createTemplate(int amount) {
		Material material = Material.matchMaterial(settings.isVanillaItem() ? settings.getItemId() : settings.getFallbackMaterial());
		if (material == null) {
			material = Material.GOLD_NUGGET;
		}
		ItemStack stack = new ItemStack(material, amount);
		ItemMeta meta = stack.getItemMeta();
		if (meta != null) {
			if (settings.getDisplayName() != null && !settings.getDisplayName().isBlank()) {
				meta.setDisplayName(settings.getDisplayName());
			}
			if (settings.getCustomModelData() != null) {
				meta.setCustomModelData(settings.getCustomModelData());
			}
			String model = settings.getItemModel();
			if (model != null) {
				NamespacedKey modelKey = namespacedKey(model);
				if (modelKey != null) {
					try {
						meta.setItemModel(modelKey);
					} catch (Throwable ignored) {
					}
				}
			}
			String pdc = settings.getPdcKey();
			if (pdc != null) {
				NamespacedKey pdcKey = namespacedKey(pdc);
				if (pdcKey != null) {
					meta.getPersistentDataContainer().set(pdcKey, PersistentDataType.BOOLEAN, true);
				}
			}
			stack.setItemMeta(meta);
		}
		return stack;
	}

	private boolean useCotrHook() {
		String hook = settings.getHook();
		if ("none".equals(hook)) {
			return false;
		}
		if ("cotr".equals(hook)) {
			return cotrPlugin() != null;
		}
		return "cotr:coin".equals(settings.getItemId()) && cotrPlugin() != null;
	}

	private Plugin cotrPlugin() {
		Plugin plugin = Bukkit.getPluginManager().getPlugin("CoinOfTheRealm");
		if (plugin != null && plugin.isEnabled()) {
			return plugin;
		}
		return null;
	}

	private boolean cotrIsCoin(ItemStack stack) {
		if (stack == null) {
			return false;
		}
		try {
			Plugin plugin = cotrPlugin();
			if (plugin == null) {
				return false;
			}
			RegisteredServiceProvider<?> registration = Bukkit.getServicesManager()
					.getRegistration(Class.forName("org.clockworx.cotr.api.CotrCoins", true, plugin.getClass().getClassLoader()));
			if (registration != null) {
				Object api = registration.getProvider();
				Object result = api.getClass().getMethod("isCoin", ItemStack.class).invoke(api, stack);
				return Boolean.TRUE.equals(result);
			}
			Class<?> coinItem = Class.forName("org.clockworx.cotr.item.CoinItem", true, plugin.getClass().getClassLoader());
			Object result = coinItem.getMethod("isCoin", ItemStack.class).invoke(null, stack);
			return Boolean.TRUE.equals(result);
		} catch (Throwable t) {
			return false;
		}
	}

	private ItemStack cotrCreate(int amount) {
		try {
			Plugin plugin = cotrPlugin();
			if (plugin == null) {
				return null;
			}
			RegisteredServiceProvider<?> registration = Bukkit.getServicesManager()
					.getRegistration(Class.forName("org.clockworx.cotr.api.CotrCoins", true, plugin.getClass().getClassLoader()));
			if (registration != null) {
				Object api = registration.getProvider();
				return (ItemStack) api.getClass().getMethod("createCoinStack", int.class).invoke(api, amount);
			}
			Class<?> coinItem = Class.forName("org.clockworx.cotr.item.CoinItem", true, plugin.getClass().getClassLoader());
			return (ItemStack) coinItem.getMethod("createCoin", int.class).invoke(null, amount);
		} catch (Throwable t) {
			hc.getMC().logSevere("[HyperConomy] Coin of the Realm hook failed to create a coin: " + t.getMessage());
			return null;
		}
	}

	private CoinSlot[] toWallet(ItemStack[] slots) {
		CoinSlot[] wallet = new CoinSlot[slots.length];
		for (int i = 0; i < slots.length; i++) {
			ItemStack stack = slots[i];
			if (stack == null || stack.getType() == Material.AIR || stack.getAmount() <= 0) {
				wallet[i] = CoinSlot.empty(maxStackSize());
			} else if (isCurrency(stack)) {
				wallet[i] = CoinSlot.currency(stack.getAmount(), settings.getUnitValue(), Math.max(stack.getMaxStackSize(), 1));
			} else {
				wallet[i] = CoinSlot.occupied();
			}
		}
		return wallet;
	}

	private void applyWallet(PlayerInventory inventory, ItemStack[] original, CoinSlot[] wallet) {
		ItemStack[] updated = new ItemStack[original.length];
		for (int i = 0; i < original.length; i++) {
			CoinSlot slot = wallet[i];
			if (slot == null || slot.isEmpty()) {
				updated[i] = original[i] != null && isCurrency(original[i]) ? null : original[i];
			} else if (slot.isCurrency()) {
				ItemStack created = createStack(slot.getCount());
				updated[i] = created;
			} else {
				updated[i] = original[i];
			}
		}
		writeSlots(inventory, updated);
	}

	private ItemStack[] allSlots(PlayerInventory inventory) {
		ItemStack[] storage = inventory.getStorageContents();
		ItemStack offhand = inventory.getItemInOffHand();
		ItemStack[] slots = new ItemStack[storage.length + 1];
		System.arraycopy(storage, 0, slots, 0, storage.length);
		slots[storage.length] = offhand;
		return slots;
	}

	private void writeSlots(PlayerInventory inventory, ItemStack[] slots) {
		ItemStack[] storage = new ItemStack[slots.length - 1];
		System.arraycopy(slots, 0, storage, 0, storage.length);
		inventory.setStorageContents(storage);
		inventory.setItemInOffHand(slots[slots.length - 1]);
	}

	private void drop(Player player, int amount) {
		int remaining = amount;
		int stackLimit = maxStackSize();
		while (remaining > 0) {
			int size = Math.min(stackLimit, remaining);
			ItemStack stack = createStack(size);
			if (stack != null) {
				player.getWorld().dropItemNaturally(player.getLocation(), stack);
			}
			remaining -= size;
		}
		player.sendMessage("Inventory full: " + amount + " currency dropped at your feet.");
	}

	private int maxStackSize() {
		ItemStack sample = createTemplate(1);
		if (sample != null) {
			return Math.max(1, sample.getMaxStackSize());
		}
		return 64;
	}

	private Player bukkitPlayer(HyperPlayer hp) {
		if (hp == null) {
			return null;
		}
		return Bukkit.getPlayer(hp.getName());
	}

	private static boolean hasCustomMark(PersistentDataContainer container, String expectedPdc) {
		NamespacedKey key = namespacedKey(expectedPdc);
		if (key == null || container == null) {
			return false;
		}
		return container.has(key, PersistentDataType.BOOLEAN)
				|| container.has(key, PersistentDataType.STRING)
				|| container.has(key, PersistentDataType.BYTE)
				|| container.has(key, PersistentDataType.INTEGER)
				|| container.has(key);
	}

	/**
	 * Looks for a namespaced custom-data component whose string form contains the
	 * configured key. Coin of the Realm currently marks coins with PDC rather
	 * than {@code minecraft:custom_data}, but other custom items may use either.
	 */
	private static boolean hasCustomDataComponent(ItemStack stack, String expectedPdc) {
		try {
			Object data = stack.getClass().getMethod("getData",
					Class.forName("io.papermc.paper.datacomponent.DataComponentType")).invoke(stack,
					Class.forName("io.papermc.paper.datacomponent.DataComponentTypes").getField("CUSTOM_DATA").get(null));
			return data != null && data.toString().toLowerCase().contains(expectedPdc.toLowerCase());
		} catch (Throwable ignored) {
			return false;
		}
	}

	private static NamespacedKey namespacedKey(String raw) {
		if (raw == null || !raw.contains(":")) {
			return null;
		}
		String[] parts = raw.split(":", 2);
		try {
			return new NamespacedKey(parts[0], parts[1]);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	/**
	 * Creates currency stacks that together equal {@code amount} items.
	 *
	 * @param amount item count
	 * @return stacks of at most 64
	 */
	public List<ItemStack> createStacks(int amount) {
		List<ItemStack> stacks = new ArrayList<ItemStack>();
		int remaining = amount;
		while (remaining > 0) {
			int size = Math.min(maxStackSize(), remaining);
			stacks.add(createStack(size));
			remaining -= size;
		}
		return stacks;
	}
}
