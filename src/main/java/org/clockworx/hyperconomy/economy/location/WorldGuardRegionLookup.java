package org.clockworx.hyperconomy.economy.location;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import com.sk89q.worldguard.protection.regions.RegionQuery;

/**
 * Soft WorldGuard hook. This class is loaded only when WorldGuard is present.
 */
public final class WorldGuardRegionLookup implements RegionLookup {

	@Override
	public List<RegionCandidate> findRegions(String worldName, int x, int y, int z) {
		List<RegionCandidate> regions = new ArrayList<RegionCandidate>();
		if (worldName == null) {
			return regions;
		}
		World world = Bukkit.getWorld(worldName);
		if (world == null) {
			return regions;
		}
		try {
			Location location = new Location(world, x, y, z);
			RegionQuery query = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery();
			ApplicableRegionSet set = query.getApplicableRegions(BukkitAdapter.adapt(location));
			for (ProtectedRegion region : set) {
				if (region == null || region.getId() == null) {
					continue;
				}
				regions.add(new RegionCandidate(region.getId(), region.getPriority(), region.volume()));
			}
		} catch (Throwable ignored) {
			// WorldGuard can throw if a world has no region manager yet.
		}
		return regions;
	}
}
