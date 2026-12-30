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
 * <p>SimpleDataLib cannot list nested map keys, so mapping tables are read
 * with Bukkit's YAML loader from the same {@code config.yml} file.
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
		String template = config.getString("economy.location.template");
		if (template == null || template.isBlank()) {
			template = "default";
		}
		String pattern = config.getString("economy.location.world-name-pattern");
		if (pattern == null || pattern.isBlank()) {
			pattern = "{world}";
		}

		Map<String, String> regionEconomies = readMap(hc, "economy.location.region-economies");
		Map<String, String> villageEconomies = readMap(hc, "economy.location.village-economies");
		Map<String, String> worldEconomies = readMap(hc, "economy.location.world-economies");
		return new LocationEconomySettings(enabled, worldGuard, villages, autoCreate, template, pattern,
				regionEconomies, villageEconomies, worldEconomies);
	}

	private static Map<String, String> readMap(HyperConomy hc, String path) {
		Map<String, String> values = new LinkedHashMap<String, String>();
		try {
			File file = new File(hc.getFolderPath(), "config.yml");
			if (!file.exists()) {
				return values;
			}
			YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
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
}
