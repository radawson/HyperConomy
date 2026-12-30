package org.clockworx.hyperconomy.currency;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.clockworx.hyperconomy.currency.ItemMatchSettings.MatchMode;
import org.junit.jupiter.api.Test;

/**
 * Verifies vanilla material matching and custom-item matching for ids such as
 * {@code cotr:coin}.
 */
public class ItemCurrencyMatcherTest {

	@Test
	public void vanillaGoldNuggetMatchesMaterialOnly() {
		ItemCurrencyMatcher matcher = new ItemCurrencyMatcher(ItemMatchSettings.vanilla("minecraft:gold_nugget"));
		assertTrue(matcher.matches(new ItemIdentity("minecraft:gold_nugget", null, null, null, 3)));
		assertFalse(matcher.matches(new ItemIdentity("minecraft:gold_ingot", null, null, null, 1)));
		assertEquals(3, matcher.valueOf(new ItemIdentity("minecraft:gold_nugget", null, null, null, 3)));
	}

	@Test
	public void customCoinMatchesItemModelOrPdc() {
		ItemMatchSettings settings = new ItemMatchSettings("cotr:coin", MatchMode.AUTO, "cotr:coin", "cotr:coin",
				"GOLD_NUGGET", null, null, 1, "auto");
		ItemCurrencyMatcher matcher = new ItemCurrencyMatcher(settings);

		assertTrue(matcher.matches(new ItemIdentity("minecraft:gold_nugget", "cotr:coin", null, null, 1)));
		assertTrue(matcher.matches(new ItemIdentity("minecraft:gold_nugget", null, "cotr:coin", null, 2)));
		assertFalse(matcher.matches(new ItemIdentity("minecraft:gold_nugget", null, null, null, 8)));
		assertEquals(2, matcher.valueOf(new ItemIdentity("minecraft:gold_nugget", "cotr:coin", "cotr:coin", null, 2)));
	}

	@Test
	public void pdcMatchModeRequiresTheConfiguredKey() {
		ItemMatchSettings settings = new ItemMatchSettings("cotr:coin", MatchMode.PDC, "cotr:coin", "cotr:coin",
				"GOLD_NUGGET", null, null, 1, "none");
		ItemCurrencyMatcher matcher = new ItemCurrencyMatcher(settings);
		assertTrue(matcher.matches(new ItemIdentity("minecraft:gold_nugget", null, "cotr:coin", null, 1)));
		assertFalse(matcher.matches(new ItemIdentity("minecraft:gold_nugget", "cotr:coin", null, null, 1)));
	}

	@Test
	public void namespacedIdsAreNormalized() {
		assertEquals("minecraft:gold_nugget", ItemMatchSettings.normalizeId("GOLD_NUGGET"));
		assertEquals("cotr:coin", ItemMatchSettings.normalizeId("cotr:coin"));
		assertEquals(MatchMode.CUSTOM_DATA, ItemMatchSettings.parseMode("custom-data"));
	}
}
