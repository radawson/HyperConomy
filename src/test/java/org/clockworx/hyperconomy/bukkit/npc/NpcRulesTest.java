package org.clockworx.hyperconomy.bukkit.npc;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

/**
 * NPC detection uses Citizens metadata, the Citizens API flag, then optional lists.
 */
public class NpcRulesTest {

	@Test
	public void metadataMarksNpc() {
		assertTrue(NpcRules.isNpc(true, false, "Steve", UUID.randomUUID(), NpcIgnoreList.empty()));
	}

	@Test
	public void citizensApiMarksNpc() {
		assertTrue(NpcRules.isNpc(false, true, "Steve", UUID.randomUUID(), NpcIgnoreList.empty()));
	}

	@Test
	public void ignoreListsAreFallbackOnly() {
		UUID uuid = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
		NpcIgnoreList list = new NpcIgnoreList(List.of("Shopkeeper"), List.of(uuid.toString()));
		assertTrue(NpcRules.isNpc(false, false, "shopkeeper", UUID.randomUUID(), list));
		assertTrue(NpcRules.isNpc(false, false, "Alex", uuid, list));
		assertFalse(NpcRules.isNpc(false, false, "Alex", UUID.randomUUID(), list));
		assertFalse(NpcRules.isNpc(false, false, "Alex", UUID.randomUUID(), NpcIgnoreList.empty()));
	}
}
