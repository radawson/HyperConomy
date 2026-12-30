package org.clockworx.hyperconomy.economy.location;

/**
 * One WorldGuard region that contains a location.
 */
public final class RegionCandidate {

	private final String id;
	private final int priority;
	private final long volume;

	/**
	 * Creates a region candidate.
	 *
	 * @param id WorldGuard region id
	 * @param priority WorldGuard priority; higher wins
	 * @param volume region volume used as a specificity tie-breaker
	 */
	public RegionCandidate(String id, int priority, long volume) {
		this.id = id;
		this.priority = priority;
		this.volume = volume;
	}

	/**
	 * @return WorldGuard region id
	 */
	public String getId() {
		return id;
	}

	/**
	 * @return WorldGuard priority
	 */
	public int getPriority() {
		return priority;
	}

	/**
	 * @return region volume in blocks
	 */
	public long getVolume() {
		return volume;
	}
}
