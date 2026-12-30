package org.clockworx.hyperconomy.bukkit.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.bukkit.permissions.Permission;
import org.bukkit.plugin.PluginManager;
import org.junit.jupiter.api.Test;

/**
 * Fallback registration must skip permissions Paper already loaded.
 */
public class PaperPermissionRegistrarTest {

	@Test
	public void alreadyRegisteredPermissionsAreNotAddedAgain() {
		PluginYmlCatalog catalog = PluginYmlCatalog.load(Path.of("src/main/resources/plugin.yml"));
		Map<String, Permission> existing = new HashMap<String, Permission>();
		for (PermissionDefinition definition : catalog.getPermissions().values()) {
			existing.put(definition.getName(), new Permission(definition.getName()));
		}
		Set<String> added = new HashSet<String>();
		PluginManager pluginManager = (PluginManager) Proxy.newProxyInstance(
				PluginManager.class.getClassLoader(),
				new Class<?>[] {PluginManager.class},
				(proxy, method, args) -> {
					if ("getPermission".equals(method.getName())) {
						return existing.get(args[0]);
					}
					if ("addPermission".equals(method.getName())) {
						Permission permission = (Permission) args[0];
						added.add(permission.getName());
						existing.put(permission.getName(), permission);
						return null;
					}
					Class<?> type = method.getReturnType();
					if (type == boolean.class) {
						return false;
					}
					if (type == int.class) {
						return 0;
					}
					return null;
				});

		PaperPermissionRegistrar.registerMissing(pluginManager, catalog);

		assertTrue(added.isEmpty(), "already registered permissions should not be added again");
		assertEquals(catalog.getPermissions().size(), existing.size());
	}

	@Test
	public void missingPermissionsAreRegistered() {
		PluginYmlCatalog catalog = PluginYmlCatalog.load(Path.of("src/main/resources/plugin.yml"));
		Map<String, Permission> existing = new HashMap<String, Permission>();
		PluginManager pluginManager = (PluginManager) Proxy.newProxyInstance(
				PluginManager.class.getClassLoader(),
				new Class<?>[] {PluginManager.class},
				(proxy, method, args) -> {
					if ("getPermission".equals(method.getName())) {
						return existing.get(args[0]);
					}
					if ("addPermission".equals(method.getName())) {
						Permission permission = (Permission) args[0];
						existing.put(permission.getName(), permission);
						return null;
					}
					Class<?> type = method.getReturnType();
					if (type == boolean.class) {
						return false;
					}
					if (type == int.class) {
						return 0;
					}
					return null;
				});

		PaperPermissionRegistrar.registerMissing(pluginManager, catalog);

		assertFalse(existing.isEmpty());
		assertEquals(catalog.getPermissions().keySet(), existing.keySet());
	}

	@Test
	public void onLoadDoesNotRegisterPermissions() throws Exception {
		String source = java.nio.file.Files.readString(
				Path.of("src/main/java/org/clockworx/hyperconomy/bukkit/BukkitConnector.java"));
		int onLoad = source.indexOf("public void onLoad()");
		int onEnable = source.indexOf("public void onEnable()");
		String onLoadBody = source.substring(onLoad, onEnable);
		assertFalse(onLoadBody.contains("PaperPermissionRegistrar.registerMissing"));
		assertTrue(source.contains("PaperPermissionRegistrar.registerMissing"));
	}
}
