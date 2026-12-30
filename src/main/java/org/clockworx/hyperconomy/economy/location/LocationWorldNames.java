package org.clockworx.hyperconomy.economy.location;

/**
 * Chooses the Minecraft world name used for {@code {world}} substitution.
 *
 * <p>{@code {world}} is Bukkit {@code World#getName()}, the legacy Bukkit /
 * level-name string such as {@code whirled}. It is not the dimension key
 * {@code minecraft:overworld}. A missing name is never replaced with the
 * literal {@code world}.
 */
public final class LocationWorldNames {

	private LocationWorldNames() {
	}

	/**
	 * Prefers the live world name, then a stored name, and otherwise returns
	 * {@code null} so callers can log a warning.
	 *
	 * @param liveWorld world name from the player's current Bukkit world
	 * @param storedWorld last stored world name, used only when live data is missing
	 * @return usable world name, or {@code null}
	 */
	public static String resolve(String liveWorld, String storedWorld) {
		String live = trimToNull(liveWorld);
		if (live != null) {
			return live;
		}
		return trimToNull(storedWorld);
	}

	private static String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
