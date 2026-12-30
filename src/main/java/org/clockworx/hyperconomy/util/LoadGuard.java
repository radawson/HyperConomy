package org.clockworx.hyperconomy.util;

import org.clockworx.hyperconomy.HyperConomy;

/**
 * Runs a startup load step without letting a failure stall the rest of loading.
 *
 * <p>Every failure is logged with a stack trace. Callers that must keep the
 * {@code DataLoadEvent} chain moving should use {@link #runThenAdvance}.
 */
public final class LoadGuard {

	private LoadGuard() {
	}

	/**
	 * Runs {@code body} and logs any failure.
	 *
	 * @param hc HyperConomy instance, used for logging when available
	 * @param step short name of the load step
	 * @param body work to run
	 * @return {@code true} when {@code body} completed without throwing
	 */
	public static boolean run(HyperConomy hc, String step, Runnable body) {
		try {
			body.run();
			return true;
		} catch (Throwable error) {
			log(hc, step, error);
			return false;
		}
	}

	/**
	 * Runs {@code body}, logs any failure, then always runs {@code advance}.
	 *
	 * @param hc HyperConomy instance, used for logging when available
	 * @param step short name of the load step
	 * @param body work to run
	 * @param advance next load-chain action, such as firing the following event
	 */
	public static void runThenAdvance(HyperConomy hc, String step, Runnable body, Runnable advance) {
		try {
			body.run();
		} catch (Throwable error) {
			log(hc, step, error);
		} finally {
			if (advance != null) {
				try {
					advance.run();
				} catch (Throwable advanceError) {
					log(hc, step + " advance", advanceError);
				}
			}
		}
	}

	/**
	 * Logs a load failure with the full stack trace.
	 *
	 * @param hc HyperConomy instance, used for logging when available
	 * @param step short name of the load step
	 * @param error failure to log
	 */
	public static void log(HyperConomy hc, String step, Throwable error) {
		String message = "[HyperConomy] Load step failed: " + step;
		if (error != null && error.getMessage() != null && !error.getMessage().isBlank()) {
			message = message + ": " + error.getMessage();
		}
		if (hc != null && hc.getMC() != null) {
			hc.getMC().logSevere(message);
		} else {
			System.err.println(message);
		}
		if (error != null) {
			error.printStackTrace();
		}
		if (hc != null && hc.gSDL() != null && hc.gSDL().getErrorWriter() != null && error instanceof Exception exception) {
			hc.gSDL().getErrorWriter().writeError(exception);
		}
	}
}
