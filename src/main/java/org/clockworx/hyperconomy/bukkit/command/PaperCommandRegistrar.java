package org.clockworx.hyperconomy.bukkit.command;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Registers every command from the {@code plugin.yml} catalog. The registrar
 * walks the catalog rather than a second hard-coded list so command names and
 * aliases stay in one place.
 */
public final class PaperCommandRegistrar {

	private PaperCommandRegistrar() {
	}

	/**
	 * Registers every catalog command with the given sink.
	 *
	 * @param catalog command catalog loaded from {@code plugin.yml}
	 * @param sink registration destination
	 * @param factory creates the executable command for each definition
	 * @return primary labels that were registered, in catalog order
	 */
	public static List<String> registerAll(PluginYmlCatalog catalog, CommandRegistrationSink sink,
			CommandFactory factory) {
		List<String> registered = new ArrayList<String>();
		for (CommandDefinition command : catalog.getCommands().values()) {
			sink.register(command.getName(), command.getDescription(), command.getAliases(), factory.create(command));
			registered.add(command.getName());
		}
		return registered;
	}

	/**
	 * Builds a lookup of every registered label, including aliases, to the
	 * primary command name.
	 *
	 * @param catalog command catalog
	 * @return label to primary name map
	 */
	public static Map<String, String> registeredLabels(PluginYmlCatalog catalog) {
		Map<String, String> labels = new LinkedHashMap<String, String>();
		for (CommandDefinition command : catalog.getCommands().values()) {
			labels.put(command.getName(), command.getName());
			for (String alias : command.getAliases()) {
				labels.put(alias.toLowerCase(), command.getName());
			}
		}
		return labels;
	}

	/**
	 * Creates the executable object registered for a catalog command.
	 */
	public interface CommandFactory {

		/**
		 * @param command catalog entry being registered
		 * @return executable command instance
		 */
		Object create(CommandDefinition command);
	}
}
