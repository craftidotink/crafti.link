package fr.gatien.crafti.ink.feature.itemshare;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.item.ItemStack;
import fr.gatien.crafti.ink.core.ModLogger;

public final class ItemIconEncoder {

	private ItemIconEncoder() {}

	public static String encode(ItemStack stack) {
		try {
			IBakedModel model = Minecraft.getMinecraft()
					.getRenderItem()
					.getItemModelMesher()
					.getItemModel(stack);

			TextureAtlasSprite sprite = model.getParticleTexture();

			if (sprite != null) {
				int size = sprite.getIconWidth();
				BufferedImage image = new BufferedImage(
						size,
						size,
						BufferedImage.TYPE_INT_ARGB
				);
				int[] pixels = sprite.getFrameTextureData(0)[0];
				image.setRGB(
						0,
						0,
						size,
						size,
						pixels,
						0,
						size
				);

				ByteArrayOutputStream imgOut = new ByteArrayOutputStream();
				ImageIO.write(image, "png", imgOut);

				return Base64.getEncoder().encodeToString(imgOut.toByteArray());
			}
		} catch (Exception e) {
			ModLogger.get().warn("Texture extraction failed", e);
		}
		return null;
	}
}
