package org.clockworx.hyperconomy.currency;

import java.util.Locale;

/**
 * Parsed item-currency configuration.
 *
 * <p>{@code currency.item} accepts a namespaced id such as
 * {@code minecraft:gold_nugget} or {@code cotr:coin}. Legacy
 * {@code currency.item.material} is still read when the namespaced id is absent.
 */
public final class ItemMatchSettings {

	/**
	 * How an item is recognised as currency.
	 */
	public enum MatchMode {
		AUTO,
		MATERIAL,
		ITEM_MODEL,
		PDC,
		CUSTOM_MODEL_DATA,
		CUSTOM_DATA
	}

	private final String itemId;
	private final MatchMode matchMode;
	private final String itemModel;
	private final String pdcKey;
	private final String fallbackMaterial;
	private final String displayName;
	private final Integer customModelData;
	private final int unitValue;
	private final String hook;

	public ItemMatchSettings(String itemId, MatchMode matchMode, String itemModel, String pdcKey,
			String fallbackMaterial, String displayName, Integer customModelData, int unitValue, String hook) {
		this.itemId = normalizeId(itemId);
		this.matchMode = matchMode == null ? MatchMode.AUTO : matchMode;
		this.itemModel = emptyToNull(itemModel);
		this.pdcKey = emptyToNull(pdcKey);
		this.fallbackMaterial = fallbackMaterial == null || fallbackMaterial.isBlank()
				? "minecraft:gold_nugget" : normalizeId(fallbackMaterial);
		this.displayName = displayName;
		this.customModelData = customModelData;
		this.unitValue = unitValue <= 0 ? 1 : unitValue;
		this.hook = hook == null || hook.isBlank() ? "auto" : hook.toLowerCase(Locale.ROOT);
	}

	/**
	 * Builds settings for a vanilla material with no extra matchers.
	 *
	 * @param material material name or namespaced id
	 * @return vanilla match settings
	 */
	public static ItemMatchSettings vanilla(String material) {
		String id = normalizeId(material);
		return new ItemMatchSettings(id, MatchMode.MATERIAL, null, null, id, null, null, 1, "none");
	}

	public String getItemId() {
		return itemId;
	}

	public MatchMode getMatchMode() {
		return matchMode;
	}

	public String getItemModel() {
		return itemModel != null ? itemModel : (isVanillaItem() ? null : itemId);
	}

	public String getPdcKey() {
		return pdcKey != null ? pdcKey : (isVanillaItem() ? null : itemId);
	}

	public String getFallbackMaterial() {
		return fallbackMaterial;
	}

	public String getDisplayName() {
		return displayName;
	}

	public Integer getCustomModelData() {
		return customModelData;
	}

	public int getUnitValue() {
		return unitValue;
	}

	public String getHook() {
		return hook;
	}

	/**
	 * @return {@code true} if {@link #getItemId()} is a {@code minecraft:} item
	 */
	public boolean isVanillaItem() {
		return itemId.startsWith("minecraft:");
	}

	/**
	 * Normalises a material name or namespaced id.
	 *
	 * @param raw configured value
	 * @return lowercase namespaced id
	 */
	public static String normalizeId(String raw) {
		if (raw == null || raw.isBlank()) {
			return "minecraft:gold_nugget";
		}
		String trimmed = raw.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
		if (trimmed.contains(":")) {
			return trimmed;
		}
		return "minecraft:" + trimmed;
	}

	/**
	 * Parses a match-mode string.
	 *
	 * @param raw configured value
	 * @return the mode, or {@link MatchMode#AUTO} if unknown
	 */
	public static MatchMode parseMode(String raw) {
		if (raw == null || raw.isBlank()) {
			return MatchMode.AUTO;
		}
		try {
			String normalized = raw.trim().toUpperCase(Locale.ROOT).replace('-', '_');
			if ("CUSTOMDATA".equals(normalized) || "NBT".equals(normalized)) {
				return MatchMode.CUSTOM_DATA;
			}
			return MatchMode.valueOf(normalized);
		} catch (IllegalArgumentException e) {
			return MatchMode.AUTO;
		}
	}

	private static String emptyToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		if (trimmed.isEmpty() || "null".equalsIgnoreCase(trimmed)) {
			return null;
		}
		return trimmed.toLowerCase(Locale.ROOT);
	}
}
