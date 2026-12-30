package org.clockworx.hyperconomy.economy.location;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.clockworx.hyperconomy.HyperConomy;

import regalowl.simpledatalib.file.FileConfiguration;

/**
 * Loads {@code economy.location} settings from HyperConomy's config.
 *
 * <p>SimpleDataLib cannot list nested map keys, so mapping tables and per-world
 * flags are read with Bukkit's YAML loader from the same {@code config.yml} file.
 */
public final class LocationEconomyConfig {

	private LocationEconomyConfig() {
	}

	/**
	 * Reads location settings, applying documented defaults for missing keys.
	 *
	 * @param hc HyperConomy instance
	 * @return settings snapshot
	 */
	public static LocationEconomySettings load(HyperConomy hc) {
		FileConfiguration config = hc.getConf();
		boolean enabled = config.isSet("economy.location.enabled") && config.getBoolean("economy.location.enabled");
		boolean worldGuard = !config.isSet("economy.location.worldguard") || config.getBoolean("economy.location.worldguard");
		boolean villages = !config.isSet("economy.location.villages") || config.getBoolean("economy.location.villages");
		boolean autoCreate = !config.isSet("economy.location.auto-create") || config.getBoolean("economy.location.auto-create");
		boolean unmappedRegions = !config.isSet("economy.location.unmapped-regions")
				|| config.getBoolean("economy.location.unmapped-regions");
		boolean unnamedVillages = config.isSet("economy.location.unnamed-villages")
				&& config.getBoolean("economy.location.unnamed-villages");
		String template = config.getString("economy.location.template");
		if (template == null || template.isBlank()) {
			template = "default";
		}
		String pattern = config.getString("economy.location.world-name-pattern");
		if (pattern == null || pattern.isBlank()) {
			pattern = LocationEconomySettings.DEFAULT_WORLD_NAME_PATTERN;
		}

		Map<String, String> regionEconomies = readMap(hc, "economy.location.region-economies");
		Map<String, String> villageEconomies = readMap(hc, "economy.location.village-economies");
		Map<String, String> worldEconomies = readMap(hc, "economy.location.world-economies");
		Map<String, Boolean> worldUnmappedRegions = readWorldUnmappedRegions(hc);
		return new LocationEconomySettings(enabled, worldGuard, villages, autoCreate, template, pattern,
				unmappedRegions, unnamedVillages, regionEconomies, villageEconomies, worldEconomies,
				worldUnmappedRegions);
	}

	private static Map<String, String> readMap(HyperConomy hc, String path) {
		Map<String, String> values = new LinkedHashMap<String, String>();
		try {
			YamlConfiguration yaml = loadYaml(hc);
			if (yaml == null) {
				return values;
			}
			ConfigurationSection section = yaml.getConfigurationSection(path);
			if (section == null) {
				return values;
			}
			for (String key : section.getKeys(false)) {
				String value = section.getString(key);
				if (key != null && value != null && !value.isBlank()) {
					values.put(key, value);
				}
			}
		} catch (Exception e) {
			hc.gSDL().getErrorWriter().writeError(e);
		}
		return values;
	}

	/**
	 * Reads {@code economy.location.worlds.<world>.unmapped-regions} overrides.
	 *
	 * @param hc HyperConomy instance
	 * @return world name to unmapped-region flag
	 */
	private static Map<String, Boolean> readWorldUnmappedRegions(HyperConomy hc) {
		Map<String, Boolean> values = new LinkedHashMap<String, Boolean>();
		try {
			YamlConfiguration yaml = loadYaml(hc);
			if (yaml == null) {
				return values;
			}
			ConfigurationSection worlds = yaml.getConfigurationSection("economy.location.worlds");
			if (worlds == null) {
				return values;
			}
			for (String world : worlds.getKeys(false)) {
				ConfigurationSection section = worlds.getConfigurationSection(world);
				if (world != null && section != null && section.isSet("unmapped-regions")) {
					values.put(world, section.getBoolean("unmapped-regions"));
				}
			}
		} catch (Exception e) {
			hc.gSDL().getErrorWriter().writeError(e);
		}
		return values;
	}

	private static YamlConfiguration loadYaml(HyperConomy hc) {
		File file = new File(hc.getFolderPath(), "config.yml");
		if (!file.exists()) {
			return null;
		}
		return YamlConfiguration.loadConfiguration(file);
	}
}
