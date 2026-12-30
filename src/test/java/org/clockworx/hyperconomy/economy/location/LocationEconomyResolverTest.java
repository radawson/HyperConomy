package org.clockworx.hyperconomy.economy.location;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/**
 * Resolution order: shop box, WorldGuard region, village, then world economy.
 */
public class LocationEconomyResolverTest {

	private LocationEconomySettings enabledSettings() {
		return new LocationEconomySettings(true, true, true, true, "default", "{world}",
				Map.of("wg-westeros", "Westeros"),
				Map.of("Millbrook", "millbrook-econ"),
				Map.of("creative", "creative-econ"));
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
		assertEquals("world_nether", match.getEconomy());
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
				"world:{world}", Map.of(), Map.of(), Map.of());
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
				"Millbrook", "world");
		LocationEconomyMatch match = LocationEconomyResolver.resolve(query, LocationEconomySettings.disabled());
		assertEquals("Saxony", match.getEconomy());
		assertEquals(LocationEconomySource.STICKY, match.getSource());
	}

	@Test
	public void worldMappingAndPatternAreApplied() {
		LocationEconomyQuery mapped = new LocationEconomyQuery("sticky", null, List.of(), null, "creative");
		assertEquals("creative-econ", LocationEconomyResolver.resolve(mapped, enabledSettings()).getEconomy());

		LocationEconomySettings patterned = new LocationEconomySettings(true, true, true, true, "default",
				"world:{world}", Map.of(), Map.of(), Map.of());
		LocationEconomyQuery query = new LocationEconomyQuery("sticky", null, List.of(), null, "world");
		assertEquals("world:world", LocationEconomyResolver.resolve(query, patterned).getEconomy());
	}

	@Test
	public void leavingACityReturnsTheWorldEconomy() {
		LocationEconomySettings settings = enabledSettings();
		LocationEconomyQuery inCity = new LocationEconomyQuery("world", null,
				List.of(new RegionCandidate("Westeros", 8, 4000)),
				null, "world");
		assertEquals("Westeros", LocationEconomyResolver.resolve(inCity, settings).getEconomy());

		LocationEconomyQuery outside = new LocationEconomyQuery("Westeros", null, List.of(), null, "world");
		LocationEconomyMatch match = LocationEconomyResolver.resolve(outside, settings);
		assertEquals("world", match.getEconomy());
		assertEquals(LocationEconomySource.WORLD, match.getSource());
	}
}
