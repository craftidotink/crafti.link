package fr.gatien.crafti.ink.render.texture;

public final class MipmapBuilder {

	private MipmapBuilder() {}

	public static int[][] build(int[] basePixels, int width, int height, int mipmapLevels) {
		int totalLevels = Math.max(1, mipmapLevels + 1);
		int[][] levels = new int[totalLevels][];
		levels[0] = basePixels;
		int w = width;
		int h = height;
		int[] src = basePixels;
		for (int level = 1; level < totalLevels; level++) {
			// clamp to 1 once we hit a 1px side - GL doesnt want 0-sized mip levels
			int nw = Math.max(1, w >> 1);
			int nh = Math.max(1, h >> 1);
			int[] dst = new int[nw * nh];
			downsampleBox(src, w, h, dst, nw, nh);
			levels[level] = dst;
			src = dst;
			w = nw;
			h = nh;
		}
		return levels;
	}

	private static void downsampleBox(int[] src, int sw, int sh, int[] dst, int dw, int dh) {
		for (int y = 0; y < dh; y++) {
			int sy0 = Math.min(sh - 1, y * 2);
			int sy1 = Math.min(sh - 1, sy0 + 1);
			for (int x = 0; x < dw; x++) {
				int sx0 = Math.min(sw - 1, x * 2);
				int sx1 = Math.min(sw - 1, sx0 + 1);
				int p00 = src[sy0 * sw + sx0];
				int p01 = src[sy0 * sw + sx1];
				int p10 = src[sy1 * sw + sx0];
				int p11 = src[sy1 * sw + sx1];
				dst[y * dw + x] = averageArgb(p00, p01, p10, p11);
			}
		}
	}

	private static int averageArgb(int a, int b, int c, int d) {
		int aa = ((a >>> 24) & 0xFF) + ((b >>> 24) & 0xFF) + ((c >>> 24) & 0xFF) + ((d >>> 24) & 0xFF);
		int ar = ((a >>> 16) & 0xFF) + ((b >>> 16) & 0xFF) + ((c >>> 16) & 0xFF) + ((d >>> 16) & 0xFF);
		int ag = ((a >>> 8) & 0xFF) + ((b >>> 8) & 0xFF) + ((c >>> 8) & 0xFF) + ((d >>> 8) & 0xFF);
		int ab = (a & 0xFF) + (b & 0xFF) + (c & 0xFF) + (d & 0xFF);
		return ((aa >> 2) << 24) | ((ar >> 2) << 16) | ((ag >> 2) << 8) | (ab >> 2);
	}
}
