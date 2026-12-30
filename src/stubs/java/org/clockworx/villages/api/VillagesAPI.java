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
}
