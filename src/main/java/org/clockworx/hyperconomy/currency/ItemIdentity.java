package org.clockworx.hyperconomy.currency;

/**
 * Bukkit-free snapshot of the fields used to decide whether an item is currency.
 *
 * <p>Coin of the Realm coins, for example, are gold nuggets whose
 * {@code item_model} is {@code cotr:coin} and whose PersistentDataContainer
 * contains the boolean key {@code cotr:coin}.
 */
public final class ItemIdentity {

	private final String materialKey;
	private final String itemModel;
	private final String pdcKey;
	private final Integer customModelData;
	private final int amount;

	/**
	 * Creates an identity snapshot.
	 *
	 * @param materialKey namespaced material key, for example {@code minecraft:gold_nugget}
	 * @param itemModel item_model component, or {@code null}
	 * @param pdcKey matching PDC key if present, or {@code null}
	 * @param customModelData custom model data if present, or {@code null}
	 * @param amount stack size
	 */
	public ItemIdentity(String materialKey, String itemModel, String pdcKey, Integer customModelData, int amount) {
		this.materialKey = materialKey;
		this.itemModel = itemModel;
		this.pdcKey = pdcKey;
		this.customModelData = customModelData;
		this.amount = amount;
	}

	public String getMaterialKey() {
		return materialKey;
	}

	public String getItemModel() {
		return itemModel;
	}

	public String getPdcKey() {
		return pdcKey;
	}

	public Integer getCustomModelData() {
		return customModelData;
	}

	public int getAmount() {
		return amount;
	}
}
