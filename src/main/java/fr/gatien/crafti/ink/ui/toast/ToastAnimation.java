package fr.gatien.crafti.ink.ui.toast;

public final class ToastAnimation {

	public static final class Frame {
		public final float alpha;
		public final float slideX;

		public Frame(float alpha, float slideX) {
			this.alpha = alpha;
			this.slideX = slideX;
		}
	}

	public static Frame compute(long elapsed, long slideInMs, long fadeOutMs,
								long durationMs, int toastWidth, int screenMargin) {
		float alpha = 1f;
		float slideX = 0f;

		if (elapsed < slideInMs) {
			float t = elapsed / (float) slideInMs;
			float ease = 1f - (float) Math.pow(1.0 - t, 3);
			slideX = (1f - ease) * (toastWidth + screenMargin);
		} else if (elapsed > durationMs - fadeOutMs) {
			float t = (elapsed - (durationMs - fadeOutMs))
					/ (float) fadeOutMs;
			t = Math.min(1f, t);
			float ease = t * t;
			alpha = 1f - ease;
			slideX = ease * toastWidth * 0.12f;
		}

		return new Frame(alpha, slideX);
	}

	public static float smoothY(float currentY, float targetY) {
		if (currentY == Float.MIN_VALUE) {
			return targetY;
		}
		float next = currentY + (targetY - currentY) * 0.25f;
		if (Math.abs(next - targetY) < 0.5f) {
			next = targetY;
		}
		return next;
	}

	public static int applyAlpha(int color, float alpha) {
		int base = (color >>> 24) & 0xFF;
		if (base == 0) base = 0xFF;
		int a = (int) (base * Math.max(0f, Math.min(1f, alpha)));
		return (a << 24) | (color & 0x00FFFFFF);
	}

	private ToastAnimation() {}
}
