package org.clockworx.hyperconomy.economy.location;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/**
 * Resolution order: {@code /seteconomy} override, shop box, WorldGuard region,
 * village, then world economy.
 */
public class LocationEconomyResolverTest {

	private LocationEconomySettings enabledSettings() {
		return new LocationEconomySettings(true, true, true, true, "default",
				LocationEconomySettings.DEFAULT_WORLD_NAME_PATTERN, true, false,
				Map.of("wg-westeros", "Westeros"),
				Map.of("Millbrook", "millbrook-econ"),
				Map.of("creative", "creative-econ"),
				Map.of());
	}

	@Test
	public void setEconomyOverrideBeatsShopRegionVillageAndWorld() {
		LocationEconomyQuery query = new LocationEconomyQuery("sticky", "shop-econ",
				List.of(new RegionCandidate("Saxony", 10, 1000)),
				"Millbrook", "world", "Pinned");
		LocationEconomyMatch match = LocationEconomyResolver.resolve(query, enabledSettings());
		assertEquals("Pinned", match.getEconomy());
		assertEquals(LocationEconomySource.SET, match.getSource());
		assertEquals("Pinned", match.getDetail());
	}

	@Test
	public void shopBoxBeatsRegionVillageAndWorld() {
		LocationEconomyQuery query = new LocationEconomyQuery("sticky", "shop-econ",
				List.of(new RegionCandidate("Saxony", 10, 1000)),
				"Millbrook", "world");
		LocationEconomyMatch match = LocationEconomyResolver.resolve(query, enabledSettings());
		assertEquals("shop-econ", match.getEconomy());
		assertEquals(LocationEconomySource.SHOP, match.getSource());
	}

	@Test
	public void worldGuardBeatsVillageAndWorld() {
		LocationEconomyQuery query = new LocationEconomyQuery("sticky", null,
				List.of(new RegionCandidate("Saxony", 5, 8000)),
				"Millbrook", "world");
		LocationEconomyMatch match = LocationEconomyResolver.resolve(query, enabledSettings());
		assertEquals("Saxony", match.getEconomy());
		assertEquals(LocationEconomySource.WORLDGUARD, match.getSource());
	}

	@Test
	public void villageBeatsWorldWhenNoRegion() {
		LocationEconomyQuery query = new LocationEconomyQuery("sticky", null, List.of(),
				"Eastport", "world");
		LocationEconomyMatch match = LocationEconomyResolver.resolve(query, enabledSettings());
		assertEquals("Eastport", match.getEconomy());
		assertEquals(LocationEconomySource.VILLAGE, match.getSource());
	}

	@Test
	public void worldEconomyIsUsedOutsideCities() {
		LocationEconomyQuery query = new LocationEconomyQuery("Westeros", null, List.of(),
				null, "world_nether");
		LocationEconomyMatch match = LocationEconomyResolver.resolve(query, enabledSettings());
		assertEquals("world:world_nether", match.getEconomy());
		assertEquals(LocationEconomySource.WORLD, match.getSource());
	}

	@Test
	public void globalRegionIsIgnored() {
		LocationEconomyQuery query = new LocationEconomyQuery("sticky", null,
				List.of(new RegionCandidate("__global__", 100, 1_000_000),
						new RegionCandidate("Eastport", 1, 500)),
				null, "world");
		LocationEconomyMatch match = LocationEconomyResolver.resolve(query, enabledSettings());
		assertEquals("Eastport", match.getEconomy());
		assertEquals(LocationEconomySource.WORLDGUARD, match.getSource());
	}

	@Test
	public void highestPriorityRegionWinsOverlap() {
		LocationEconomyQuery query = new LocationEconomyQuery("sticky", null,
				List.of(new RegionCandidate("Kingdom", 1, 50_000),
						new RegionCandidate("Saxony", 10, 2_000)),
				"Millbrook", "world");
		LocationEconomyMatch match = LocationEconomyResolver.resolve(query, enabledSettings());
		assertEquals("Saxony", match.getEconomy());
		assertEquals("Saxony", match.getDetail());
	}

	@Test
	public void regionAndVillageMappingsOverrideDefaultNames() {
		LocationEconomyQuery regionQuery = new LocationEconomyQuery("sticky", null,
				List.of(new RegionCandidate("wg-westeros", 3, 100)),
				null, "world");
		assertEquals("Westeros", LocationEconomyResolver.resolve(regionQuery, enabledSettings()).getEconomy());

		LocationEconomyQuery villageQuery = new LocationEconomyQuery("sticky", null, List.of(),
				"Millbrook", "world");
		assertEquals("millbrook-econ", LocationEconomyResolver.resolve(villageQuery, enabledSettings()).getEconomy());
	}

	@Test
	public void disabledProvidersFallThrough() {
		LocationEconomySettings settings = new LocationEconomySettings(true, false, false, true, "default",
				"world:{world}", true, false, Map.of(), Map.of(), Map.of(), Map.of());
		LocationEconomyQuery query = new LocationEconomyQuery("sticky", null,
				List.of(new RegionCandidate("Saxony", 10, 100)),
				"Millbrook", "resource");
		LocationEconomyMatch match = LocationEconomyResolver.resolve(query, settings);
		assertEquals("world:resource", match.getEconomy());
		assertEquals(LocationEconomySource.WORLD, match.getSource());
	}

	@Test
	public void stickyEconomyIsKeptWhenLocationModeIsDisabled() {
		LocationEconomyQuery query = new LocationEconomyQuery("Saxony", "shop-econ",
				List.of(new RegionCandidate("Westeros", 10, 100)),
				"Millbrook", "world", "Pinned");
		LocationEconomyMatch match = LocationEconomyResolver.resolve(query, LocationEconomySettings.disabled());
		assertEquals("Saxony", match.getEconomy());
		assertEquals(LocationEconomySource.STICKY, match.getSource());
	}

	@Test
	public void worldMappingAndPatternAreApplied() {
		LocationEconomyQuery mapped = new LocationEconomyQuery("sticky", null, List.of(), null, "creative");
		assertEquals("creative-econ", LocationEconomyResolver.resolve(mapped, enabledSettings()).getEconomy());

		LocationEconomySettings patterned = new LocationEconomySettings(true, true, true, true, "default",
				"{world}", true, false, Map.of(), Map.of(), Map.of(), Map.of());
		LocationEconomyQuery query = new LocationEconomyQuery("sticky", null, List.of(), null, "world");
		assertEquals("world", LocationEconomyResolver.resolve(query, patterned).getEconomy());
	}

	@Test
	public void leavingACityReturnsTheWorldEconomy() {
		LocationEconomySettings settings = enabledSettings();
		LocationEconomyQuery inCity = new LocationEconomyQuery("world:world", null,
				List.of(new RegionCandidate("Westeros", 8, 4000)),
				null, "world");
		assertEquals("Westeros", LocationEconomyResolver.resolve(inCity, settings).getEconomy());

		LocationEconomyQuery outside = new LocationEconomyQuery("Westeros", null, List.of(), null, "world");
		LocationEconomyMatch match = LocationEconomyResolver.resolve(outside, settings);
		assertEquals("world:world", match.getEconomy());
		assertEquals(LocationEconomySource.WORLD, match.getSource());
	}

	@Test
	public void unmappedRegionsCanBeDisabledGlobally() {
		LocationEconomySettings settings = new LocationEconomySettings(true, true, true, true, "default",
				LocationEconomySettings.DEFAULT_WORLD_NAME_PATTERN, false, false,
				Map.of("wg-westeros", "Westeros"), Map.of(), Map.of(), Map.of());
		LocationEconomyQuery unmapped = new LocationEconomyQuery("sticky", null,
				List.of(new RegionCandidate("Wilderness", 4, 9000)),
				null, "world");
		LocationEconomyMatch match = LocationEconomyResolver.resolve(unmapped, settings);
		assertEquals("world:world", match.getEconomy());
		assertEquals(LocationEconomySource.WORLD, match.getSource());

		LocationEconomyQuery mapped = new LocationEconomyQuery("sticky", null,
				List.of(new RegionCandidate("wg-westeros", 4, 9000)),
				null, "world");
		assertEquals("Westeros", LocationEconomyResolver.resolve(mapped, settings).getEconomy());
	}

	@Test
	public void unmappedRegionsCanBeDisabledPerWorld() {
		LocationEconomySettings settings = new LocationEconomySettings(true, true, true, true, "default",
				LocationEconomySettings.DEFAULT_WORLD_NAME_PATTERN, true, false,
				Map.of(), Map.of(), Map.of(), Map.of("world_nether", false));
		assertTrue(settings.unmappedRegionsFor("world"));
		assertFalse(settings.unmappedRegionsFor("world_nether"));

		LocationEconomyQuery nether = new LocationEconomyQuery("sticky", null,
				List.of(new RegionCandidate("Fortress", 2, 1000)),
				null, "world_nether");
		LocationEconomyMatch match = LocationEconomyResolver.resolve(nether, settings);
		assertEquals("world:world_nether", match.getEconomy());
		assertEquals(LocationEconomySource.WORLD, match.getSource());

		LocationEconomyQuery overworld = new LocationEconomyQuery("sticky", null,
				List.of(new RegionCandidate("Fortress", 2, 1000)),
				null, "world");
		assertEquals("Fortress", LocationEconomyResolver.resolve(overworld, settings).getEconomy());
	}

	@Test
	public void unnamedVillageIdIsUsedWhenLookupProvidesOne() {
		LocationEconomyQuery query = new LocationEconomyQuery("sticky", null, List.of(),
				"a1b2c3d4-e5f6-7890-abcd-ef1234567890", "world");
		LocationEconomyMatch match = LocationEconomyResolver.resolve(query, enabledSettings());
		assertEquals("a1b2c3d4-e5f6-7890-abcd-ef1234567890", match.getEconomy());
		assertEquals(LocationEconomySource.VILLAGE, match.getSource());
	}

	@Test
	public void unnamedVillagesAreIgnoredWhenLookupReturnsNull() {
		LocationEconomyQuery query = new LocationEconomyQuery("sticky", null, List.of(),
				null, "world");
		LocationEconomyMatch match = LocationEconomyResolver.resolve(query, enabledSettings());
		assertEquals("world:world", match.getEconomy());
		assertEquals(LocationEconomySource.WORLD, match.getSource());
	}

	@Test
	public void defaultWorldPatternIsWorldPrefixed() {
		assertEquals("world:{world}", LocationEconomySettings.DEFAULT_WORLD_NAME_PATTERN);
		assertEquals("world:world_nether",
				LocationEconomyResolver.applyWorldPattern(LocationEconomySettings.DEFAULT_WORLD_NAME_PATTERN, "world_nether"));
		assertEquals("world:whirled",
				LocationEconomyResolver.applyWorldPattern(LocationEconomySettings.DEFAULT_WORLD_NAME_PATTERN, "whirled"));
	}

	@Test
	public void missingWorldNameDoesNotFallBackToLiteralWorld() {
		assertEquals(null, LocationEconomyResolver.applyWorldPattern("world:{world}", null));
		assertEquals(null, LocationEconomyResolver.applyWorldPattern("world:{world}", "  "));
		LocationEconomyQuery query = new LocationEconomyQuery("sticky", null, List.of(), null, null);
		LocationEconomyMatch match = LocationEconomyResolver.resolve(query, enabledSettings());
		assertEquals("sticky", match.getEconomy());
		assertEquals(LocationEconomySource.STICKY, match.getSource());
	}

	@Test
	public void clearingOverrideRestoresLocationHierarchy() {
		LocationEconomyQuery pinned = new LocationEconomyQuery("Pinned", null, List.of(),
				null, "world", "Pinned");
		assertEquals("Pinned", LocationEconomyResolver.resolve(pinned, enabledSettings()).getEconomy());

		LocationEconomyQuery reset = new LocationEconomyQuery("Pinned", null, List.of(),
				null, "world", null);
		LocationEconomyMatch match = LocationEconomyResolver.resolve(reset, enabledSettings());
		assertEquals("world:world", match.getEconomy());
		assertEquals(LocationEconomySource.WORLD, match.getSource());
	}
}
