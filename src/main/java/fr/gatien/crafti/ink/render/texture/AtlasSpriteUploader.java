package fr.gatien.crafti.ink.render.texture;

import java.util.Collections;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.texture.TextureUtil;
import fr.gatien.crafti.ink.core.ModLogger;

public final class AtlasSpriteUploader {

	private AtlasSpriteUploader() {}

	public static boolean upload(TextureAtlasSprite sprite, int[] argb, int width, int height) {
		int sw = sprite.getIconWidth();
		int sh = sprite.getIconHeight();
		int originX = sprite.getOriginX();
		int originY = sprite.getOriginY();
		if (sw <= 0 || sh <= 0 || originX < 0 || originY < 0) return false;
		int[] pixels = (sw == width && sh == height) ? argb : ArgbRescaler.nearestNeighbor(argb, width, height, sw, sh);
		int mipmapLevels = Minecraft.getMinecraft().gameSettings.mipmapLevels;
		int[][] mipmaps = MipmapBuilder.build(pixels, sw, sh, mipmapLevels);
		sprite.setFramesTextureData(Collections.singletonList(mipmaps));
		Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
		TextureUtil.uploadTextureMipmap(mipmaps, sw, sh, originX, originY, false, false);
		return true;
	}

	public static boolean uploadPng(TextureAtlasSprite sprite, byte[] pngBytes) throws Exception {
		int width = sprite.getIconWidth();
		int height = sprite.getIconHeight();
		int originX = sprite.getOriginX();
		int originY = sprite.getOriginY();
		if (width <= 0 || height <= 0 || originX < 0 || originY < 0) {
			ModLogger.get().warn("Sprite '{}' has invalid layout: {}x{} @ ({},{})",
					sprite.getIconName(), width, height, originX, originY);
			return false;
		}

		int[] pixels = PngDecoder.decodeToArgb(pngBytes, width, height);
		if (pixels == null) return false;

		int mipmapLevels = Minecraft.getMinecraft().gameSettings.mipmapLevels;
		int[][] mipmaps = MipmapBuilder.build(pixels, width, height, mipmapLevels);

		sprite.setFramesTextureData(Collections.singletonList(mipmaps));
		Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
		TextureUtil.uploadTextureMipmap(mipmaps, width, height, originX, originY, false, false);
		return true;
	}
}
