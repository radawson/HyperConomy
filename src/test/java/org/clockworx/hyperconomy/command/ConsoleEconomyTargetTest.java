package org.clockworx.hyperconomy.command;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.clockworx.hyperconomy.HyperConomy;
import org.clockworx.hyperconomy.util.DefaultConnector;
import org.junit.jupiter.api.Test;

/**
 * Console {@code hcset} uses the economy selected by {@code seteconomy}.
 */
public class ConsoleEconomyTargetTest {

	@Test
	public void consoleStartsOnDefaultAndCanTargetColonEconomyNames() {
		DefaultConnector connector = new DefaultConnector();
		HyperConomy hc = connector.getHC();

		assertEquals("default", hc.getConsoleEconomy());

		hc.setConsoleEconomy("eastport");
		assertEquals("eastport", hc.getConsoleEconomy());

		hc.setConsoleEconomy("world:world");
		assertEquals("world:world", hc.getConsoleEconomy());
	}
}
