package org.clockworx.hyperconomy.economy.location;

import java.util.List;
import java.util.Map;

/**
 * Resolves a player's economy from location using a fixed priority order.
 *
 * <p>First match wins:
 * <ol>
 *   <li>Manual {@code /seteconomy} override</li>
 *   <li>HyperConomy shop box</li>
 *   <li>Highest-priority WorldGuard region, ignoring {@code __global__}</li>
 *   <li>Village from the Villages plugin</li>
 *   <li>Per-world economy derived from the Minecraft world name</li>
 * </ol>
 *
 * <p>When location mode is disabled, the stored sticky economy is returned.
 * {@code /seteconomy default} clears the override so this hierarchy applies again.
 */
public final class LocationEconomyResolver {

	private LocationEconomyResolver() {
	}

	/**
	 * Resolves the economy for a query.
	 *
	 * @param query location facts
	 * @param settings configuration snapshot
	 * @return resolved economy and source
	 */
	public static LocationEconomyMatch resolve(LocationEconomyQuery query, LocationEconomySettings settings) {
		if (query == null) {
			return new LocationEconomyMatch("default", LocationEconomySource.STICKY, null);
		}
		if (settings == null || !settings.isEnabled()) {
			String sticky = blankToDefault(query.getStickyEconomy());
			return new LocationEconomyMatch(sticky, LocationEconomySource.STICKY, sticky);
		}

		String override = trimToNull(query.getPlayerOverride());
		if (override != null) {
			return new LocationEconomyMatch(override, LocationEconomySource.SET, override);
		}

		String shopEconomy = trimToNull(query.getShopEconomy());
		if (shopEconomy != null) {
			return new LocationEconomyMatch(shopEconomy, LocationEconomySource.SHOP, shopEconomy);
		}

		String worldName = trimToNull(query.getWorldName());
		if (worldName == null) {
			String sticky = blankToDefault(query.getStickyEconomy());
			return new LocationEconomyMatch(sticky, LocationEconomySource.STICKY, sticky);
		}

		if (settings.isWorldGuard()) {
			RegionCandidate region = highestRegion(query.getRegions());
			if (region != null) {
				String mapped = lookupIgnoreCase(settings.getRegionEconomies(), region.getId());
				if (mapped != null) {
					return new LocationEconomyMatch(mapped, LocationEconomySource.WORLDGUARD, region.getId());
				}
				if (settings.unmappedRegionsFor(worldName)) {
					String economy = trimToNull(region.getId());
					if (economy != null) {
						return new LocationEconomyMatch(economy, LocationEconomySource.WORLDGUARD, region.getId());
					}
				}
			}
		}

		if (settings.isVillages()) {
			String villageName = trimToNull(query.getVillageName());
			if (villageName != null) {
				String economy = mappedOrSelf(settings.getVillageEconomies(), villageName);
				if (economy != null) {
					return new LocationEconomyMatch(economy, LocationEconomySource.VILLAGE, villageName);
				}
			}
		}

		String mappedWorld = lookupIgnoreCase(settings.getWorldEconomies(), worldName);
		String worldEconomy = mappedWorld != null ? mappedWorld : applyWorldPattern(settings.getWorldNamePattern(), worldName);
		return new LocationEconomyMatch(worldEconomy, LocationEconomySource.WORLD, worldName);
	}

	/**
	 * Picks the highest-priority non-global region. Equal priority prefers the
	 * smaller volume so a city nested in a kingdom wins.
	 *
	 * @param regions candidate regions
	 * @return winning region, or {@code null}
	 */
	public static RegionCandidate highestRegion(List<RegionCandidate> regions) {
		if (regions == null || regions.isEmpty()) {
			return null;
		}
		RegionCandidate best = null;
		for (RegionCandidate region : regions) {
			if (region == null || isGlobal(region.getId())) {
				continue;
			}
			if (best == null
					|| region.getPriority() > best.getPriority()
					|| (region.getPriority() == best.getPriority() && region.getVolume() < best.getVolume())) {
				best = region;
			}
		}
		return best;
	}

	/**
	 * Builds the per-world economy name from the configured pattern.
	 *
	 * {@code {world}} is Bukkit {@code World#getName()}, not the dimension key.
	 * A missing world name is not replaced with the literal {@code world}.
	 *
	 * @param pattern pattern containing {@code {world}}
	 * @param worldName Minecraft world name from {@code World#getName()}
	 * @return economy name, or {@code null} when the world name is missing
	 */
	public static String applyWorldPattern(String pattern, String worldName) {
		if (worldName == null || worldName.isBlank()) {
			return null;
		}
		String used = pattern == null || pattern.isBlank() ? LocationEconomySettings.DEFAULT_WORLD_NAME_PATTERN : pattern;
		return used.replace("{world}", worldName.trim());
	}

	private static boolean isGlobal(String id) {
		return id != null && "__global__".equalsIgnoreCase(id);
	}

	private static String mappedOrSelf(Map<String, String> mapping, String key) {
		String mapped = lookupIgnoreCase(mapping, key);
		if (mapped != null) {
			return mapped;
		}
		return trimToNull(key);
	}

	private static String lookupIgnoreCase(Map<String, String> mapping, String key) {
		if (mapping == null || key == null) {
			return null;
		}
		if (mapping.containsKey(key)) {
			return trimToNull(mapping.get(key));
		}
		for (Map.Entry<String, String> entry : mapping.entrySet()) {
			if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(key)) {
				return trimToNull(entry.getValue());
			}
		}
		return null;
	}

	private static String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}

	private static String blankToDefault(String value) {
		String trimmed = trimToNull(value);
		return trimmed == null ? "default" : trimmed;
	}
}
