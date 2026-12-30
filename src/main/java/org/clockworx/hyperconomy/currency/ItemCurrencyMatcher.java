package org.clockworx.hyperconomy.currency;

import org.clockworx.hyperconomy.currency.ItemMatchSettings.MatchMode;

/**
 * Decides whether an item identity is the configured currency.
 *
 * <p>Vanilla ids match on material. Custom ids such as {@code cotr:coin} match
 * on {@code item_model} and/or a PersistentDataContainer key, because those
 * items are often stored as a vanilla fallback material.
 */
public final class ItemCurrencyMatcher {

	private final ItemMatchSettings settings;

	public ItemCurrencyMatcher(ItemMatchSettings settings) {
		this.settings = settings;
	}

	/**
	 * @param identity item snapshot, or {@code null}
	 * @return {@code true} if the item is currency
	 */
	public boolean matches(ItemIdentity identity) {
		if (identity == null || identity.getAmount() <= 0) {
			return false;
		}
		MatchMode mode = settings.getMatchMode();
		if (mode == MatchMode.AUTO) {
			return matchesAuto(identity);
		}
		if (mode == MatchMode.MATERIAL) {
			return materialMatches(identity);
		}
		if (mode == MatchMode.ITEM_MODEL) {
			return itemModelMatches(identity);
		}
		if (mode == MatchMode.PDC || mode == MatchMode.CUSTOM_DATA) {
			return pdcMatches(identity);
		}
		if (mode == MatchMode.CUSTOM_MODEL_DATA) {
			return customModelDataMatches(identity);
		}
		return false;
	}

	/**
	 * @param identity item snapshot
	 * @return currency value of the stack, or {@code 0}
	 */
	public int valueOf(ItemIdentity identity) {
		if (!matches(identity)) {
			return 0;
		}
		return identity.getAmount() * settings.getUnitValue();
	}

	private boolean matchesAuto(ItemIdentity identity) {
		if (settings.getCustomModelData() != null && !customModelDataMatches(identity)) {
			return false;
		}
		if (settings.isVanillaItem() && settings.getItemModel() == null && settings.getPdcKey() == null) {
			return materialMatches(identity);
		}
		if (settings.isVanillaItem()) {
			return materialMatches(identity) && extraMarksMatch(identity);
		}
		// Custom namespaced items: accept item_model, PDC, or an exact material key.
		if (itemModelMatches(identity) || pdcMatches(identity)) {
			return true;
		}
		return settings.getItemId().equals(identity.getMaterialKey());
	}

	private boolean extraMarksMatch(ItemIdentity identity) {
		boolean modelRequired = settings.getItemModel() != null;
		boolean pdcRequired = settings.getPdcKey() != null;
		if (modelRequired && !itemModelMatches(identity)) {
			return false;
		}
		if (pdcRequired && !pdcMatches(identity)) {
			return false;
		}
		return true;
	}

	private boolean materialMatches(ItemIdentity identity) {
		String expected = settings.isVanillaItem() ? settings.getItemId() : settings.getFallbackMaterial();
		return expected.equals(identity.getMaterialKey())
				|| settings.getItemId().equals(identity.getMaterialKey());
	}

	private boolean itemModelMatches(ItemIdentity identity) {
		String expected = settings.getItemModel();
		return expected != null && expected.equals(identity.getItemModel());
	}

	private boolean pdcMatches(ItemIdentity identity) {
		String expected = settings.getPdcKey();
		return expected != null && expected.equals(identity.getPdcKey());
	}

	private boolean customModelDataMatches(ItemIdentity identity) {
		return settings.getCustomModelData() != null
				&& settings.getCustomModelData().equals(identity.getCustomModelData());
	}
}
