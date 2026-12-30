package org.clockworx.hyperconomy.bukkit.command;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Console senders stay mapped; no-op senders are treated as unusable.
 */
public class CommandSendersTest {

	@Test
	public void consoleSenderIsUsableAndKept() {
		CatalogCommandDispatchTest.RecordingConsoleSender console =
				new CatalogCommandDispatchTest.RecordingConsoleSender();
		assertFalse(CommandSenders.isUnusable(console));
		assertSame(console, CommandSenders.resolve(console, null));
	}

	@Test
	public void blankNameSenderIsUnusable() {
		CatalogCommandDispatchTest.RecordingConsoleSender blank = new CatalogCommandDispatchTest.RecordingConsoleSender() {
			@Override
			public String getName() {
				return "";
			}
		};
		assertTrue(CommandSenders.isUnusable(blank));
	}

	@Test
	public void nullSenderIsUnusable() {
		assertTrue(CommandSenders.isUnusable(null));
	}
}
