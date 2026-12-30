package org.clockworx.villages.api;

import java.util.UUID;

/**
 * Compile-only stub of the Villages village identity record.
 *
 * <p>The real class is provided at runtime by the Villages plugin.
 * This stub is not packaged in the HyperConomy jar.
 */
public final class VillagePresence {

	private final UUID id;
	private final String name;

	/**
	 * Creates a presence record.
	 *
	 * @param id village UUID
	 * @param name village name, or {@code null} when unnamed
	 */
	public VillagePresence(UUID id, String name) {
		this.id = id;
		this.name = name;
	}

	/**
	 * @return village UUID
	 */
	public UUID getId() {
		return id;
	}

	/**
	 * @return village name, or {@code null} when unnamed
	 */
	public String getName() {
		return name;
	}

	/**
	 * @return {@code true} when a usable village name is present
	 */
	public boolean hasName() {
		return name != null && !name.isBlank();
	}
}
