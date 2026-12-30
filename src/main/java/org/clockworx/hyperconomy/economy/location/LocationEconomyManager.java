package org.clockworx.hyperconomy.economy.location;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;
import org.clockworx.hyperconomy.HyperConomy;
import org.clockworx.hyperconomy.account.HyperPlayer;
import org.clockworx.hyperconomy.minecraft.HLocation;
import org.clockworx.hyperconomy.bukkit.npc.NpcPlayers;
import org.clockworx.hyperconomy.shop.GlobalShop;
import org.clockworx.hyperconomy.shop.Shop;

/**
 * Applies location-based economies to online players.
 *
 * <p>When {@code economy.location.enabled} is false, this manager leaves the
 * historical sticky player economy unchanged. When enabled, each player's
 * stored economy is rewritten to the shop, WorldGuard region, village, or
 * world economy for their current location, unless {@code /seteconomy} has
 * pinned an override. {@code /seteconomy default} clears that override.
 */
public class LocationEconomyManager {

	private final HyperConomy hc;
	private LocationEconomySettings settings;
	private RegionLookup regionLookup;
	private VillageLookup villageLookup;
	private final ConcurrentHashMap<String, Long> pendingCreates = new ConcurrentHashMap<String, Long>();
	private static final long CREATE_RETRY_MS = 30_000L;
	private final ConcurrentHashMap<String, LocationEconomyMatch> lastMatches = new ConcurrentHashMap<String, LocationEconomyMatch>();

	/**
	 * Creates a manager and loads configuration plus optional plugin hooks.
	 *
	 * @param hc HyperConomy instance
	 */
	public LocationEconomyManager(HyperConomy hc) {
		this.hc = hc;
		reload();
	}

	/**
	 * Reloads config and re-detects WorldGuard and Villages.
	 */
	public void reload() {
		NpcPlayers.reload(hc);
		settings = LocationEconomyConfig.load(hc);
		regionLookup = null;
		villageLookup = null;
		pendingCreates.clear();
		if (settings.isEnabled() && settings.isWorldGuard()) {
			Plugin worldGuard = Bukkit.getPluginManager().getPlugin("WorldGuard");
			if (worldGuard != null && worldGuard.isEnabled()) {
				regionLookup = new WorldGuardRegionLookup();
				hc.getMC().logInfo("[HyperConomy] Location economies: WorldGuard hook enabled.");
			}
		}
		if (settings.isEnabled() && settings.isVillages()) {
			Plugin villages = Bukkit.getPluginManager().getPlugin("Villages");
			if (villages != null && villages.isEnabled()) {
				try {
					Class.forName("org.clockworx.villages.api.VillagesAPI", false,
							villages.getClass().getClassLoader());
					villageLookup = new VillagesServiceLookup();
					hc.getMC().logInfo("[HyperConomy] Location economies: Villages hook enabled.");
				} catch (Throwable missingApi) {
					hc.getMC().logInfo("[HyperConomy] Villages is installed but VillagesAPI is missing. "
							+ "Village location economies are skipped until Villages is updated.");
				}
			}
		}
		if (settings.isEnabled()) {
			ensureLoadedWorldEconomies();
			hc.getMC().logInfo("[HyperConomy] Location economies enabled. Pattern: " + settings.getWorldNamePattern());
		}
	}

	/**
	 * @return {@code true} when location mode is enabled
	 */
	public boolean isEnabled() {
		return settings != null && settings.isEnabled();
	}

	/**
	 * @return current settings snapshot
	 */
	public LocationEconomySettings getSettings() {
		return settings;
	}

	/**
	 * Resolves and, when location mode is on, stores the player's economy.
	 *
	 * @param hp player
	 * @return resolved match
	 */
	public LocationEconomyMatch apply(HyperPlayer hp) {
		LocationEconomyMatch match = resolve(hp);
		if (hp == null || match == null) {
			return match;
		}
		if (hc.getMC() != null && (hc.getMC().isNpc(hp.getName())
				|| (hp.getUUID() != null && hc.getMC().isNpc(hp.getUUID())))) {
			return match;
		}
		lastMatches.put(hp.getName().toLowerCase(), match);
		if (isEnabled() && match.getEconomy() != null
				&& (hp.getEconomy() == null || !hp.getEconomy().equalsIgnoreCase(match.getEconomy()))) {
			if (hc.getDataManager() != null && hc.getDataManager().economyExists(match.getEconomy())) {
				hp.setEconomy(match.getEconomy());
			}
		}
		return match;
	}

	/**
	 * Resolves the economy for a player without requiring a stored change.
	 *
	 * @param hp player
	 * @return resolved match
	 */
	public LocationEconomyMatch resolve(HyperPlayer hp) {
		if (hp == null) {
			return new LocationEconomyMatch("default", LocationEconomySource.STICKY, null);
		}
		if (hc.getMC() != null && (hc.getMC().isNpc(hp.getName())
				|| (hp.getUUID() != null && hc.getMC().isNpc(hp.getUUID())))) {
			return new LocationEconomyMatch(hp.getEconomy() == null ? "default" : hp.getEconomy(),
					LocationEconomySource.STICKY, null);
		}
		HLocation location = hp.getLocation();
		String liveWorld = location == null ? null : location.getWorld();
		String worldName = LocationWorldNames.resolve(liveWorld, hp.getWorld());
		if (worldName == null) {
			hc.getMC().logInfo("[HyperConomy] Could not determine the world for player '" + hp.getName()
					+ "'. Location economy was not switched.");
		}
		int x = location == null ? 0 : location.getBlockX();
		int y = location == null ? 0 : location.getBlockY();
		int z = location == null ? 0 : location.getBlockZ();

		String shopEconomy = null;
		if (hc.getHyperShopManager() != null) {
			Shop shop = hc.getHyperShopManager().getShop(hp);
			if (shop != null && !(shop instanceof GlobalShop)) {
				shopEconomy = shop.getEconomy();
			}
		}

		List<RegionCandidate> regions = new ArrayList<RegionCandidate>();
		if (isEnabled() && regionLookup != null && worldName != null) {
			regions = regionLookup.findRegions(worldName, x, y, z);
		}
		String villageName = null;
		if (isEnabled() && villageLookup != null && worldName != null) {
			boolean includeUnnamed = settings != null && settings.isUnnamedVillages();
			villageName = villageLookup.findVillageName(worldName, x, y, z, includeUnnamed);
		}

		LocationEconomyQuery query = new LocationEconomyQuery(hp.getEconomy(), shopEconomy, regions, villageName,
				worldName, hp.getEconomyOverride());
		LocationEconomyMatch match = LocationEconomyResolver.resolve(query, settings);
		if (!isEnabled()) {
			return match;
		}
		String economy = ensureEconomy(match.getEconomy(), hp.getEconomy());
		if (economy != null && !economy.equals(match.getEconomy())) {
			return new LocationEconomyMatch(economy, match.getSource(), match.getDetail());
		}
		return match;
	}

	/**
	 * Recomputes economies for every online player. Called from the shop-check task.
	 */
	public void updateOnlinePlayers() {
		if (!isEnabled() || hc.getMC() == null) {
			return;
		}
		for (HyperPlayer hp : hc.getMC().getOnlinePlayers()) {
			if (hp != null && (hc.getMC() == null || !hc.getMC().isNpc(hp.getName()))) {
				apply(hp);
			}
		}
	}

	/**
	 * Returns the last resolved match for debugging commands.
	 *
	 * @param hp player
	 * @return last match, resolving now if needed
	 */
	public LocationEconomyMatch getLastMatch(HyperPlayer hp) {
		if (hp == null) {
			return resolve(null);
		}
		LocationEconomyMatch cached = lastMatches.get(hp.getName().toLowerCase());
		if (cached != null && isEnabled()) {
			return apply(hp);
		}
		return resolve(hp);
	}

	/**
	 * Ensures a world economy exists for a newly loaded world.
	 *
	 * @param worldName Minecraft world name
	 */
	public void ensureWorldEconomy(String worldName) {
		if (!isEnabled() || worldName == null || worldName.isBlank()) {
			return;
		}
		String mapped = settings.getWorldEconomies().get(worldName);
		String economy = mapped != null ? mapped : LocationEconomyResolver.applyWorldPattern(settings.getWorldNamePattern(), worldName);
		if (economy == null || economy.isBlank()) {
			hc.getMC().logInfo("[HyperConomy] Could not build a world economy name for world '" + worldName + "'.");
			return;
		}
		ensureEconomy(economy, null);
	}

	private void ensureLoadedWorldEconomies() {
		try {
			for (World world : Bukkit.getWorlds()) {
				if (world != null) {
					ensureWorldEconomy(world.getName());
				}
			}
		} catch (Throwable ignored) {
			// Tests and early startup may not have a Bukkit server.
		}
	}

	/**
	 * Returns an existing economy name, creating it from the template when configured.
	 * Until creation finishes, {@code fallback} is returned so banks are not written
	 * against the template economy.
	 *
	 * @param economy desired economy name
	 * @return usable economy name
	 */
	public String ensureEconomy(String economy) {
		return ensureEconomy(economy, null);
	}

	/**
	 * Returns an existing economy name, creating it from the template when configured.
	 *
	 * @param economy desired economy name
	 * @param fallback economy to keep until creation finishes, or {@code null}
	 * @return usable economy name
	 */
	public String ensureEconomy(String economy, String fallback) {
		if (!isEnabled()) {
			return economy;
		}
		if (economy == null || economy.isBlank() || hc.getDataManager() == null) {
			return fallbackOrTemplate(fallback);
		}
		String key = economy.toLowerCase();
		if (hc.getDataManager().economyExists(economy)) {
			pendingCreates.remove(key);
			return hc.getDataManager().getEconomy(economy).getName();
		}
		long now = System.currentTimeMillis();
		Long started = pendingCreates.get(key);
		boolean retry = started == null || now - started >= CREATE_RETRY_MS;
		if (settings != null && settings.isAutoCreate() && retry) {
			pendingCreates.put(key, now);
			String template = settings.getTemplate();
			if (!hc.getDataManager().economyExists(template)) {
				template = "default";
			}
			hc.getMC().logInfo("[HyperConomy] Creating location economy '" + economy + "' from template '" + template + "'.");
			hc.getDataManager().createNewEconomy(economy, template, false);
		}
		if (hc.getDataManager().economyExists(economy)) {
			pendingCreates.remove(key);
			return hc.getDataManager().getEconomy(economy).getName();
		}
		return fallbackOrTemplate(fallback);
	}

	private String fallbackOrTemplate(String fallback) {
		if (fallback != null && !fallback.isBlank() && hc.getDataManager() != null
				&& hc.getDataManager().economyExists(fallback)) {
			return fallback;
		}
		if (settings != null && hc.getDataManager() != null
				&& hc.getDataManager().economyExists(settings.getTemplate())) {
			return settings.getTemplate();
		}
		return "default";
	}
}
