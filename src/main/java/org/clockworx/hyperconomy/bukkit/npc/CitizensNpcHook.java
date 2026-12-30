package org.clockworx.hyperconomy.bukkit.npc;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.bukkit.entity.Entity;

import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.NPC;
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

	/**
	 * Matches a Citizens NPC by Citizens UUID, Minecraft UUID, or spawned entity UUID.
	 * Works for despawned NPCs that are no longer Bukkit players.
	 *
	 * @param uuid UUID to test
	 * @return {@code true} when a Citizens NPC owns this UUID
	 */
	static boolean matchesUuid(UUID uuid) {
		if (uuid == null || !CitizensAPI.hasImplementation()) {
			return false;
		}
		for (NPCRegistry registry : registries()) {
			if (registry.getByUniqueId(uuid) != null || registry.getByUniqueIdGlobal(uuid) != null) {
				return true;
			}
			for (NPC npc : registry) {
				if (npc != null && matchesNpcUuid(npc, uuid)) {
					return true;
				}
			}
		}
		return false;
	}

	/**
	 * Matches a Citizens NPC by exact name, including despawned NPCs.
	 *
	 * @param name NPC or player name
	 * @return {@code true} when a Citizens NPC has this name
	 */
	static boolean matchesName(String name) {
		if (name == null || name.isBlank() || !CitizensAPI.hasImplementation()) {
			return false;
		}
		for (NPCRegistry registry : registries()) {
			for (NPC npc : registry) {
				if (npc == null) {
					continue;
				}
				if (equalsIgnoreCase(name, npc.getName()) || equalsIgnoreCase(name, npc.getFullName())) {
					return true;
				}
			}
		}
		return false;
	}

	private static boolean matchesNpcUuid(NPC npc, UUID uuid) {
		if (uuid.equals(npc.getUniqueId())) {
			return true;
		}
		try {
			if (uuid.equals(npc.getMinecraftUniqueId())) {
				return true;
			}
		} catch (Throwable ignored) {
			// Older Citizens builds may not expose a Minecraft UUID.
		}
		Entity entity = npc.getEntity();
		return entity != null && uuid.equals(entity.getUniqueId());
	}

	private static List<NPCRegistry> registries() {
		List<NPCRegistry> registries = new ArrayList<NPCRegistry>();
		addRegistry(registries, CitizensAPI.getNPCRegistry());
		addRegistry(registries, CitizensAPI.getTemporaryNPCRegistry());
		try {
			Iterable<NPCRegistry> all = CitizensAPI.getNPCRegistries();
			if (all != null) {
				for (NPCRegistry registry : all) {
					addRegistry(registries, registry);
				}
			}
		} catch (Throwable ignored) {
			// Some Citizens builds may not expose every registry.
		}
		return registries;
	}

	private static void addRegistry(List<NPCRegistry> registries, NPCRegistry registry) {
		if (registry != null && !registries.contains(registry)) {
			registries.add(registry);
		}
	}

	private static boolean equalsIgnoreCase(String left, String right) {
		return left != null && right != null && left.equalsIgnoreCase(right);
	}
}
