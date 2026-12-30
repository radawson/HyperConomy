package org.clockworx.hyperconomy.bukkit.command;

import java.util.Collection;

/**
 * Destination for command registrations. Production code writes to Paper's
 * {@code Commands} registrar; tests record the labels that would be registered.
 */
public interface CommandRegistrationSink {

	/**
	 * Registers one command and its aliases.
	 *
	 * @param label primary command label
	 * @param description help description
	 * @param aliases additional labels
	 * @param command executable command
	 */
	void register(String label, String description, Collection<String> aliases, Object command);
}
