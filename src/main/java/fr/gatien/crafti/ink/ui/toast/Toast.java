package fr.gatien.crafti.ink.ui.toast;

public class Toast {

	public enum Type {
		INFO(0xFF5B86FF),
		SUCCESS(0xFF2ED573),
		ERROR(0xFFFF4757);

		final int color;

		Type(int color) {
			this.color = color;
		}
	}

	final Type type;
	final String message;
	final long durationMs;

	public Toast(Type type, String message, long durationMs) {
		this.type = type;
		this.message = message;
		this.durationMs = durationMs;
	}
}
