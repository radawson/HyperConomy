package org.clockworx.hyperconomy.economy.location;

/**
 * Where a resolved player economy came from.
 */
public enum LocationEconomySource {
	/** Legacy sticky player economy, used when location mode is disabled. */
	STICKY,
	/** Manual {@code /seteconomy} override that beats the location hierarchy. */
	SET,
	/** Explicit HyperConomy shop box. */
	SHOP,
	/** WorldGuard region. */
	WORLDGUARD,
	/** Villages plugin village. */
	VILLAGE,
	/** Per-Minecraft-world default economy. */
	WORLD
}
