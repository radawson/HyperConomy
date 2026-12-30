package org.clockworx.hyperconomy.bukkit.npc;

import org.bukkit.entity.Entity;

import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.NPCRegistry;

/**
 * Citizens API calls isolated so HyperConomy can load when Citizens is absent.
 * This class is referenced only after the Citizens plugin is present.
 */
final class CitizensNpcHook {

	private CitizensNpcHook() {
	}

	/**
	 * @param entity entity to test
	 * @return {@code true} when Citizens treats the entity as an NPC
	 */
	static boolean isNpc(Entity entity) {
		if (entity == null || !CitizensAPI.hasImplementation()) {
			return false;
		}
		NPCRegistry registry = CitizensAPI.getNPCRegistry();
		return registry != null && registry.isNPC(entity);
	}
}
