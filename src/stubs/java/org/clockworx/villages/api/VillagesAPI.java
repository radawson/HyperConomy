package org.clockworx.villages.api;

/**
 * Compile-only stub of the Villages public API.
 *
 * <p>The real interface is provided at runtime by the Villages plugin.
 * This stub is not packaged in the HyperConomy jar.
 */
public interface VillagesAPI {

	/**
	 * Returns the name of the named village containing the block, or {@code null}.
	 *
	 * @param worldName world name
	 * @param x block X
	 * @param y block Y
	 * @param z block Z
	 * @return village name, or {@code null}
	 */
	String getVillageNameAt(String worldName, int x, int y, int z);

	/**
	 * Returns the village identifier containing the block.
	 *
	 * <p>Named villages return their name. When {@code includeUnnamed} is true,
	 * unnamed villages return their UUID. Older Villages builds may omit this
	 * overload; HyperConomy then falls back to named-only lookup.
	 *
	 * @param worldName world name
	 * @param x block X
	 * @param y block Y
	 * @param z block Z
	 * @param includeUnnamed whether unnamed villages should be returned
	 * @return village name or UUID, or {@code null}
	 */
	default String getVillageNameAt(String worldName, int x, int y, int z, boolean includeUnnamed) {
		return getVillageNameAt(worldName, x, y, z);
	}

	/**
	 * Returns the village UUID and name containing the block, or {@code null}.
	 *
	 * @param worldName world name
	 * @param x block X
	 * @param y block Y
	 * @param z block Z
	 * @return village identity, or {@code null}
	 */
	default VillagePresence getVillageAt(String worldName, int x, int y, int z) {
		return null;
	}
}
