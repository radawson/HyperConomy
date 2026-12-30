package org.clockworx.hyperconomy.bukkit.npc;

import java.util.UUID;

/**
 * Pure NPC classification used by runtime checks and unit tests.
 *
 * <p>Citizens marks NPC entities with metadata key {@code NPC}. When Citizens is
 * loaded, {@code CitizensAPI.getNPCRegistry().isNPC(entity)} is an additional
 * check. Name and UUID lists cover other NPC plugins.
 */
public final class NpcRules {

	private NpcRules() {
	}

	/**
	 * @param hasNpcMetadata {@code true} when the entity has {@code NPC} metadata
	 * @param citizensNpc {@code true} when Citizens reports the entity as an NPC
	 * @param name entity name
	 * @param uuid entity UUID
	 * @param ignoreList optional name/UUID fallback
	 * @return {@code true} when HyperConomy must ignore this entity
	 */
	public static boolean isNpc(boolean hasNpcMetadata, boolean citizensNpc, String name, UUID uuid,
			NpcIgnoreList ignoreList) {
		if (hasNpcMetadata || citizensNpc) {
			return true;
		}
		if (ignoreList == null) {
			return false;
		}
		return ignoreList.containsName(name) || ignoreList.containsUuid(uuid);
	}
}
