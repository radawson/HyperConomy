package org.clockworx.hyperconomy.bukkit.command;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.yaml.snakeyaml.Yaml;

/**
 * Loads HyperConomy commands and permissions from {@code plugin.yml}.
 * <p>
 * Paper plugins are described by {@code paper-plugin.yml}, which has no
 * {@code commands:} section. {@code plugin.yml} therefore remains in the jar as
 * the single source of truth for command names, aliases, descriptions, usage,
 * permission checks, and permission-messages. Runtime registration reads this
 * catalog and binds each entry through Paper's command API.
 */
public final class PluginYmlCatalog {

	/** Classpath location of the command and permission catalog. */
	public static final String RESOURCE_NAME = "plugin.yml";

	private final Map<String, CommandDefinition> commands;
	private final Map<String, String> aliasToPrimary;
	private final Map<String, PermissionDefinition> permissions;

	private PluginYmlCatalog(Map<String, CommandDefinition> commands, Map<String, String> aliasToPrimary,
			Map<String, PermissionDefinition> permissions) {
		this.commands = Collections.unmodifiableMap(commands);
		this.aliasToPrimary = Collections.unmodifiableMap(aliasToPrimary);
		this.permissions = Collections.unmodifiableMap(permissions);
	}

	/**
	 * Loads the catalog from the plugin jar.
	 *
	 * @param classLoader class loader that can see {@code plugin.yml}
	 * @return the parsed catalog
	 */
	public static PluginYmlCatalog loadFromClasspath(ClassLoader classLoader) {
		InputStream input = classLoader.getResourceAsStream(RESOURCE_NAME);
		if (input == null) {
			throw new IllegalStateException("Missing " + RESOURCE_NAME + " on the classpath");
		}
		try (InputStream stream = input) {
			return load(stream);
		} catch (IOException e) {
			throw new IllegalStateException("Unable to read " + RESOURCE_NAME, e);
		}
	}

	/**
	 * Loads the catalog from a filesystem path. Used by tests that read the
	 * source resource before it is packaged.
	 *
	 * @param path path to {@code plugin.yml}
	 * @return the parsed catalog
	 */
	public static PluginYmlCatalog load(Path path) {
		try (InputStream stream = Files.newInputStream(path)) {
			return load(stream);
		} catch (IOException e) {
			throw new IllegalStateException("Unable to read " + path, e);
		}
	}

	/**
	 * Loads the catalog from an open {@code plugin.yml} stream.
	 *
	 * @param input YAML stream
	 * @return the parsed catalog
	 */
	@SuppressWarnings("unchecked")
	public static PluginYmlCatalog load(InputStream input) {
		Yaml yaml = new Yaml();
		Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8);
		Object loaded = yaml.load(reader);
		if (!(loaded instanceof Map)) {
			throw new IllegalStateException(RESOURCE_NAME + " did not contain a YAML mapping");
		}
		Map<String, Object> root = (Map<String, Object>) loaded;
		Map<String, CommandDefinition> commands = parseCommands(asMap(root.get("commands")));
		Map<String, String> aliases = indexAliases(commands);
		Map<String, PermissionDefinition> permissions = parsePermissions(asMap(root.get("permissions")));
		return new PluginYmlCatalog(commands, aliases, permissions);
	}

	/**
	 * @return commands keyed by primary label, in declaration order
	 */
	public Map<String, CommandDefinition> getCommands() {
		return commands;
	}

	/**
	 * @return permissions keyed by node, in declaration order
	 */
	public Map<String, PermissionDefinition> getPermissions() {
		return permissions;
	}

	/**
	 * Resolves a primary command name or alias to the primary label.
	 *
	 * @param label command label typed by the sender
	 * @return the primary command name, or {@code null} when unknown
	 */
	public String resolvePrimary(String label) {
		if (label == null) {
			return null;
		}
		String key = label.toLowerCase(Locale.ROOT);
		if (commands.containsKey(key)) {
			return key;
		}
		return aliasToPrimary.get(key);
	}

	/**
	 * @param label command label or alias
	 * @return the matching command definition, or {@code null}
	 */
	public CommandDefinition getCommand(String label) {
		String primary = resolvePrimary(label);
		if (primary == null) {
			return null;
		}
		return commands.get(primary);
	}

	private static Map<String, CommandDefinition> parseCommands(Map<String, Object> rawCommands) {
		Map<String, CommandDefinition> commands = new LinkedHashMap<String, CommandDefinition>();
		if (rawCommands == null) {
			return commands;
		}
		for (Map.Entry<String, Object> entry : rawCommands.entrySet()) {
			String name = entry.getKey().toLowerCase(Locale.ROOT);
			Map<String, Object> body = asMap(entry.getValue());
			if (body == null) {
				body = Collections.emptyMap();
			}
			commands.put(name, new CommandDefinition(
					name,
					asString(body.get("description")),
					asString(body.get("usage")),
					asString(body.get("permission")),
					asString(body.get("permission-message")),
					asStringList(body.get("aliases"))));
		}
		return commands;
	}

	private static Map<String, String> indexAliases(Map<String, CommandDefinition> commands) {
		Map<String, String> aliases = new LinkedHashMap<String, String>();
		for (CommandDefinition command : commands.values()) {
			for (String alias : command.getAliases()) {
				String key = alias.toLowerCase(Locale.ROOT);
				if (commands.containsKey(key)) {
					throw new IllegalStateException("Alias '" + alias + "' collides with command '" + key + "'");
				}
				String existing = aliases.put(key, command.getName());
				if (existing != null) {
					throw new IllegalStateException("Alias '" + alias + "' is declared by both '"
							+ existing + "' and '" + command.getName() + "'");
				}
			}
		}
		return aliases;
	}

	private static Map<String, PermissionDefinition> parsePermissions(Map<String, Object> rawPermissions) {
		Map<String, PermissionDefinition> permissions = new LinkedHashMap<String, PermissionDefinition>();
		if (rawPermissions == null) {
			return permissions;
		}
		for (Map.Entry<String, Object> entry : rawPermissions.entrySet()) {
			Map<String, Object> body = asMap(entry.getValue());
			if (body == null) {
				body = Collections.emptyMap();
			}
			permissions.put(entry.getKey(), new PermissionDefinition(
					entry.getKey(),
					asString(body.get("description")),
					normalizeDefault(body.get("default")),
					asBooleanMap(body.get("children"))));
		}
		return permissions;
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> asMap(Object value) {
		if (value == null) {
			return null;
		}
		if (!(value instanceof Map)) {
			throw new IllegalStateException("Expected a YAML mapping, found " + value.getClass().getName());
		}
		return (Map<String, Object>) value;
	}

	private static String asString(Object value) {
		if (value == null) {
			return null;
		}
		return String.valueOf(value);
	}

	private static List<String> asStringList(Object value) {
		List<String> values = new ArrayList<String>();
		if (value == null) {
			return values;
		}
		if (value instanceof List) {
			for (Object element : (List<?>) value) {
				if (element != null) {
					values.add(String.valueOf(element));
				}
			}
			return values;
		}
		values.add(String.valueOf(value));
		return values;
	}

	private static Map<String, Boolean> asBooleanMap(Object value) {
		Map<String, Boolean> children = new LinkedHashMap<String, Boolean>();
		Map<String, Object> raw = asMap(value);
		if (raw == null) {
			return children;
		}
		for (Map.Entry<String, Object> entry : raw.entrySet()) {
			children.put(entry.getKey(), asBoolean(entry.getValue()));
		}
		return children;
	}

	private static boolean asBoolean(Object value) {
		if (value instanceof Boolean) {
			return ((Boolean) value).booleanValue();
		}
		return Boolean.parseBoolean(String.valueOf(value));
	}

	private static String normalizeDefault(Object value) {
		if (value == null) {
			return "op";
		}
		if (value instanceof Boolean) {
			return ((Boolean) value).booleanValue() ? "true" : "false";
		}
		return String.valueOf(value).toLowerCase(Locale.ROOT);
	}
}
