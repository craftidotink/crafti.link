package fr.gatien.crafti.ink.optifine.cit;

import java.lang.reflect.Field;
import fr.gatien.crafti.ink.core.ModLogger;

final class CitRuleRenderingCopier {

	// already-baked render state on the old rule - reuse so the new rule doesn't
	// have to go through the whole texture stitch + bake dance again
	static final String[] RENDERING_FIELDS_TO_INHERIT = {
			"sprite",
			"mapSprites",
			"bakedModelTexture",
			"mapBakedModelsTexture",
			"bakedModelFull",
			"mapBakedModelsFull",
			"textureLocation",
			"mapTextureLocations",
			"textureWidth",
			"textureHeight",
	};

	private final CitClassResolver resolver;

	CitRuleRenderingCopier(CitClassResolver resolver) {
		this.resolver = resolver;
	}

	void copyRenderingFields(Object oldRule, Object newRule) {
		for (String fieldName : RENDERING_FIELDS_TO_INHERIT) {
			try {
				Field field = resolver.customItemPropertiesClass().getDeclaredField(fieldName);
				field.setAccessible(true);
				Object oldValue = field.get(oldRule);
				if (oldValue == null) continue;
				Object currentNew = field.get(newRule);
				if (currentNew != null && !isScalarZero(currentNew)) continue;
				field.set(newRule, oldValue);
			} catch (NoSuchFieldException ignored) {
			} catch (Throwable t) {
				ModLogger.get().warn("Failed inheriting CIT field '{}': {}", fieldName, t.getMessage());
			}
		}
	}

	// 0 == "not parsed yet" for primitive fields in OF. don't clobber whatever
	// the properties parse set unless the value is still at its zero default.
	static boolean isScalarZero(Object value) {
		if (value instanceof Integer) return ((Integer) value) == 0;
		if (value instanceof Long) return ((Long) value) == 0L;
		if (value instanceof Float) return ((Float) value) == 0f;
		if (value instanceof Double) return ((Double) value) == 0d;
		return false;
	}
}
