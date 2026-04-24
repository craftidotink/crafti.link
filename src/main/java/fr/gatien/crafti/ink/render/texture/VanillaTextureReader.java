package fr.gatien.crafti.ink.render.texture;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;

// reads straight from mcDefaultResourcePack so we always get the raw vanilla
// bytes no matter what packs are active. mc thread only.
public final class VanillaTextureReader {

	private VanillaTextureReader() {}

	public static byte[] readPngBytes(String location) throws Exception {
		int colon = location.indexOf(':');
		String domain = colon < 0 ? "minecraft" : location.substring(0, colon);
		String path = colon < 0 ? location : location.substring(colon + 1);
		if (!path.toLowerCase().endsWith(".png")) path = path + ".png";
		ResourceLocation rl = new ResourceLocation(domain, path);
		try (InputStream in = Minecraft.getMinecraft().mcDefaultResourcePack.getInputStream(rl);
				ByteArrayOutputStream out = new ByteArrayOutputStream()) {
			byte[] buf = new byte[8192];
			int n;
			while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
			return out.toByteArray();
		}
	}
}
