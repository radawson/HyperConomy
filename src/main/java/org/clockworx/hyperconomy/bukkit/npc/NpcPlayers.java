package org.clockworx.hyperconomy.bukkit.npc;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.clockworx.hyperconomy.HyperConomy;

import regalowl.simpledatalib.file.FileConfiguration;

/**
 * Detects Citizens NPCs and configured NPC names/UUIDs so HyperConomy never
 * treats them as players, creates accounts for them, or assigns economies.
 */
public final class NpcPlayers {

	private static volatile NpcIgnoreList ignoreList = NpcIgnoreList.empty();

	private NpcPlayers() {
	}

	/**
	 * Reloads {@code npc.ignore-names} and {@code npc.ignore-uuids}.
	 *
	 * @param hc HyperConomy instance
	 */
	public static void reload(HyperConomy hc) {
		if (hc == null || hc.getConf() == null) {
			ignoreList = NpcIgnoreList.empty();
			return;
		}
		ignoreList = new NpcIgnoreList(readList(hc, "npc.ignore-names"), readList(hc, "npc.ignore-uuids"));
	}

	/**
	 * @param entity entity that might be a player or NPC
	 * @return {@code true} when HyperConomy must ignore the entity
	 */
	public static boolean isNpc(Entity entity) {
		if (entity == null) {
			return false;
		}
		boolean metadata = false;
		try {
			metadata = entity.hasMetadata("NPC");
		} catch (Throwable ignored) {
			metadata = false;
		}
		boolean citizens = citizensNpc(entity);
		UUID uuid = null;
		String name = null;
		try {
			uuid = entity.getUniqueId();
			name = entity.getName();
		} catch (Throwable ignored) {
			// Tests and early startup may not have a complete entity.
		}
		return NpcRules.isNpc(metadata, citizens, name, uuid, ignoreList);
	}

	/**
	 * @param player player or NPC
	 * @return {@code true} when this is a real player HyperConomy should handle
	 */
	public static boolean isRealPlayer(Player player) {
		return player != null && !isNpc(player);
	}

	/**
	 * Looks up an NPC by exact name. Prefix matches from {@code Bukkit.getPlayer}
	 * are not used, so a real player is never classified from an NPC whose name
	 * merely starts with that player's name.
	 *
	 * @param name player or NPC name
	 * @return {@code true} when a new account must not be created for this name
	 */
	public static boolean isNpcName(String name) {
		if (name == null || name.isBlank()) {
			return false;
		}
		if (ignoreList.containsName(name)) {
			return true;
		}
		try {
			Player exact = Bukkit.getPlayerExact(name);
			if (exact != null && isNpc(exact)) {
				return true;
			}
			if (worldNpcName(name)) {
				return true;
			}
			return citizensNpcName(name);
		} catch (Throwable ignored) {
			return false;
		}
	}

	/**
	 * @param uuid player or NPC UUID
	 * @return {@code true} when a new account must not be created for this UUID
	 */
	public static boolean isNpcUuid(UUID uuid) {
		if (uuid == null) {
			return false;
		}
		if (ignoreList.containsUuid(uuid)) {
			return true;
		}
		try {
			Player player = Bukkit.getPlayer(uuid);
			if (player != null && isNpc(player)) {
				return true;
			}
			if (worldNpcUuid(uuid)) {
				return true;
			}
			return citizensNpcUuid(uuid);
		} catch (Throwable ignored) {
			return false;
		}
	}

	private static boolean worldNpcName(String name) {
		for (World world : Bukkit.getWorlds()) {
			if (world == null) {
				continue;
			}
			for (Player player : world.getPlayers()) {
				if (player != null && player.getName() != null && player.getName().equalsIgnoreCase(name) && isNpc(player)) {
					return true;
				}
			}
		}
		return false;
	}

	private static boolean worldNpcUuid(UUID uuid) {
		for (World world : Bukkit.getWorlds()) {
			if (world == null) {
				continue;
			}
			for (Player player : world.getPlayers()) {
				if (player != null && uuid.equals(player.getUniqueId()) && isNpc(player)) {
					return true;
				}
			}
		}
		return false;
	}

	private static boolean citizensNpc(Entity entity) {
		try {
			if (!citizensLoaded()) {
				return false;
			}
			return CitizensNpcHook.isNpc(entity);
		} catch (Throwable ignored) {
			return false;
		}
	}

	private static boolean citizensNpcName(String name) {
		try {
			return citizensLoaded() && CitizensNpcHook.matchesName(name);
		} catch (Throwable ignored) {
			return false;
		}
	}

	private static boolean citizensNpcUuid(UUID uuid) {
		try {
			return citizensLoaded() && CitizensNpcHook.matchesUuid(uuid);
		} catch (Throwable ignored) {
			return false;
		}
	}

	private static boolean citizensLoaded() {
		Plugin citizens = Bukkit.getPluginManager().getPlugin("Citizens");
		return citizens != null && citizens.isEnabled();
	}

	private static List<String> readList(HyperConomy hc, String path) {
		List<String> values = new ArrayList<String>();
		try {
			FileConfiguration config = hc.getConf();
			if (config != null && config.isSet(path)) {
				YamlConfiguration yaml = loadYaml(hc);
				if (yaml != null) {
					List<String> configured = yaml.getStringList(path);
					if (configured != null) {
						values.addAll(configured);
					}
				}
			}
		} catch (Throwable ignored) {
			return values;
		}
		return values;
	}

	private static YamlConfiguration loadYaml(HyperConomy hc) {
		try {
			if (hc.getFolderPath() == null) {
				return null;
			}
			File file = new File(hc.getFolderPath(), "config.yml");
			if (!file.isFile()) {
				return null;
			}
			return YamlConfiguration.loadConfiguration(file);
		} catch (Throwable ignored) {
			return null;
		}
	}
}
