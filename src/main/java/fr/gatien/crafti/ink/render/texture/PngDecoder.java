package fr.gatien.crafti.ink.render.texture;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import javax.imageio.ImageIO;
import fr.gatien.crafti.ink.core.ModLogger;

public final class PngDecoder {

	private PngDecoder() {}

	public static int[] decodeToArgb(byte[] pngBytes, int expectedWidth, int expectedHeight) throws Exception {
		BufferedImage image = ImageIO.read(new ByteArrayInputStream(pngBytes));
		if (image == null) return null;
		boolean sizeMismatch = image.getWidth() != expectedWidth || image.getHeight() != expectedHeight;
		if (sizeMismatch) {
			ModLogger.get().warn("PNG size {}x{} doesn't match sprite {}x{} - nearest-neighbor rescale (expect quality loss)",
					image.getWidth(), image.getHeight(), expectedWidth, expectedHeight);
		}
		if (sizeMismatch || image.getType() != BufferedImage.TYPE_INT_ARGB) {
			BufferedImage normalized = new BufferedImage(expectedWidth, expectedHeight, BufferedImage.TYPE_INT_ARGB);
			Graphics2D g = normalized.createGraphics();
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
			g.drawImage(image, 0, 0, expectedWidth, expectedHeight, null);
			g.dispose();
			image = normalized;
		}
		int[] pixels = new int[expectedWidth * expectedHeight];
		image.getRGB(0, 0, expectedWidth, expectedHeight, pixels, 0, expectedWidth);
		return pixels;
	}
}
