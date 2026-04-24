package fr.gatien.crafti.ink.render.texture;

public final class ArgbPacker {

	private ArgbPacker() {}

	public static int[] packRgbaToArgb(byte[] rgba, int width, int height) {
		int pixels = width * height;
		if (rgba.length < pixels * 4) {
			throw new IllegalArgumentException("rgba buffer too small: " + rgba.length + " < " + (pixels * 4));
		}
		int[] argb = new int[pixels];
		for (int i = 0; i < pixels; i++) {
			int o = i * 4;
			int r = rgba[o] & 0xFF;
			int g = rgba[o + 1] & 0xFF;
			int b = rgba[o + 2] & 0xFF;
			int a = rgba[o + 3] & 0xFF;
			argb[i] = (a << 24) | (r << 16) | (g << 8) | b;
		}
		return argb;
	}
}
