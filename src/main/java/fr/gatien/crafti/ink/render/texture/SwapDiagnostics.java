package fr.gatien.crafti.ink.render.texture;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import fr.gatien.crafti.ink.core.ModLogger;

public final class SwapDiagnostics {

	private SwapDiagnostics() {}

	public static void logSwapMiss(String location, AtlasSpriteIndex index) {
		String lower = location.toLowerCase();
		int slash = Math.max(location.lastIndexOf('/'), location.lastIndexOf(':'));
		String tail = slash >= 0 ? location.substring(slash + 1).toLowerCase() : lower;
		List<String> atlasHits = new ArrayList<>();
		for (String key : index.keys()) {
			if (atlasHits.size() >= 6) break;
			if (key.toLowerCase().contains(tail)) atlasHits.add(key);
		}
		List<String> tmHits = sampleTextureManagerKeys(tail);
		ModLogger.get().warn("Swap miss: location='{}' | atlas hits({}): {} | TextureManager hits({}): {}",
				location, tail, atlasHits, tail, tmHits);
	}

	@SuppressWarnings("unchecked")
	private static List<String> sampleTextureManagerKeys(String tail) {
		List<String> result = new ArrayList<>();
		try {
			TextureManager tm = Minecraft.getMinecraft().getTextureManager();
			Map<net.minecraft.util.ResourceLocation, ITextureObject> map =
					(Map<net.minecraft.util.ResourceLocation, ITextureObject>) ReflectionHelper.getPrivateValue(
							TextureManager.class, tm,
							"mapTextureObjects",  // dev
							"field_110585_a");    // srg
			if (map == null) return result;
			for (net.minecraft.util.ResourceLocation rl : map.keySet()) {
				if (result.size() >= 6) break;
				if (rl == null) continue;
				String s = rl.toString();
				if (s.toLowerCase().contains(tail)) result.add(s);
			}
		} catch (Throwable t) {
			result.add("<err:" + t.getClass().getSimpleName() + ">");
		}
		return result;
	}
}
