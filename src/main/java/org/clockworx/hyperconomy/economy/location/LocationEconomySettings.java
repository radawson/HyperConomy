package org.clockworx.hyperconomy.economy.location;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Configuration snapshot for location-based economy resolution.
 */
public final class LocationEconomySettings {

	private final boolean enabled;
	private final boolean worldGuard;
	private final boolean villages;
	private final boolean autoCreate;
	private final String template;
	private final String worldNamePattern;
	private final Map<String, String> regionEconomies;
	private final Map<String, String> villageEconomies;
	private final Map<String, String> worldEconomies;

	/**
	 * Creates settings.
	 *
	 * @param enabled whether location mode replaces sticky economies
	 * @param worldGuard whether WorldGuard regions are consulted
	 * @param villages whether Villages villages are consulted
	 * @param autoCreate whether missing economies are created from the template
	 * @param template template economy used when auto-creating
	 * @param worldNamePattern pattern for per-world economies; {@code {world}} is replaced
	 * @param regionEconomies WorldGuard region id to economy overrides
	 * @param villageEconomies village name to economy overrides
	 * @param worldEconomies Minecraft world name to economy overrides
	 */
	public LocationEconomySettings(boolean enabled, boolean worldGuard, boolean villages, boolean autoCreate,
			String template, String worldNamePattern, Map<String, String> regionEconomies,
			Map<String, String> villageEconomies, Map<String, String> worldEconomies) {
		this.enabled = enabled;
		this.worldGuard = worldGuard;
		this.villages = villages;
		this.autoCreate = autoCreate;
		this.template = template == null || template.isBlank() ? "default" : template;
		this.worldNamePattern = worldNamePattern == null || worldNamePattern.isBlank() ? "{world}" : worldNamePattern;
		this.regionEconomies = copyMap(regionEconomies);
		this.villageEconomies = copyMap(villageEconomies);
		this.worldEconomies = copyMap(worldEconomies);
	}

	/**
	 * Settings that preserve historical sticky player economies.
	 *
	 * @return disabled location settings
	 */
	public static LocationEconomySettings disabled() {
		return new LocationEconomySettings(false, true, true, true, "default", "{world}",
				Map.of(), Map.of(), Map.of());
	}

	private static Map<String, String> copyMap(Map<String, String> source) {
		if (source == null || source.isEmpty()) {
			return Map.of();
		}
		return Collections.unmodifiableMap(new LinkedHashMap<String, String>(source));
	}

	/**
	 * @return {@code true} when location mode is enabled
	 */
	public boolean isEnabled() {
		return enabled;
	}

	/**
	 * @return {@code true} when WorldGuard regions are used
	 */
	public boolean isWorldGuard() {
		return worldGuard;
	}

	/**
	 * @return {@code true} when Villages villages are used
	 */
	public boolean isVillages() {
		return villages;
	}

	/**
	 * @return {@code true} when missing economies should be created
	 */
	public boolean isAutoCreate() {
		return autoCreate;
	}

	/**
	 * @return template economy name
	 */
	public String getTemplate() {
		return template;
	}

	/**
	 * @return world economy name pattern
	 */
	public String getWorldNamePattern() {
		return worldNamePattern;
	}

	/**
	 * @return region id to economy overrides
	 */
	public Map<String, String> getRegionEconomies() {
		return regionEconomies;
	}

	/**
	 * @return village name to economy overrides
	 */
	public Map<String, String> getVillageEconomies() {
		return villageEconomies;
	}

	/**
	 * @return world name to economy overrides
	 */
	public Map<String, String> getWorldEconomies() {
		return worldEconomies;
	}
}
