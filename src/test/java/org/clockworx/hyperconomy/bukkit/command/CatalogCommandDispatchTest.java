package org.clockworx.hyperconomy.bukkit.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.bukkit.plugin.Plugin;
import org.clockworx.hyperconomy.command.CommandData;
import org.clockworx.hyperconomy.command.HyperCommand;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Console catalog commands must reach the handler and deliver replies.
 */
public class CatalogCommandDispatchTest {

	private PluginYmlCatalog catalog;
	private Map<String, HyperCommand> handlers;
	private RecordingConsoleSender console;

	@BeforeEach
	public void setUp() {
		catalog = PluginYmlCatalog.load(Path.of("src/main/resources/plugin.yml"));
		handlers = new HashMap<String, HyperCommand>();
		console = new RecordingConsoleSender();
	}

	@Test
	public void consoleSenderReachesHandlerAndGetsReply() {
		RecordingHandler handler = new RecordingHandler("Economies: default");
		handlers.put("hceconomy", handler);

		CatalogCommandDispatch.dispatch(null, catalog, handlers, console, "hceconomy",
				new String[] {"list"}, text -> text, Logger.getLogger("test"));

		assertTrue(handler.called);
		assertEquals("hceconomy", handler.command);
		assertFalse(handler.player);
		assertEquals("CONSOLE", handler.senderName);
		assertEquals(List.of("Economies: default"), console.messages);
	}

	@Test
	public void missingHandlerRepliesInsteadOfFailingSilently() {
		CatalogCommandDispatch.dispatch(null, catalog, handlers, console, "hc",
				new String[0], text -> text, Logger.getLogger("test"));

		assertEquals(1, console.messages.size());
		assertTrue(console.messages.get(0).contains("still loading"));
	}

	@Test
	public void handlerFailureIsLoggedAndReportedToConsole() {
		handlers.put("economyinfo", data -> {
			throw new IllegalStateException("boom");
		});

		CatalogCommandDispatch.dispatch(null, catalog, handlers, console, "economyinfo",
				new String[0], text -> text, Logger.getLogger("test"));

		assertEquals(1, console.messages.size());
		assertTrue(console.messages.get(0).contains("could not run"));
	}

	private static final class RecordingHandler implements HyperCommand {
		private final String reply;
		private boolean called;
		private String command;
		private boolean player;
		private String senderName;

		private RecordingHandler(String reply) {
			this.reply = reply;
		}

		@Override
		public CommandData onCommand(CommandData data) {
			called = true;
			command = data.getCommand();
			player = data.isPlayer();
			senderName = data.getSenderName();
			data.addResponse(reply);
			return data;
		}
	}

	/**
	 * Minimal console sender that records replies without a Bukkit server.
	 */
	static class RecordingConsoleSender implements CommandSender {
		private final List<String> messages = new ArrayList<String>();

		@Override
		public void sendMessage(String message) {
			messages.add(message);
		}

		@Override
		public void sendMessage(String... messages) {
			for (String message : messages) {
				sendMessage(message);
			}
		}

		@Override
		public void sendMessage(UUID sender, String message) {
			sendMessage(message);
		}

		@Override
		public void sendMessage(UUID sender, String... messages) {
			sendMessage(messages);
		}

		@Override
		public String getName() {
			return "CONSOLE";
		}

		@Override
		public boolean isPermissionSet(String name) {
			return true;
		}

		@Override
		public boolean isPermissionSet(Permission perm) {
			return true;
		}

		@Override
		public boolean hasPermission(String name) {
			return true;
		}

		@Override
		public boolean hasPermission(Permission perm) {
			return true;
		}

		@Override
		public PermissionAttachment addAttachment(Plugin plugin, String name, boolean value) {
			return null;
		}

		@Override
		public PermissionAttachment addAttachment(Plugin plugin) {
			return null;
		}

		@Override
		public PermissionAttachment addAttachment(Plugin plugin, String name, boolean value, int ticks) {
			return null;
		}

		@Override
		public PermissionAttachment addAttachment(Plugin plugin, int ticks) {
			return null;
		}

		@Override
		public void removeAttachment(PermissionAttachment attachment) {
		}

		@Override
		public void recalculatePermissions() {
		}

		@Override
		public Set<PermissionAttachmentInfo> getEffectivePermissions() {
			return Set.of();
		}

		@Override
		public boolean isOp() {
			return true;
		}

		@Override
		public void setOp(boolean value) {
		}

		@Override
		public Server getServer() {
			return Bukkit.getServer();
		}

		@Override
		public Spigot spigot() {
			return new Spigot();
		}

		@Override
		public net.kyori.adventure.text.Component name() {
			return net.kyori.adventure.text.Component.text(getName());
		}
	}
}
