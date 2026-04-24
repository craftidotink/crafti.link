package fr.gatien.crafti.ink.render.texture;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.Map;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import fr.gatien.crafti.ink.common.Paths;
import fr.gatien.crafti.ink.core.ModLogger;

public final class StandaloneTextureUploader {

	private StandaloneTextureUploader() {}

	public static boolean uploadPng(String location, byte[] pngBytes) throws Exception {
		ITextureObject tex = findStandaloneTexture(location);
		if (tex != null) {
			BufferedImage image = ImageIO.read(new ByteArrayInputStream(pngBytes));
			if (image == null) return false;
			// DynamicTexture keeps its own int[] alongside the GL texture.
			// if we only patch GL, the next updateDynamicTexture() tick
			// re-uploads the stale pixels over our swap. had bugs where
			// armour colour kept "snapping back" because of this.
			if (tex instanceof DynamicTexture) {
				DynamicTexture dt = (DynamicTexture) tex;
				int[] data = dt.getTextureData();
				int w = image.getWidth();
				int h = image.getHeight();
				if (data != null && data.length == w * h) {
					image.getRGB(0, 0, w, h, data, 0, w);
					dt.updateDynamicTexture();
					return true;
				}
				// size changed, just drop it and register a fresh one
				return registerNewStandaloneTexture(location, pngBytes);
			}
			int glId = tex.getGlTextureId();
			if (glId < 0) return false;
			TextureUtil.uploadTextureImage(glId, image);
			return true;
		}
		// not in TextureManager yet
		// optifine lazy-loads armor layers on first render.
		// register it ourselves so its CIT renderer picks it up
		return registerNewStandaloneTexture(location, pngBytes);
	}

	public static boolean uploadRawArgb(String location, int[] argb, int width, int height) {
		ITextureObject tex = findStandaloneTexture(location);
		if (tex instanceof DynamicTexture) {
			DynamicTexture dt = (DynamicTexture) tex;
			int[] data = dt.getTextureData();
			if (data != null && data.length == width * height) {
				System.arraycopy(argb, 0, data, 0, argb.length);
				dt.updateDynamicTexture();
				return true;
			}
			return registerNewStandaloneFromArgb(location, argb, width, height);
		}
		if (tex != null) {
			int glId = tex.getGlTextureId();
			if (glId < 0) return false;
			BufferedImage img = ArgbImageFactory.toBufferedImage(argb, width, height);
			TextureUtil.uploadTextureImage(glId, img);
			return true;
		}
		return registerNewStandaloneFromArgb(location, argb, width, height);
	}

	static ITextureObject findStandaloneTexture(String location) {
		TextureManager tm = Minecraft.getMinecraft().getTextureManager();
		ITextureObject tex = tryLookupTexture(tm, location);
		if (tex != null) return tex;
		tex = tryLookupTexture(tm, location + ".png");
		if (tex != null) return tex;
		tex = tryLookupTexture(tm, location.toLowerCase() + ".png");
		if (tex != null) return tex;
		return findByFuzzySuffix(tm, location);
	}

	private static ITextureObject tryLookupTexture(TextureManager tm, String raw) {
		try {
			return tm.getTexture(parseLocation(raw));
		} catch (Throwable t) {
			return null;
		}
	}

	@SuppressWarnings("unchecked")
	private static ITextureObject findByFuzzySuffix(TextureManager tm, String location) {
		int colon = location.indexOf(':');
		String path = colon >= 0 ? location.substring(colon + 1) : location;
		String needle = Paths.normalize(path.toLowerCase());
		String needleWithPng = needle.endsWith(".png") ? needle : needle + ".png";
		try {
			Map<net.minecraft.util.ResourceLocation, ITextureObject> map =
					(Map<net.minecraft.util.ResourceLocation, ITextureObject>) ReflectionHelper.getPrivateValue(
							TextureManager.class, tm,
							"mapTextureObjects",  // dev
							"field_110585_a");    // srg
			if (map == null) return null;
			for (Map.Entry<net.minecraft.util.ResourceLocation, ITextureObject> entry : map.entrySet()) {
				if (entry.getKey() == null) continue;
				String raw = entry.getKey().toString().toLowerCase();
				int rawColon = raw.indexOf(':');
				String rawPath = rawColon >= 0 ? raw.substring(rawColon + 1) : raw;
				String rawNormalized = Paths.normalize(rawPath);
				if (rawNormalized.endsWith(needleWithPng) || rawNormalized.endsWith(needle)) {
					return entry.getValue();
				}
			}
		} catch (Throwable ignored) {
		}
		return null;
	}

	private static ResourceLocation parseLocation(String raw) {
		int colon = raw.indexOf(':');
		if (colon < 0) return new ResourceLocation("minecraft", raw);
		return new ResourceLocation(raw.substring(0, colon), raw.substring(colon + 1));
	}

	private static ResourceLocation parseLocationWithPng(String raw) {
		int colon = raw.indexOf(':');
		String domain = colon < 0 ? "minecraft" : raw.substring(0, colon);
		String path = colon < 0 ? raw : raw.substring(colon + 1);
		if (!path.toLowerCase().endsWith(".png")) path = path + ".png";
		return new ResourceLocation(domain, path);
	}

	private static boolean registerNewStandaloneTexture(String location, byte[] pngBytes) {
		try {
			BufferedImage image = ImageIO.read(new ByteArrayInputStream(pngBytes));
			if (image == null) return false;
			ResourceLocation rl = parseLocationWithPng(location);
			DynamicTexture dt = new DynamicTexture(image);
			boolean ok = Minecraft.getMinecraft().getTextureManager().loadTexture(rl, dt);
			if (ok) {
				ModLogger.get().info("Registered standalone texture on demand: {} ({}x{})",
						rl, image.getWidth(), image.getHeight());
			}
			return ok;
		} catch (Throwable t) {
			ModLogger.get().warn("registerNewStandaloneTexture failed for {}: {}", location, t.toString());
			return false;
		}
	}

	private static boolean registerNewStandaloneFromArgb(String location, int[] argb, int width, int height) {
		try {
			ResourceLocation rl = parseLocationWithPng(location);
			BufferedImage img = ArgbImageFactory.toBufferedImage(argb, width, height);
			DynamicTexture dt = new DynamicTexture(img);
			boolean ok = Minecraft.getMinecraft().getTextureManager().loadTexture(rl, dt);
			if (ok) ModLogger.get().info("Registered standalone (raw) on demand: {} ({}x{})", rl, width, height);
			return ok;
		} catch (Throwable t) {
			ModLogger.get().warn("registerNewStandaloneFromArgb failed for {}: {}", location, t.toString());
			return false;
		}
	}
}
