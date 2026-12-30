package org.clockworx.hyperconomy.util;

import java.util.regex.Pattern;

/**
 * Resolves HyperConomy database table names from the configured prefix.
 * <p>
 * Every SQL statement and SimpleDataLib table registration in HyperConomy should
 * obtain table names through {@link #table(String)}. SimpleDataLib stores and
 * queries caller-supplied names, so the prefix is applied here rather than in
 * that library.
 * </p>
 * <p>
 * The default prefix {@value #DEFAULT_PREFIX} reproduces the historical table
 * names ({@code hyperconomy_objects}, {@code hyperconomy_players}, and so on).
 * Existing SQLite and MySQL installs therefore keep working without renaming
 * tables. Changing {@code sql.table-prefix} after tables already exist does not
 * rename those tables.
 * </p>
 */
public final class TableNames {

	/**
	 * Config key that holds the table prefix. Matches the existing {@code sql.*}
	 * configuration section.
	 */
	public static final String CONFIG_KEY = "sql.table-prefix";

	/**
	 * Default prefix that produces the historical {@code hyperconomy_*} table names.
	 */
	public static final String DEFAULT_PREFIX = "hyperconomy_";

	/**
	 * Allowed prefixes. Table names are interpolated into unquoted SQL, so a
	 * non-empty prefix must start with a letter or underscore and may then
	 * contain letters, digits, and underscores. An empty prefix is allowed and
	 * produces unprefixed names such as {@code objects}.
	 */
	private static final Pattern VALID_PREFIX = Pattern.compile("([A-Za-z_][A-Za-z0-9_]*)?");

	/**
	 * Canonical table suffixes used by HyperConomy. Combined with
	 * {@link #DEFAULT_PREFIX} these are the names created by
	 * {@link DatabaseUpdater}.
	 */
	public static final String[] TABLE_SUFFIXES = {
		"settings",
		"objects",
		"object_data",
		"players",
		"log",
		"history",
		"audit_log",
		"shop_objects",
		"frame_shops",
		"banks",
		"shops",
		"info_signs",
		"item_displays",
		"economies",
		"time_effects",
		"chest_shops",
		"chest_shop_items",
		"city_banks"
	};

	/**
	 * Legacy suffix used only by the 1.36-to-1.37 composite-item migration.
	 */
	public static final String COMPOSITES_SUFFIX = "composites";

	private static volatile String prefix = DEFAULT_PREFIX;

	private TableNames() {
	}

	/**
	 * Applies a prefix read from configuration.
	 *
	 * @param configuredPrefix value of {@code sql.table-prefix}; {@code null}
	 *                         restores {@link #DEFAULT_PREFIX}. An empty string
	 *                         selects unprefixed table names.
	 * @return {@code true} if the configured value was accepted; {@code false} if
	 *         it was rejected and the default prefix was restored
	 */
	public static boolean configure(String configuredPrefix) {
		if (configuredPrefix == null) {
			prefix = DEFAULT_PREFIX;
			return true;
		}
		String trimmed = configuredPrefix.trim();
		if (!VALID_PREFIX.matcher(trimmed).matches()) {
			prefix = DEFAULT_PREFIX;
			return false;
		}
		prefix = trimmed;
		return true;
	}

	/**
	 * Restores the default prefix. Used when configuration is unavailable and by
	 * tests that change the prefix.
	 */
	public static void reset() {
		prefix = DEFAULT_PREFIX;
	}

	/**
	 * @return the prefix currently applied to table names
	 */
	public static String getPrefix() {
		return prefix;
	}

	/**
	 * Returns the fully qualified table name for a HyperConomy table suffix.
	 *
	 * @param suffix table name without the prefix, for example {@code objects}
	 * @return prefix plus suffix, for example {@code hyperconomy_objects} with the
	 *         default prefix
	 */
	public static String table(String suffix) {
		if (suffix == null || suffix.isEmpty()) {
			throw new IllegalArgumentException("Table suffix must not be empty");
		}
		return prefix + suffix;
	}

	/**
	 * @param configuredPrefix candidate prefix from configuration
	 * @return {@code true} if the value is {@code null}, empty, or a non-empty
	 *         identifier that starts with a letter or underscore and otherwise
	 *         contains only letters, digits, and underscores
	 */
	public static boolean isValidPrefix(String configuredPrefix) {
		if (configuredPrefix == null) {
			return true;
		}
		return VALID_PREFIX.matcher(configuredPrefix.trim()).matches();
	}
}
