package org.clockworx.hyperconomy.economy.location;

/**
 * Result of resolving a player's economy from location.
 */
public final class LocationEconomyMatch {

	private final String economy;
	private final LocationEconomySource source;
	private final String detail;

	/**
	 * Creates a match.
	 *
	 * @param economy resolved economy name
	 * @param source which rule produced the economy
	 * @param detail shop, region, village, or world identifier
	 */
	public LocationEconomyMatch(String economy, LocationEconomySource source, String detail) {
		this.economy = economy;
		this.source = source;
		this.detail = detail;
	}

	/**
	 * @return resolved economy name
	 */
	public String getEconomy() {
		return economy;
	}

	/**
	 * @return resolution source
	 */
	public LocationEconomySource getSource() {
		return source;
	}

	/**
	 * @return source identifier such as a region id or village name
	 */
	public String getDetail() {
		return detail;
	}
}
