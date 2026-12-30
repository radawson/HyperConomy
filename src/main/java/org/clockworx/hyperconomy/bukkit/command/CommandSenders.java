package org.clockworx.hyperconomy.bukkit.command;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;

/**
 * Maps a Paper {@link CommandSourceStack} onto the Bukkit sender HyperConomy
 * already uses for replies and permission checks.
 *
 * <p>Console commands must resolve to the server console sender. Paper may
 * supply a no-op sender when the source cannot be mapped; that sender discards
 * every {@code sendMessage} call, which looks like a silent command.
 */
public final class CommandSenders {

	private CommandSenders() {
	}

	/**
	 * Resolves the sender that should run a catalog command and receive replies.
	 *
	 * @param stack Paper command source
	 * @return player executor, mapped sender, or the console sender
	 */
	public static CommandSender resolve(CommandSourceStack stack) {
		if (stack == null) {
			return consoleOrNull();
		}
		return resolve(stack.getSender(), stack.getExecutor());
	}

	/**
	 * Resolves a Bukkit sender from the Paper sender and executor.
	 *
	 * @param sender command sender from the source stack, possibly a no-op
	 * @param executor entity executing the command, or {@code null} for console
	 * @return usable sender for dispatch and replies
	 */
	public static CommandSender resolve(CommandSender sender, Entity executor) {
		if (executor instanceof Player player) {
			return player;
		}
		if (sender instanceof Player player) {
			return player;
		}
		if (sender instanceof ConsoleCommandSender) {
			return sender;
		}
		if (isUnusable(sender)) {
			CommandSender console = consoleOrNull();
			return console != null ? console : sender;
		}
		return sender;
	}

	/**
	 * Detects Paper's no-op sender and other senders that cannot receive replies.
	 *
	 * @param sender candidate sender
	 * @return {@code true} when replies would be discarded
	 */
	public static boolean isUnusable(CommandSender sender) {
		if (sender == null) {
			return true;
		}
		String type = sender.getClass().getName();
		if (type.endsWith("NullCommandSender") || type.contains(".NullCommandSender")) {
			return true;
		}
		try {
			String name = sender.getName();
			return name == null || name.isBlank();
		} catch (Throwable ignored) {
			return true;
		}
	}

	private static CommandSender consoleOrNull() {
		try {
			return Bukkit.getConsoleSender();
		} catch (Throwable ignored) {
			return null;
		}
	}
}
