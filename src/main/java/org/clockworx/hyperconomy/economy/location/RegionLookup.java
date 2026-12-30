package org.clockworx.hyperconomy.economy.location;

import java.util.List;

/**
 * Looks up WorldGuard (or compatible) regions at a block.
 */
public interface RegionLookup {

	/**
	 * Returns every region containing the block, including {@code __global__}.
	 *
	 * @param worldName world name
	 * @param x block X
	 * @param y block Y
	 * @param z block Z
	 * @return region candidates, never {@code null}
	 */
	List<RegionCandidate> findRegions(String worldName, int x, int y, int z);
}
