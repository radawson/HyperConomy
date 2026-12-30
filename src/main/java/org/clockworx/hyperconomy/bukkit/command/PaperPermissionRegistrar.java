package org.clockworx.hyperconomy.bukkit.command;

import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.PluginManager;

/**
 * Registers catalog permissions that Paper did not already load from
 * {@code paper-plugin.yml}. Defaults and children match {@code plugin.yml}.
 */
public final class PaperPermissionRegistrar {

	private PaperPermissionRegistrar() {
	}

	/**
	 * Adds any missing catalog permissions to the plugin manager.
	 *
	 * @param pluginManager server plugin manager
	 * @param catalog permission catalog loaded from {@code plugin.yml}
	 */
	public static void registerMissing(PluginManager pluginManager, PluginYmlCatalog catalog) {
		for (PermissionDefinition definition : catalog.getPermissions().values()) {
			if (pluginManager.getPermission(definition.getName()) != null) {
				continue;
			}
			Permission permission = new Permission(
					definition.getName(),
					definition.getDescription(),
					toPermissionDefault(definition.getDefaultValue()));
			pluginManager.addPermission(permission);
		}
		for (PermissionDefinition definition : catalog.getPermissions().values()) {
			Permission permission = pluginManager.getPermission(definition.getName());
			if (permission == null) {
				continue;
			}
			boolean changed = false;
			for (java.util.Map.Entry<String, Boolean> child : definition.getChildren().entrySet()) {
				if (!permission.getChildren().containsKey(child.getKey())) {
					permission.getChildren().put(child.getKey(), child.getValue());
					changed = true;
				}
			}
			if (changed) {
				try {
					if (org.bukkit.Bukkit.getServer() != null) {
						permission.recalculatePermissibles();
					}
				} catch (Throwable ignored) {
					// Tests and early startup may not have a Bukkit server yet.
				}
			}
		}
	}

	/**
	 * Converts a {@code plugin.yml} default value to Bukkit's enum.
	 *
	 * @param defaultValue {@code true}, {@code false}, {@code op}, or {@code notop}
	 * @return matching permission default
	 */
	public static PermissionDefault toPermissionDefault(String defaultValue) {
		if (defaultValue == null) {
			return PermissionDefault.OP;
		}
		if ("true".equalsIgnoreCase(defaultValue)) {
			return PermissionDefault.TRUE;
		}
		if ("false".equalsIgnoreCase(defaultValue)) {
			return PermissionDefault.FALSE;
		}
		if ("notop".equalsIgnoreCase(defaultValue) || "not_op".equalsIgnoreCase(defaultValue)) {
			return PermissionDefault.NOT_OP;
		}
		return PermissionDefault.OP;
	}
}
