package org.clockworx.hyperconomy.command;

import org.clockworx.hyperconomy.HyperConomy;
import regalowl.simpledatalib.sql.SQLWrite;


public class Intervals extends BaseCommand implements HyperCommand {

	public Intervals(HyperConomy hc) {
		super(hc, false);
	}

	@Override
	public CommandData onCommand(CommandData data) {
		if (!validate(data)) return data;
		try {
			if (args.length == 0) {
				SQLWrite sw = hc.getSQLWrite();
				data.addResponse(L.get("LINE_BREAK"));
				data.addResponse("&a" + dm.getHyperShopManager().getShopCheckInterval() + " &9tick (" + "&a" + dm.getHyperShopManager().getShopCheckInterval() / 20 + " &9second) shop update interval.");
				data.addResponse("&a" + hc.gYH().getSaveInterval()/1000  + " &9second save interval.");
				data.addResponse("&a" + sw.getBufferSize() + " &9statements in the SQL write buffer.");
				data.addResponse("&a" + sw.getSyncQueueSize() + " &9statements in the SQL sync write buffer.");
				data.addResponse("&a" + sw.getPendingWriteCount() + " &9statements waiting to be written.");
				data.addResponse("&9writeSync: &a" + sw.writeSync());
				data.addResponse(L.get("LINE_BREAK"));
			} else if (args[0].equalsIgnoreCase("flush")) {
				SQLWrite sw = hc.getSQLWrite();
				int pending = sw.getPendingWriteCount();
				data.addResponse("&aFlushing " + pending + " queued SQL statement(s) in the background.");
				new Thread(new Runnable() {
					public void run() {
						hc.flushPendingWrites();
					}
				}, "HyperConomy-SQLFlush").start();
			} else {
				data.addResponse("&cInvalid Parameters.  Use /intervals or /intervals flush");
			}
		} catch (Exception e) {
			data.addResponse("&cInvalid Parameters.  Use /intervals");
		}
		return data;
	}
}
