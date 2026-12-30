package org.clockworx.hyperconomy.currency;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import org.clockworx.hyperconomy.HyperConomy;

/**
 * Item-based currency provider driven by {@code currency.item}.
 *
 * <p>The configured value may be a vanilla namespaced id such as
 * {@code minecraft:gold_nugget} or a custom id such as {@code cotr:coin}.
 */
public class ItemCurrencyProvider implements CurrencyProvider {

	private final ItemMatchSettings settings;
	private final BukkitItemCurrency itemCurrency;

	/**
	 * Creates a provider for the given match settings.
	 *
	 * @param hc HyperConomy instance
	 * @param settings parsed item settings
	 * @param itemCurrency Bukkit adapter
	 */
	public ItemCurrencyProvider(HyperConomy hc, ItemMatchSettings settings, BukkitItemCurrency itemCurrency) {
		this.settings = settings;
		this.itemCurrency = itemCurrency;
	}

	/**
	 * Legacy constructor used only if something still constructs the provider
	 * directly. Prefer {@link CurrencyManager}.
	 *
	 * @param hc HyperConomy instance
	 */
	public ItemCurrencyProvider(HyperConomy hc) {
		this(hc, ItemMatchSettings.vanilla(hc.getConf().getString("currency.item.material")),
				new BukkitItemCurrency(hc, ItemMatchSettings.vanilla(hc.getConf().getString("currency.item.material"))));
	}

	@Override
	public Material getCurrencyMaterial() {
		Material material = Material.matchMaterial(settings.isVanillaItem() ? settings.getItemId() : settings.getFallbackMaterial());
		return material == null ? Material.GOLD_NUGGET : material;
	}

	@Override
	public String getCurrencyName() {
		if (settings.getDisplayName() != null && !settings.getDisplayName().isBlank()) {
			return settings.getDisplayName();
		}
		return settings.getItemId();
	}

	@Override
	public boolean isItemBased() {
		return true;
	}

	@Override
	public ItemStack createCurrencyItem(int amount) {
		return itemCurrency.createStack(amount);
	}

	@Override
	public int getCurrencyAmount(ItemStack stack) {
		if (!isValidCurrency(stack)) {
			return 0;
		}
		return stack.getAmount() * settings.getUnitValue();
	}

	@Override
	public boolean isValidCurrency(ItemStack stack) {
		return itemCurrency.isCurrency(stack);
	}

	@Override
	public CurrencyType getCurrencyType() {
		return CurrencyType.ITEM;
	}

	@Override
	public Integer getCustomModelData() {
		return settings.getCustomModelData();
	}
}
