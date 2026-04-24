package fr.gatien.crafti.ink.optifine.cit;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.util.ResourceLocation;
import fr.gatien.crafti.ink.core.ModLogger;
import fr.gatien.crafti.ink.slot.SlotType;

final class CitStandaloneTextureRegistrar {

	private final CitClassResolver resolver;

	CitStandaloneTextureRegistrar(CitClassResolver resolver) {
		this.resolver = resolver;
	}

	void ensureStandaloneTexturesRegistered(Object rule, SlotType slotType, int slotIndex) {
		TextureManager tm = Minecraft.getMinecraft().getTextureManager();
		if (tm == null) return;
		List<ResourceLocation> locations = collectStandaloneTextureLocations(rule);
		if (locations.isEmpty()) return;
		int registered = 0;
		int refreshed = 0;
		for (ResourceLocation rl : locations) {
			try {
				ITextureObject existing = tm.getTexture(rl);
				boolean isMissingPlaceholder =
						existing == null || existing == TextureUtil.missingTexture;
				if (isMissingPlaceholder) {
					boolean ok = tm.loadTexture(rl, new SimpleTexture(rl));
					if (ok) registered++;
				} else {
					existing.loadTexture(Minecraft.getMinecraft().getResourceManager());
					refreshed++;
				}
			} catch (Throwable t) {
				ModLogger.get().warn("ensureStandaloneTextures slot {}:{} failed for {}: {}", slotType.protocolName(), slotIndex, rl, t.toString());
			}
		}
		ModLogger.get().info("Slot {}:{} standalone textures: registered={}, refreshed={}, total={}, sample={}",
				slotType.protocolName(), slotIndex, registered, refreshed, locations.size(), locations.subList(0, Math.min(locations.size(), 3)));
	}

	List<ResourceLocation> collectStandaloneTextureLocations(Object rule) {
		List<ResourceLocation> out = new ArrayList<>();
		try {
			Field field = resolver.customItemPropertiesClass().getDeclaredField("mapTextureLocations");
			field.setAccessible(true);
			Object value = field.get(rule);
			if (value instanceof Map<?, ?>) {
				for (Object v : ((Map<?, ?>) value).values()) {
					if (v instanceof ResourceLocation) out.add((ResourceLocation) v);
				}
			}
		} catch (NoSuchFieldException ignored) {
		} catch (Throwable t) {
			ModLogger.get().warn("Cannot read mapTextureLocations: {}", t.toString());
		}
		try {
			Field field = resolver.customItemPropertiesClass().getDeclaredField("textureLocation");
			field.setAccessible(true);
			Object value = field.get(rule);
			if (value instanceof ResourceLocation) out.add((ResourceLocation) value);
		} catch (NoSuchFieldException ignored) {
		} catch (Throwable t) {
			ModLogger.get().warn("Cannot read textureLocation: {}", t.toString());
		}
		return out;
	}
}
