package org.clockworx.hyperconomy.economy.location;

/**
 * Looks up the village containing a block.
 */
public interface VillageLookup {

	/**
	 * Returns the village identifier at the block, or {@code null} if none.
	 *
	 * <p>Named villages return their name. When {@code includeUnnamed} is true,
	 * an unnamed village returns its UUID so the operator can still key an economy
	 * off that village.
	 *
	 * @param worldName world name
	 * @param x block X
	 * @param y block Y
	 * @param z block Z
	 * @param includeUnnamed whether unnamed villages should be returned
	 * @return village name or UUID, or {@code null}
	 */
	String findVillageName(String worldName, int x, int y, int z, boolean includeUnnamed);
}
