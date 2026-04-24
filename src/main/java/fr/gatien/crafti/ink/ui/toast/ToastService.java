package fr.gatien.crafti.ink.ui.toast;

public final class ToastService {

	private static final ToastQueue queue = new ToastQueue();
	private static final ToastRenderer renderer = new ToastRenderer(queue);

	public static void info(String message) {
		show(Toast.Type.INFO, message);
	}

	public static void success(String message) {
		show(Toast.Type.SUCCESS, message);
	}

	public static void error(String message) {
		show(Toast.Type.ERROR, message);
	}

	public static void show(Toast.Type type, String message) {
		show(type, message, ToastStyle.defaultDurationMs);
	}

	public static void show(Toast.Type type, String message, long durationMs) {
		queue.enqueue(new Toast(type, message, durationMs));
	}

	public static Object eventSubscriber() {
		return renderer;
	}

	private ToastService() {}
}
