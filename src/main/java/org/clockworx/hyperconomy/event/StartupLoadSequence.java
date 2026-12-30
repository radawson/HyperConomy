package org.clockworx.hyperconomy.event;

import org.clockworx.hyperconomy.event.DataLoadEvent.DataLoadType;

/**
 * Order of {@link DataLoadEvent} stages from database load through command
 * registration.
 *
 * <p>Command handlers and {@code History} are created only when {@code COMPLETE}
 * fires. Chest shops always advance the chain: when the feature is disabled the
 * shop stage skips straight to {@code CHEST_SHOPS}.
 */
public final class StartupLoadSequence {

	private StartupLoadSequence() {
	}

	/**
	 * @param current stage that just finished
	 * @return the next stage, or {@code null} when {@code current} is terminal
	 */
	public static DataLoadType next(DataLoadType current) {
		if (current == null) {
			return DataLoadType.START;
		}
		switch (current) {
			case START:
				return DataLoadType.ECONOMY;
			case ECONOMY:
				return DataLoadType.PLAYER;
			case PLAYER:
				return DataLoadType.BANK;
			case BANK:
				return DataLoadType.DEFAULT_ACCOUNT;
			case DEFAULT_ACCOUNT:
				return DataLoadType.SHOP;
			case SHOP:
				return DataLoadType.CHEST_SHOPS;
			case CHEST_SHOPS:
				return DataLoadType.COMPLETE;
			case COMPLETE:
			case LIBRARIES:
			default:
				return null;
		}
	}

	/**
	 * @param stage load stage
	 * @return {@code true} when command handlers are registered after this stage
	 */
	public static boolean registersHandlers(DataLoadType stage) {
		return stage == DataLoadType.COMPLETE;
	}
}
