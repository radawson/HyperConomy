package org.clockworx.hyperconomy.economy.location;

/**
 * Looks up the named village containing a block.
 */
public interface VillageLookup {

	/**
	 * Returns the village name at the block, or {@code null} if none.
	 *
	 * @param worldName world name
	 * @param x block X
	 * @param y block Y
	 * @param z block Z
	 * @return village name, or {@code null}
	 */
	String findVillageName(String worldName, int x, int y, int z);
}
