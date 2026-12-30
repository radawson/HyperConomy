package org.clockworx.hyperconomy.bukkit.npc;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Optional name and UUID fallback for NPC plugins that do not set Citizens
 * {@code NPC} metadata.
 */
public final class NpcIgnoreList {

	private final Set<String> names;
	private final Set<String> uuids;

	/**
	 * Creates an ignore list.
	 *
	 * @param names NPC names, case-insensitive
	 * @param uuids NPC UUID strings
	 */
	public NpcIgnoreList(Collection<String> names, Collection<String> uuids) {
		this.names = normalizeNames(names);
		this.uuids = normalizeUuids(uuids);
	}

	/**
	 * @return empty ignore list
	 */
	public static NpcIgnoreList empty() {
		return new NpcIgnoreList(Set.of(), Set.of());
	}

	/**
	 * @param name player or NPC name
	 * @return {@code true} when the name is listed
	 */
	public boolean containsName(String name) {
		return name != null && names.contains(name.toLowerCase(Locale.ROOT));
	}

	/**
	 * @param uuid player or NPC UUID
	 * @return {@code true} when the UUID is listed
	 */
	public boolean containsUuid(UUID uuid) {
		return uuid != null && uuids.contains(uuid.toString().toLowerCase(Locale.ROOT));
	}

	/**
	 * @param uuid UUID string
	 * @return {@code true} when the UUID is listed
	 */
	public boolean containsUuid(String uuid) {
		return uuid != null && uuids.contains(uuid.trim().toLowerCase(Locale.ROOT));
	}

	private static Set<String> normalizeNames(Collection<String> values) {
		if (values == null || values.isEmpty()) {
			return Set.of();
		}
		Set<String> normalized = new LinkedHashSet<String>();
		for (String value : values) {
			if (value != null && !value.isBlank()) {
				normalized.add(value.trim().toLowerCase(Locale.ROOT));
			}
		}
		return Collections.unmodifiableSet(normalized);
	}

	private static Set<String> normalizeUuids(Collection<String> values) {
		if (values == null || values.isEmpty()) {
			return Set.of();
		}
		Set<String> normalized = new LinkedHashSet<String>();
		for (String value : values) {
			if (value != null && !value.isBlank()) {
				normalized.add(value.trim().toLowerCase(Locale.ROOT));
			}
		}
		return Collections.unmodifiableSet(normalized);
	}
}
