package fr.gatien.crafti.ink.ui.toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

public class ToastQueue {

	private final ConcurrentLinkedQueue<Toast> pending = new ConcurrentLinkedQueue<>();
	private final List<ActiveToast> active = new ArrayList<>();

	public void enqueue(Toast toast) {
		pending.add(toast);
	}

	public void drainPending() {
		Toast t;
		while ((t = pending.poll()) != null) {
			active.add(new ActiveToast(t));
		}
	}

	public void purgeExpired(long now) {
		Iterator<ActiveToast> it = active.iterator();
		while (it.hasNext()) {
			if (it.next().isExpired(now)) it.remove();
		}
	}

	public List<ActiveToast> active() {
		return Collections.unmodifiableList(active);
	}

	public boolean isEmpty() {
		return active.isEmpty();
	}

	public static class ActiveToast {
		final Toast toast;
		final long createdAt;
		float displayY = Float.MIN_VALUE;

		ActiveToast(Toast toast) {
			this.toast = toast;
			this.createdAt = System.currentTimeMillis();
		}

		boolean isExpired(long now) {
			return now - createdAt > toast.durationMs;
		}
	}
}
