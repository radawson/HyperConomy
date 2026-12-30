package org.clockworx.hyperconomy.bukkit.command;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One command entry from {@code plugin.yml}, including aliases and the
 * permission metadata Paper no longer reads for Paper plugins.
 */
public final class CommandDefinition {

	private final String name;
	private final String description;
	private final String usage;
	private final String permission;
	private final String permissionMessage;
	private final List<String> aliases;

	/**
	 * Creates a command definition loaded from the plugin command catalog.
	 *
	 * @param name primary command label
	 * @param description help description, or {@code null} when omitted
	 * @param usage usage string, or {@code null} when omitted
	 * @param permission required permission node, or {@code null} when omitted
	 * @param permissionMessage message sent when the sender lacks {@code permission}
	 * @param aliases additional labels that resolve to this command
	 */
	public CommandDefinition(String name, String description, String usage, String permission,
			String permissionMessage, List<String> aliases) {
		this.name = name;
		this.description = description;
		this.usage = usage;
		this.permission = permission;
		this.permissionMessage = permissionMessage;
		this.aliases = Collections.unmodifiableList(new ArrayList<String>(aliases));
	}

	/**
	 * @return the primary command label
	 */
	public String getName() {
		return name;
	}

	/**
	 * @return the help description, or {@code null} when none was declared
	 */
	public String getDescription() {
		return description;
	}

	/**
	 * @return the usage string, or {@code null} when none was declared
	 */
	public String getUsage() {
		return usage;
	}

	/**
	 * @return the required permission node, or {@code null} when none was declared
	 */
	public String getPermission() {
		return permission;
	}

	/**
	 * @return the permission denial message, or {@code null} when none was declared
	 */
	public String getPermissionMessage() {
		return permissionMessage;
	}

	/**
	 * @return aliases declared for this command
	 */
	public List<String> getAliases() {
		return aliases;
	}
}
