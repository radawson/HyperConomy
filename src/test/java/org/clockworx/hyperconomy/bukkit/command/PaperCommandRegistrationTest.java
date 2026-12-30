package org.clockworx.hyperconomy.bukkit.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

/**
 * Verifies that every {@code plugin.yml} command is registered, that aliases
 * resolve to the primary label, and that Paper permission defaults stay aligned
 * with the catalog.
 */
public class PaperCommandRegistrationTest {

	private static final Path PLUGIN_YML = Path.of("src/main/resources/plugin.yml");
	private static final Path PAPER_PLUGIN_YML = Path.of("src/main/resources/paper-plugin.yml");
	private static final Path HYPERCONOMY_JAVA = Path.of("src/main/java/org/clockworx/hyperconomy/HyperConomy.java");

	private PluginYmlCatalog catalog;

	@BeforeEach
	public void loadCatalog() {
		catalog = PluginYmlCatalog.load(PLUGIN_YML);
	}

	@Test
	public void everyCatalogCommandIsRegistered() {
		RecordingSink sink = new RecordingSink();
		List<String> registered = PaperCommandRegistrar.registerAll(catalog, sink, command -> command.getName());

		assertFalse(catalog.getCommands().isEmpty());
		assertEquals(new ArrayList<String>(catalog.getCommands().keySet()), registered);
		assertEquals(catalog.getCommands().size(), sink.registrations.size());
		for (CommandDefinition command : catalog.getCommands().values()) {
			RecordingSink.Registration registration = sink.registrations.get(command.getName());
			assertNotNull(registration, "command was not registered: " + command.getName());
			assertEquals(command.getDescription(), registration.description);
			assertEquals(command.getAliases(), new ArrayList<String>(registration.aliases));
		}
	}

	@Test
	public void aliasesResolveToPrimaryCommands() {
		Map<String, String> labels = PaperCommandRegistrar.registeredLabels(catalog);
		assertEquals("hceconomy", catalog.resolvePrimary("he"));
		assertEquals("hceconomy", catalog.resolvePrimary("hceconomy"));
		assertEquals("seteconomy", catalog.resolvePrimary("se"));
		assertEquals("hcset", catalog.resolvePrimary("hcs"));
		assertEquals("servershop", catalog.resolvePrimary("ss"));
		assertEquals("hcbank", catalog.resolvePrimary("bank"));
		assertEquals("buy", catalog.resolvePrimary("by"));
		assertEquals("sell", catalog.resolvePrimary("sl"));
		assertEquals("hcbalance", catalog.resolvePrimary("hcb"));
		assertEquals("hcpay", catalog.resolvePrimary("hcp"));

		for (CommandDefinition command : catalog.getCommands().values()) {
			assertEquals(command.getName(), catalog.resolvePrimary(command.getName()));
			assertEquals(command.getName(), labels.get(command.getName()));
			for (String alias : command.getAliases()) {
				assertEquals(command.getName(), catalog.resolvePrimary(alias),
						"alias " + alias + " should resolve to " + command.getName());
				assertEquals(command.getName(), labels.get(alias.toLowerCase(Locale.ROOT)));
			}
		}
	}

	@Test
	public void catalogCommandsMatchHandlerRegistrations() throws IOException {
		Set<String> handlers = readHandlerNames();
		assertEquals(handlers, catalog.getCommands().keySet());
	}

	@Test
	public void paperPluginPermissionsMatchPluginYml() throws IOException {
		PluginYmlCatalog paperCatalog = loadPaperPluginPermissions();
		assertEquals(catalog.getPermissions().keySet(), paperCatalog.getPermissions().keySet());
		for (PermissionDefinition expected : catalog.getPermissions().values()) {
			PermissionDefinition actual = paperCatalog.getPermissions().get(expected.getName());
			assertNotNull(actual, "paper-plugin.yml missing permission " + expected.getName());
			assertEquals(expected.getDescription(), actual.getDescription(), expected.getName());
			assertEquals(expected.getDefaultValue(), actual.getDefaultValue(), expected.getName());
			assertEquals(expected.getChildren(), actual.getChildren(), expected.getName());
		}
		assertEquals("true", catalog.getPermissions().get("hyperconomy.use").getDefaultValue());
		assertEquals("false", catalog.getPermissions().get("hyperconomy.bank").getDefaultValue());
		assertTrue(catalog.getPermissions().get("hyperconomy.use").getChildren().containsKey("hyperconomy.buy"));
		assertTrue(catalog.getPermissions().get("hyperconomy.*").getChildren().containsKey("hyperconomy.bank"));
	}

	@Test
	public void paperPluginKeepsRequiredLoadOrder() throws IOException {
		String paperPlugin = Files.readString(PAPER_PLUGIN_YML, StandardCharsets.UTF_8);
		assertTrue(paperPlugin.contains("main: org.clockworx.hyperconomy.bukkit.BukkitConnector"));
		for (String dependency : List.of("Essentials", "ServiceIO", "CoinOfTheRealm", "WorldGuard", "WorldEdit", "Villages", "Citizens")) {
			assertTrue(paperPlugin.contains(dependency + ":"), dependency);
		}
		assertEquals(7, countLoadBefore(paperPlugin));
		assertTrue(paperPlugin.contains("join-classpath: true"));
		assertTrue(Files.exists(PLUGIN_YML), "plugin.yml must remain in the jar as the command catalog");
	}

	private static int countLoadBefore(String paperPlugin) {
		int count = 0;
		int index = 0;
		while ((index = paperPlugin.indexOf("load: BEFORE", index)) >= 0) {
			count++;
			index += "load: BEFORE".length();
		}
		return count;
	}

	private static Set<String> readHandlerNames() throws IOException {
		String source = Files.readString(HYPERCONOMY_JAVA, StandardCharsets.UTF_8);
		Matcher matcher = Pattern.compile("registerCommand\\(\"([^\"]+)\"").matcher(source);
		Set<String> names = new LinkedHashSet<String>();
		while (matcher.find()) {
			names.add(matcher.group(1).toLowerCase(Locale.ROOT));
		}
		return names;
	}

	@SuppressWarnings("unchecked")
	private static PluginYmlCatalog loadPaperPluginPermissions() throws IOException {
		Yaml yaml = new Yaml();
		Object loaded = yaml.load(Files.newInputStream(PAPER_PLUGIN_YML));
		Map<String, Object> root = (Map<String, Object>) loaded;
		assertNotNull(root.get("permissions"), "paper-plugin.yml must declare permissions");
		return PluginYmlCatalog.load(PAPER_PLUGIN_YML);
	}

	private static final class RecordingSink implements CommandRegistrationSink {
		private final Map<String, Registration> registrations = new LinkedHashMap<String, Registration>();

		@Override
		public void register(String label, String description, Collection<String> aliases, Object command) {
			registrations.put(label, new Registration(description, aliases));
		}

		private static final class Registration {
			private final String description;
			private final Collection<String> aliases;

			private Registration(String description, Collection<String> aliases) {
				this.description = description;
				this.aliases = aliases;
			}
		}
	}
}
