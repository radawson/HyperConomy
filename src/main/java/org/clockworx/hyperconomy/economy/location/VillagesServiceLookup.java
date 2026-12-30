package org.clockworx.hyperconomy.economy.location;

import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.clockworx.villages.api.VillagesAPI;

/**
 * Soft Villages hook using Bukkit's ServicesManager.
 *
 * <p>This class is loaded only when the Villages plugin is present. It expects
 * Villages to register {@link VillagesAPI}. No reflection is used.
 */
public final class VillagesServiceLookup implements VillageLookup {

	private boolean warnedMissingApi;

	@Override
	public String findVillageName(String worldName, int x, int y, int z, boolean includeUnnamed) {
		RegisteredServiceProvider<VillagesAPI> registration =
				Bukkit.getServicesManager().getRegistration(VillagesAPI.class);
		if (registration == null || registration.getProvider() == null) {
			if (!warnedMissingApi) {
				warnedMissingApi = true;
				Bukkit.getLogger().warning("[HyperConomy] Villages is installed but VillagesAPI is not registered. "
						+ "Update Villages to a build that provides org.clockworx.villages.api.VillagesAPI.");
			}
			return null;
		}
		try {
			org.clockworx.villages.api.VillagePresence presence =
					registration.getProvider().getVillageAt(worldName, x, y, z);
			if (presence != null) {
				if (presence.hasName()) {
					return presence.getName();
				}
				if (includeUnnamed && presence.getId() != null) {
					return presence.getId().toString();
				}
				return null;
			}
		} catch (Throwable ignored) {
			// Older Villages builds may not provide getVillageAt.
		}
		try {
			return registration.getProvider().getVillageNameAt(worldName, x, y, z, includeUnnamed);
		} catch (Throwable ignored) {
			try {
				return registration.getProvider().getVillageNameAt(worldName, x, y, z);
			} catch (Throwable ignoredAgain) {
				return null;
			}
		}
	}
}
