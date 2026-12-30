package org.clockworx.hyperconomy.economy.location;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Location facts used to resolve a player's economy.
 *
 * <p>The Bukkit runtime fills this from shop boxes, WorldGuard, and Villages.
 * Unit tests construct it directly.
 */
public final class LocationEconomyQuery {

	private final String stickyEconomy;
	private final String shopEconomy;
	private final List<RegionCandidate> regions;
	private final String villageName;
	private final String worldName;
	private final String playerOverride;

	/**
	 * Creates a query with no manual {@code /seteconomy} override.
	 *
	 * @param stickyEconomy current stored player economy
	 * @param shopEconomy economy of the shop box containing the player, or {@code null}
	 * @param regions WorldGuard regions containing the player
	 * @param villageName village containing the player, or {@code null}
	 * @param worldName Minecraft world name
	 */
	public LocationEconomyQuery(String stickyEconomy, String shopEconomy, List<RegionCandidate> regions,
			String villageName, String worldName) {
		this(stickyEconomy, shopEconomy, regions, villageName, worldName, null);
	}

	/**
	 * Creates a query.
	 *
	 * @param stickyEconomy current stored player economy
	 * @param shopEconomy economy of the shop box containing the player, or {@code null}
	 * @param regions WorldGuard regions containing the player
	 * @param villageName village containing the player, or {@code null}
	 * @param worldName Minecraft world name
	 * @param playerOverride economy pinned by {@code /seteconomy}, or {@code null}
	 */
	public LocationEconomyQuery(String stickyEconomy, String shopEconomy, List<RegionCandidate> regions,
			String villageName, String worldName, String playerOverride) {
		this.stickyEconomy = stickyEconomy;
		this.shopEconomy = shopEconomy;
		this.regions = regions == null ? List.of() : Collections.unmodifiableList(new ArrayList<RegionCandidate>(regions));
		this.villageName = villageName;
		this.worldName = worldName;
		this.playerOverride = playerOverride;
	}

	/**
	 * @return stored player economy
	 */
	public String getStickyEconomy() {
		return stickyEconomy;
	}

	/**
	 * @return shop economy, or {@code null}
	 */
	public String getShopEconomy() {
		return shopEconomy;
	}

	/**
	 * @return WorldGuard regions at the location
	 */
	public List<RegionCandidate> getRegions() {
		return regions;
	}

	/**
	 * @return village name, or {@code null}
	 */
	public String getVillageName() {
		return villageName;
	}

	/**
	 * @return Minecraft world name
	 */
	public String getWorldName() {
		return worldName;
	}

	/**
	 * @return {@code /seteconomy} override, or {@code null} when the player uses the location hierarchy
	 */
	public String getPlayerOverride() {
		return playerOverride;
	}
}
