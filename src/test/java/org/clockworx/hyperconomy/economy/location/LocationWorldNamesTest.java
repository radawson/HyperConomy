package org.clockworx.hyperconomy.economy.location;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/**
 * {@code {world}} uses the live Bukkit world name and never invents {@code world}.
 */
public class LocationWorldNamesTest {

	@Test
	public void liveWorldNameWins() {
		assertEquals("whirled", LocationWorldNames.resolve("whirled", "world"));
	}

	@Test
	public void storedNameIsUsedOnlyWhenLiveNameIsMissing() {
		assertEquals("scratchpad", LocationWorldNames.resolve(null, "scratchpad"));
		assertEquals("battlefield", LocationWorldNames.resolve("  ", "battlefield"));
	}

	@Test
	public void missingNamesStayMissing() {
		assertNull(LocationWorldNames.resolve(null, null));
		assertNull(LocationWorldNames.resolve("", "  "));
	}
}
