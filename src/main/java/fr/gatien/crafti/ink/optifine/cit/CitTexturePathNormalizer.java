package fr.gatien.crafti.ink.optifine.cit;

import java.lang.reflect.Field;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.util.ResourceLocation;
import fr.gatien.crafti.ink.common.Paths;
import fr.gatien.crafti.ink.core.ModLogger;
import fr.gatien.crafti.ink.slot.SlotType;

final class CitTexturePathNormalizer {

	private final CitClassResolver resolver;

	CitTexturePathNormalizer(CitClassResolver resolver) {
		this.resolver = resolver;
	}

	@SuppressWarnings("unchecked")
	void normalizeRuleTexturePaths(Object rule, SlotType slotType, int slotIndex) {
		int rewrites = 0;
		try {
			Field field = resolver.customItemPropertiesClass().getDeclaredField("textureLocation");
			field.setAccessible(true);
			Object value = field.get(rule);
			if (value instanceof ResourceLocation) {
				ResourceLocation original = (ResourceLocation) value;
				ResourceLocation normalized = normalizeResourceLocation(original);
				if (normalized != original) {
					field.set(rule, normalized);
					rewrites++;
				}
			}
		} catch (NoSuchFieldException ignored) {
		} catch (Throwable t) {
			ModLogger.get().warn("normalize textureLocation failed: {}", t.toString());
		}
		try {
			Field field = resolver.customItemPropertiesClass().getDeclaredField("mapTextureLocations");
			field.setAccessible(true);
			Object raw = field.get(rule);
			if (raw instanceof Map<?, ?>) {
				Map<Object, Object> original = (Map<Object, Object>) raw;
				LinkedHashMap<Object, Object> replacement = new LinkedHashMap<>();
				boolean changed = false;
				for (Map.Entry<?, ?> entry : original.entrySet()) {
					Object value = entry.getValue();
					Object normalized = value;
					if (value instanceof ResourceLocation) {
						ResourceLocation rl = (ResourceLocation) value;
						ResourceLocation norm = normalizeResourceLocation(rl);
						if (norm != rl) {
							normalized = norm;
							changed = true;
							rewrites++;
						}
					}
					replacement.put(entry.getKey(), normalized);
				}
				if (changed) field.set(rule, replacement);
			}
		} catch (NoSuchFieldException ignored) {
		} catch (Throwable t) {
			ModLogger.get().warn("normalize mapTextureLocations failed: {}", t.toString());
		}
		try {
			Field field = resolver.customItemPropertiesClass().getDeclaredField("mapTextures");
			field.setAccessible(true);
			Object raw = field.get(rule);
			if (raw instanceof Map<?, ?>) {
				Map<Object, Object> original = (Map<Object, Object>) raw;
				LinkedHashMap<Object, Object> replacement = new LinkedHashMap<>();
				boolean changed = false;
				for (Map.Entry<?, ?> entry : original.entrySet()) {
					Object value = entry.getValue();
					Object normalized = value;
					if (value instanceof String) {
						String str = (String) value;
						String norm = Paths.normalize(str);
						if (!norm.equals(str)) {
							normalized = norm;
							changed = true;
							rewrites++;
						}
					}
					replacement.put(entry.getKey(), normalized);
				}
				if (changed) field.set(rule, replacement);
			}
		} catch (NoSuchFieldException ignored) {
		} catch (Throwable t) {
			ModLogger.get().warn("normalize mapTextures failed: {}", t.toString());
		}
		if (rewrites > 0) {
			ModLogger.get().info("Slot {}:{} texture-path normalization: {} entries rewritten", slotType.protocolName(), slotIndex, rewrites);
		}
	}

	private static ResourceLocation normalizeResourceLocation(ResourceLocation rl) {
		if (rl == null) return null;
		String path = rl.getResourcePath();
		String normalized = Paths.normalize(path);
		if (normalized.equals(path)) return rl;
		return new ResourceLocation(rl.getResourceDomain(), normalized);
	}
}
