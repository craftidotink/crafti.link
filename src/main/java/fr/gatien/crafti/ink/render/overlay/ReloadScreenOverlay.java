package fr.gatien.crafti.ink.render.overlay;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.TextAttribute;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.shader.Framebuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;
import fr.gatien.crafti.ink.core.ModLogger;

// paints ONE frame right before refreshResources() freezes the main thread.
// the GPU just keeps presenting it until MC resumes and overdraws.
// text = bundled Instrument Serif Italic TTF rasterized to an AWT image, then uploaded as an RGBA quad.
public final class ReloadScreenOverlay {

	private static final float BG_R = 0xFF / 255f;
	private static final float BG_G = 0x51 / 255f;
	private static final float BG_B = 0x4B / 255f;
	private static final String FONT_RESOURCE = "/assets/craftink/fonts/InstrumentSerif-Italic.ttf";

	private static volatile Font baseFont;
	private static volatile boolean fontLoadTried;

	private ReloadScreenOverlay() {}

	private static synchronized Font loadBaseFont() {
		if (fontLoadTried) return baseFont;
		fontLoadTried = true;
		try (InputStream in = ReloadScreenOverlay.class.getResourceAsStream(FONT_RESOURCE)) {
			if (in == null) {
				ModLogger.get().warn("Instrument Serif TTF not found on classpath at {}", FONT_RESOURCE);
				return null;
			}
			Font f = Font.createFont(Font.TRUETYPE_FONT, in);
			// matches the editor sidebar: letter-spacing -0.01em. purely cosmetic.
			Map<TextAttribute, Object> attrs = new HashMap<>();
			attrs.put(TextAttribute.TRACKING, -0.01);
			baseFont = f.deriveFont(attrs);
			ModLogger.get().info("Loaded Instrument Serif Italic for reload overlay");
		} catch (Throwable t) {
			ModLogger.get().warn("Failed to load Instrument Serif Italic: {}", t.toString());
			baseFont = null;
		}
		return baseFont;
	}

	public static void paintBlocking(String message) {
		if (message == null || message.isEmpty()) return;
		try {
			int w = Display.getWidth();
			int h = Display.getHeight();
			if (w <= 0 || h <= 0) return;

			// draw to the default fb, not the world fbo. should already be unbound here but just in case
			Framebuffer fb = Minecraft.getMinecraft().getFramebuffer();
			if (fb != null) fb.unbindFramebuffer();

			GL11.glMatrixMode(GL11.GL_PROJECTION);
			GL11.glLoadIdentity();
			GL11.glOrtho(0, w, h, 0, -1, 1);
			GL11.glMatrixMode(GL11.GL_MODELVIEW);
			GL11.glLoadIdentity();

			// strip anything MC may have left on that'd eat our quad
			GL11.glDisable(GL11.GL_LIGHTING);
			GL11.glDisable(GL11.GL_DEPTH_TEST);
			GL11.glDisable(GL11.GL_ALPHA_TEST);
			GL11.glDisable(GL11.GL_CULL_FACE);
			GL11.glDisable(GL11.GL_TEXTURE_2D);

			GL11.glClearColor(BG_R, BG_G, BG_B, 1.0f);
			GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);

			TextBitmap bmp = renderText(message, h);
			if (bmp != null) {
				drawBitmapCentered(bmp, w, h);
			} else {
				ModLogger.get().warn("ReloadScreenOverlay: renderText returned null for '{}'", message);
			}

			Display.update();
		} catch (Throwable t) {
			ModLogger.get().warn("ReloadScreenOverlay paint failed: {}", t.toString(), t);
		}
	}

	private static TextBitmap renderText(String message, int screenHeight) {
		Font base = loadBaseFont();
		if (base == null) return null;
		// scale w/ window, clamped so it doesnt look dumb on 720p or 4k
		float fontSize = Math.max(28f, Math.min(96f, screenHeight * 0.075f));
		Font sized = base.deriveFont(fontSize);

		// throwaway graphics just to measure
		BufferedImage probe = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
		Graphics2D pg = probe.createGraphics();
		pg.setFont(sized);
		FontMetrics fm = pg.getFontMetrics();
		int textWidth = fm.stringWidth(message);
		int ascent = fm.getAscent();
		int descent = fm.getDescent();
		pg.dispose();

		int padX = Math.round(fontSize * 0.25f);
		int padY = Math.round(fontSize * 0.2f);
		int bmpW = textWidth + padX * 2;
		int bmpH = ascent + descent + padY * 2;
		if (bmpW <= 0 || bmpH <= 0) return null;

		BufferedImage img = new BufferedImage(bmpW, bmpH, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
		g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
		g.setFont(sized);
		g.setColor(Color.WHITE);
		g.drawString(message, padX, padY + ascent);
		g.dispose();

		// argb int → rgba bytes (gl wants rgba memory order)
		int[] argb = img.getRGB(0, 0, bmpW, bmpH, null, 0, bmpW);
		ByteBuffer buf = BufferUtils.createByteBuffer(bmpW * bmpH * 4);
		for (int i = 0; i < argb.length; i++) {
			int p = argb[i];
			buf.put((byte) ((p >> 16) & 0xFF));
			buf.put((byte) ((p >> 8) & 0xFF));
			buf.put((byte) (p & 0xFF));
			buf.put((byte) ((p >> 24) & 0xFF));
		}
		buf.flip();
		TextBitmap out = new TextBitmap();
		out.width = bmpW;
		out.height = bmpH;
		out.pixels = buf;
		return out;
	}

	private static void drawBitmapCentered(TextBitmap bmp, int screenW, int screenH) {
		int tex = GL11.glGenTextures();
		int x = (screenW - bmp.width) / 2;
		int y = (screenH - bmp.height) / 2;
		try {
			GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
			GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_CLAMP);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_CLAMP);
			GL11.glTexImage2D(
					GL11.GL_TEXTURE_2D,
					0,
					GL11.GL_RGBA,
					bmp.width,
					bmp.height,
					0,
					GL11.GL_RGBA,
					GL11.GL_UNSIGNED_BYTE,
					bmp.pixels);

			GL11.glEnable(GL11.GL_TEXTURE_2D);
			GL11.glEnable(GL11.GL_BLEND);
			GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
			GL11.glColor4f(1f, 1f, 1f, 1f);

			GL11.glBegin(GL11.GL_QUADS);
			GL11.glTexCoord2f(0f, 0f);
			GL11.glVertex2f(x, y);
			GL11.glTexCoord2f(1f, 0f);
			GL11.glVertex2f(x + bmp.width, y);
			GL11.glTexCoord2f(1f, 1f);
			GL11.glVertex2f(x + bmp.width, y + bmp.height);
			GL11.glTexCoord2f(0f, 1f);
			GL11.glVertex2f(x, y + bmp.height);
			GL11.glEnd();
		} finally {
			GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
			GL11.glDeleteTextures(tex);
		}
	}

	private static final class TextBitmap {
		int width;
		int height;
		ByteBuffer pixels;
	}
}
