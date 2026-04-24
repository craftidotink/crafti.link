package fr.gatien.crafti.ink.render.texture;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import fr.gatien.crafti.ink.core.ModLogger;

public final class AtlasSpriteIndex {

	private final ConcurrentMap<String, TextureAtlasSprite> spritesByLocation = new ConcurrentHashMap<>();
	private final ConcurrentMap<String, TextureAtlasSprite> spritesByLowerLocation = new ConcurrentHashMap<>();

	public void rebuild(TextureMap atlas) {
		spritesByLocation.clear();
		spritesByLowerLocation.clear();
		Map<String, TextureAtlasSprite> registered = readRegisteredSprites(atlas);
		if (registered == null) return;
		List<String> citSamples = new ArrayList<>();
		List<String> liveSamples = new ArrayList<>();
		for (Map.Entry<String, TextureAtlasSprite> entry : registered.entrySet()) {
			String key = entry.getKey();
			TextureAtlasSprite sprite = entry.getValue();
			if (key == null || sprite == null) continue;
			spritesByLocation.put(key, sprite);
			spritesByLowerLocation.put(key.toLowerCase(), sprite);
			String lower = key.toLowerCase();
			if (liveSamples.size() < 8 && lower.contains("_live")) liveSamples.add(key);
			if (citSamples.size() < 8 && lower.contains("mcpatcher/cit")) citSamples.add(key);
		}
		ModLogger.get().info("Atlas sprite index rebuilt: {} total sprites", spritesByLocation.size());
		ModLogger.get().info("Atlas 'mcpatcher/cit' samples: {}", citSamples);
		ModLogger.get().info("Atlas '_live' samples: {}", liveSamples);
	}

	public TextureAtlasSprite lookup(String location) {
		TextureAtlasSprite sprite = spritesByLocation.get(location);
		if (sprite != null) return sprite;
		return spritesByLowerLocation.get(location.toLowerCase());
	}

	public boolean isEmpty() {
		return spritesByLocation.isEmpty();
	}

	public Iterable<String> keys() {
		return spritesByLocation.keySet();
	}

	@SuppressWarnings("unchecked")
	private static Map<String, TextureAtlasSprite> readRegisteredSprites(TextureMap atlas) {
		if (atlas == null) return null;
		try {
			return ReflectionHelper.getPrivateValue(
					TextureMap.class,
					atlas,
					"mapRegisteredSprites",  // dev
					"field_110574_e"         // srg
			);
		} catch (Throwable t) {
			ModLogger.get().error("Cannot read mapRegisteredSprites", t);
			return new HashMap<>();
		}
	}
}
