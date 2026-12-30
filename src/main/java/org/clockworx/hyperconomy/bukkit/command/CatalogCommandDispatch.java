package org.clockworx.hyperconomy.bukkit.command;

import java.util.Map;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.clockworx.hyperconomy.HyperConomy;
import org.clockworx.hyperconomy.command.CommandData;
import org.clockworx.hyperconomy.command.HyperCommand;

/**
 * Dispatches a catalog command to an existing {@link HyperCommand} handler and
 * delivers every reply to the Bukkit sender.
 *
 * <p>Missing handlers, permission denials, and handler failures all produce a
 * sender reply and a log line so console execution cannot complete silently.
 */
public final class CatalogCommandDispatch {

	private CatalogCommandDispatch() {
	}

	/**
	 * Runs one catalog command.
	 *
	 * @param hc HyperConomy instance
	 * @param catalog command catalog
	 * @param handlers registered handlers keyed by primary label
	 * @param sender Bukkit sender that should receive replies
	 * @param label primary command name or alias
	 * @param args command arguments
	 * @param colorize legacy color conversion
	 * @param logger plugin logger
	 */
	public static void dispatch(HyperConomy hc, PluginYmlCatalog catalog, Map<String, HyperCommand> handlers,
			CommandSender sender, String label, String[] args, Function<String, String> colorize, Logger logger) {
		if (sender == null) {
			if (logger != null) {
				logger.severe("Cannot dispatch /" + label + ": command sender is null");
			}
			return;
		}
		Function<String, String> color = colorize == null ? text -> text : colorize;
		String[] safeArgs = args == null ? new String[0] : args;
		try {
			String commandName = catalog == null ? null : catalog.resolvePrimary(label);
			if (commandName == null) {
				commandName = label == null ? "" : label.toLowerCase();
			}
			CommandDefinition definition = catalog == null ? null : catalog.getCommand(commandName);
			if (definition != null && definition.getPermission() != null
					&& !sender.hasPermission(definition.getPermission())) {
				String message = definition.getPermissionMessage();
				if (message == null || message.isEmpty()) {
					message = "You do not have permission.";
				}
				sender.sendMessage(color.apply(message));
				return;
			}
			if (handlers == null || !handlers.containsKey(commandName)) {
				String loading = "HyperConomy is still loading. Try that command again in a moment.";
				sender.sendMessage(color.apply(loading));
				if (logger != null) {
					logger.warning("Command handler is not registered yet: " + commandName);
				}
				return;
			}
			HyperCommand handler = handlers.get(commandName);
			boolean isPlayer = sender instanceof Player;
			String senderName = sender.getName();
			CommandData data = handler.onCommand(
					new CommandData(hc, sender, senderName, isPlayer, commandName, safeArgs));
			if (data == null || data.getResponse() == null) {
				return;
			}
			for (String response : data.getResponse()) {
				if (response == null) {
					continue;
				}
				sender.sendMessage(color.apply(response));
			}
		} catch (Throwable error) {
			if (logger != null) {
				logger.log(Level.SEVERE, "Failed to execute /" + label + " for " + sender.getName(), error);
			}
			try {
				sender.sendMessage(color.apply("HyperConomy could not run that command. Check the server log."));
			} catch (Throwable ignored) {
				// The sender may already be gone; the log line above is the record.
			}
		}
	}
}
