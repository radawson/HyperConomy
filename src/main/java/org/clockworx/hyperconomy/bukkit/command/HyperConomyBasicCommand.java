package org.clockworx.hyperconomy.bukkit.command;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import org.clockworx.hyperconomy.bukkit.BukkitConnector;
import org.clockworx.hyperconomy.bukkit.npc.NpcPlayers;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;

/**
 * Paper {@link BasicCommand} adapter that routes a catalog command to
 * HyperConomy's existing {@code HyperCommand} handlers.
 * <p>
 * Permission denial still sends the {@code plugin.yml} permission-message.
 * Tab completion preserves Bukkit's default online-player suggestions.
 */
public final class HyperConomyBasicCommand implements BasicCommand {

	private final BukkitConnector plugin;
	private final CommandDefinition definition;

	/**
	 * @param plugin owning plugin used to dispatch to existing handlers
	 * @param definition catalog entry for this command
	 */
	public HyperConomyBasicCommand(BukkitConnector plugin, CommandDefinition definition) {
		this.plugin = plugin;
		this.definition = definition;
	}

	@Override
	public void execute(CommandSourceStack commandSourceStack, String[] args) {
		plugin.dispatchCatalogCommand(definition.getName(), CommandSenders.resolve(commandSourceStack), args);
	}

	@Override
	public Collection<String> suggest(CommandSourceStack commandSourceStack, String[] args) {
		CommandSender sender = CommandSenders.resolve(commandSourceStack);
		if (!canUse(sender)) {
			return Collections.emptyList();
		}
		return suggestOnlinePlayers(sender, args);
	}

	@Override
	public boolean canUse(CommandSender sender) {
		// Always visible so dispatch can send the plugin.yml permission-message,
		// matching Bukkit PluginCommand instead of Brigadier's unknown-command hide.
		return true;
	}

	@Override
	public String permission() {
		return definition.getPermission();
	}

	/**
	 * Matches Bukkit {@code Command#tabComplete}: suggest visible online player
	 * names for the last argument.
	 *
	 * @param sender command sender
	 * @param args current arguments, including a trailing empty token while typing
	 * @return matching player names
	 */
	static List<String> suggestOnlinePlayers(CommandSender sender, String[] args) {
		String last = "";
		if (args != null && args.length > 0 && args[args.length - 1] != null) {
			last = args[args.length - 1];
		}
		Player viewer = sender instanceof Player ? (Player) sender : null;
		List<String> matched = new ArrayList<String>();
		for (Player player : Bukkit.getOnlinePlayers()) {
			if (!NpcPlayers.isRealPlayer(player)) {
				continue;
			}
			if (viewer != null && !viewer.canSee(player)) {
				continue;
			}
			String name = player.getName();
			if (name.regionMatches(true, 0, last, 0, last.length())) {
				matched.add(name);
			}
		}
		Collections.sort(matched, String.CASE_INSENSITIVE_ORDER);
		return matched;
	}
}
