package org.clockworx.hyperconomy.event;

import java.util.concurrent.CopyOnWriteArrayList;

import org.clockworx.hyperconomy.HyperConomy;
import org.clockworx.hyperconomy.util.LoadGuard;

/**
 * Dispatches HyperConomy events to registered listeners.
 *
 * <p>A listener failure is logged with a stack trace and does not prevent later
 * listeners from receiving the same event. Startup load depends on that: if one
 * listener throws, {@code CHEST_SHOPS} and {@code COMPLETE} must still run.
 */
public class HyperEventHandler {
	
	private HyperConomy hc;
	private CopyOnWriteArrayList<HyperEventListener> listeners = new CopyOnWriteArrayList<HyperEventListener>();
	
	public HyperEventHandler(HyperConomy hc) {
		this.hc = hc;
	}
	
    public void registerListener(HyperEventListener listener) {
    	if (!listeners.contains(listener)) {
    		listeners.add(listener);
    	}
    }
    
    public void unRegisterListener(HyperEventListener listener) {
    	if (listeners.contains(listener)) {
    		listeners.remove(listener);
    	}
    }
    
    public void clearListeners() {
    	listeners.clear();
    }
	
	/**
	 * Schedules {@code event} on the main thread. If the scheduler rejects the
	 * task while HyperConomy is still enabled, the event is fired on the current
	 * thread so loading cannot stall. After disable, the rejected event is
	 * dropped so shutdown cannot complete load off the main thread.
	 *
	 * @param event event to fire
	 */
	public void fireEventFromAsyncThread(HyperEvent event) {
		try {
			hc.getMC().runTask(new EventFire(event));
		} catch (Throwable scheduleError) {
			LoadGuard.log(hc, "schedule event " + eventName(event), scheduleError);
			if (hc != null && hc.enabled()) {
				fireEvent(event);
			}
		}
	}
	
	
    private class EventFire implements Runnable {
    	private HyperEvent event;
    	public EventFire(HyperEvent event) {
    		this.event = event;
    	}
		public void run() {
			fireEvent(event);
		}
    }
	
	/**
	 * Fires {@code event} to every listener. Failures are logged and skipped.
	 *
	 * @param event event to fire
	 * @return the same event
	 */
	public HyperEvent fireEvent(HyperEvent event) {
		for (HyperEventListener listener:listeners) {
			try {
				listener.handleHyperEvent(event);
				event.setFiredSuccessfully();
			} catch (Throwable listenerError) {
				LoadGuard.log(hc, "event listener " + listener.getClass().getName()
						+ " for " + eventName(event), listenerError);
			}
		}
		return event;
	}

	private static String eventName(HyperEvent event) {
		if (event instanceof DataLoadEvent dataLoadEvent) {
			return "DataLoadEvent." + dataLoadEvent.loadType;
		}
		return event == null ? "null" : event.getClass().getSimpleName();
	}
	
}
