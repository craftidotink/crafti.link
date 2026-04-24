package fr.gatien.crafti.ink.render.texture;

import java.awt.image.BufferedImage;

public final class ArgbImageFactory {

	private ArgbImageFactory() {}

	public static BufferedImage toBufferedImage(int[] argb, int width, int height) {
		BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		img.setRGB(0, 0, width, height, argb, 0, width);
		return img;
	}
}
