package fr.gatien.crafti.ink.render.texture;

public final class ArgbRescaler {

	private ArgbRescaler() {}

	public static int[] nearestNeighbor(int[] src, int sw, int sh, int dw, int dh) {
		int[] dst = new int[dw * dh];
		for (int y = 0; y < dh; y++) {
			int sy = Math.min(sh - 1, (y * sh) / dh);
			for (int x = 0; x < dw; x++) {
				int sx = Math.min(sw - 1, (x * sw) / dw);
				dst[y * dw + x] = src[sy * sw + sx];
			}
		}
		return dst;
	}
}
