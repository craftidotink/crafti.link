package fr.gatien.crafti.ink.optifine.cit;

import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureMap;
import fr.gatien.crafti.ink.core.ModLogger;

final class CitUpdateIconsInvoker {

	private final CitClassResolver resolver;
	private volatile Method cachedUpdateIconsMethod;
	private volatile boolean updateIconsMethodResolved;

	CitUpdateIconsInvoker(CitClassResolver resolver) {
		this.resolver = resolver;
	}

	// OF has updateIcons on CustomItemProperties in some builds but not others.
	// probe once, cache, silently skip if it isnt there.
	void invokeUpdateIconsIfPresent(Object rule) {
		if (!updateIconsMethodResolved) {
			synchronized (this) {
				if (!updateIconsMethodResolved) {
					try {
						Method m = resolver.customItemPropertiesClass().getDeclaredMethod("updateIcons", TextureMap.class);
						m.setAccessible(true);
						cachedUpdateIconsMethod = m;
					} catch (NoSuchMethodException ignored) {
					} catch (Throwable t) {
						ModLogger.get().warn("Probing updateIcons failed: {}", t.toString());
					}
					updateIconsMethodResolved = true;
				}
			}
		}
		Method m = cachedUpdateIconsMethod;
		if (m == null) return;
		try {
			m.invoke(rule, Minecraft.getMinecraft().getTextureMapBlocks());
		} catch (Throwable t) {
			ModLogger.get().warn("updateIcons invocation failed: {}", t.toString());
		}
	}
}
