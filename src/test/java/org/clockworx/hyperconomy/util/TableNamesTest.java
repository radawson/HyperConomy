package org.clockworx.hyperconomy.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Verifies that the default table prefix reproduces the historical HyperConomy
 * table names and that every runtime table reference goes through
 * {@link TableNames}.
 */
public class TableNamesTest {

	@AfterEach
	public void restoreDefaultPrefix() {
		TableNames.reset();
	}

	@Test
	public void defaultPrefixReproducesHistoricalTableNames() {
		TableNames.reset();
		assertEquals("hyperconomy_", TableNames.getPrefix());
		assertEquals("hyperconomy_settings", TableNames.table("settings"));
		assertEquals("hyperconomy_objects", TableNames.table("objects"));
		assertEquals("hyperconomy_object_data", TableNames.table("object_data"));
		assertEquals("hyperconomy_players", TableNames.table("players"));
		assertEquals("hyperconomy_log", TableNames.table("log"));
		assertEquals("hyperconomy_history", TableNames.table("history"));
		assertEquals("hyperconomy_audit_log", TableNames.table("audit_log"));
		assertEquals("hyperconomy_shop_objects", TableNames.table("shop_objects"));
		assertEquals("hyperconomy_frame_shops", TableNames.table("frame_shops"));
		assertEquals("hyperconomy_banks", TableNames.table("banks"));
		assertEquals("hyperconomy_shops", TableNames.table("shops"));
		assertEquals("hyperconomy_info_signs", TableNames.table("info_signs"));
		assertEquals("hyperconomy_item_displays", TableNames.table("item_displays"));
		assertEquals("hyperconomy_economies", TableNames.table("economies"));
		assertEquals("hyperconomy_time_effects", TableNames.table("time_effects"));
		assertEquals("hyperconomy_chest_shops", TableNames.table("chest_shops"));
		assertEquals("hyperconomy_chest_shop_items", TableNames.table("chest_shop_items"));
		assertEquals("hyperconomy_city_banks", TableNames.table("city_banks"));
		assertEquals("hyperconomy_composites", TableNames.table(TableNames.COMPOSITES_SUFFIX));

		for (String suffix : TableNames.TABLE_SUFFIXES) {
			assertEquals("hyperconomy_" + suffix, TableNames.table(suffix));
		}
	}

	@Test
	public void missingPrefixUsesDefault() {
		assertTrue(TableNames.configure(null));
		assertEquals("hyperconomy_objects", TableNames.table("objects"));
	}

	@Test
	public void customPrefixIsAppliedAsConfigured() {
		assertTrue(TableNames.configure("hc_"));
		assertEquals("hc_", TableNames.getPrefix());
		assertEquals("hc_objects", TableNames.table("objects"));
		assertEquals("hc_chest_shop_items", TableNames.table("chest_shop_items"));
	}

	@Test
	public void emptyPrefixUsesUnprefixedNames() {
		assertTrue(TableNames.configure(""));
		assertEquals("objects", TableNames.table("objects"));
	}

	@Test
	public void invalidPrefixRestoresDefault() {
		assertFalse(TableNames.configure("hc-"));
		assertEquals(TableNames.DEFAULT_PREFIX, TableNames.getPrefix());
		assertEquals("hyperconomy_players", TableNames.table("players"));
		assertFalse(TableNames.isValidPrefix("hc objects"));
		assertFalse(TableNames.configure("1_"));
		assertEquals(TableNames.DEFAULT_PREFIX, TableNames.getPrefix());
		assertFalse(TableNames.isValidPrefix("1_"));
		assertFalse(TableNames.isValidPrefix("9hc_"));
		assertTrue(TableNames.isValidPrefix("hyperconomy_"));
		assertTrue(TableNames.isValidPrefix("_hc_"));
		assertTrue(TableNames.isValidPrefix(null));
		assertTrue(TableNames.configure("_hc_"));
		assertEquals("_hc_objects", TableNames.table("objects"));
	}

	@Test
	public void emptySuffixIsRejected() {
		assertThrows(IllegalArgumentException.class, () -> TableNames.table(""));
		assertThrows(IllegalArgumentException.class, () -> TableNames.table(null));
	}

	@Test
	public void defaultConfigKeepsHistoricalPrefix() throws IOException {
		Path config = Path.of("src/main/resources/config.yml");
		String yaml = Files.readString(config, StandardCharsets.UTF_8);
		assertTrue(yaml.contains("table-prefix: hyperconomy_"),
				"Default config must keep sql.table-prefix at hyperconomy_");
	}

	@Test
	public void javaSourcesDoNotHardcodePrefixedTableNames() throws IOException {
		Path sourceRoot = Path.of("src/main/java");
		List<String> leftovers = new ArrayList<String>();
		try (Stream<Path> files = Files.walk(sourceRoot)) {
			files.filter(path -> path.toString().endsWith(".java")).forEach(path -> {
				try {
					List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
					for (int i = 0; i < lines.size(); i++) {
						String line = lines.get(i);
						String trimmed = line.trim();
						if (trimmed.startsWith("//") || trimmed.startsWith("*") || trimmed.startsWith("/*")) {
							continue;
						}
						if (path.getFileName().toString().equals("TableNames.java")) {
							continue;
						}
						if (line.matches(".*hyperconomy_[A-Za-z].*")) {
							leftovers.add(path + ":" + (i + 1) + ": " + trimmed);
						}
					}
				} catch (IOException e) {
					throw new RuntimeException(e);
				}
			});
		}
		assertTrue(leftovers.isEmpty(), "Hardcoded table names remain:\n" + String.join("\n", leftovers));
	}
}
