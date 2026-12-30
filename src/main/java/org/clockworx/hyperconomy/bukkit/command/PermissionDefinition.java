package org.clockworx.hyperconomy.bukkit.command;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One permission entry from {@code plugin.yml}, including default grant and
 * child nodes.
 */
public final class PermissionDefinition {

	private final String name;
	private final String description;
	private final String defaultValue;
	private final Map<String, Boolean> children;

	/**
	 * Creates a permission definition loaded from the plugin catalog.
	 *
	 * @param name permission node
	 * @param description human-readable description, or {@code null}
	 * @param defaultValue {@code true}, {@code false}, {@code op}, or {@code notop}
	 * @param children child permission nodes and whether they inherit this node
	 */
	public PermissionDefinition(String name, String description, String defaultValue, Map<String, Boolean> children) {
		this.name = name;
		this.description = description;
		this.defaultValue = defaultValue;
		this.children = Collections.unmodifiableMap(new LinkedHashMap<String, Boolean>(children));
	}

	/**
	 * @return the permission node
	 */
	public String getName() {
		return name;
	}

	/**
	 * @return the permission description, or {@code null} when none was declared
	 */
	public String getDescription() {
		return description;
	}

	/**
	 * @return the declared default grant
	 */
	public String getDefaultValue() {
		return defaultValue;
	}

	/**
	 * @return child permission nodes
	 */
	public Map<String, Boolean> getChildren() {
		return children;
	}
}
