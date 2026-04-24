package fr.gatien.crafti.ink.optifine.cit;

import java.io.StringReader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Properties;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.ItemModelGenerator;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import fr.gatien.crafti.ink.common.IAsyncCallback;
import fr.gatien.crafti.ink.common.MainThread;
import fr.gatien.crafti.ink.core.ModLogger;
import fr.gatien.crafti.ink.optifine.reflect.FieldAccess;
import fr.gatien.crafti.ink.slot.SlotType;

public final class CitInjector {

	private final CitClassResolver resolver;
	private final CitSlotRegistry registry;
	private final CitDiagnostics diagnostics;
	private final CitSlotScanner scanner;
	private final CitRuleFactory ruleFactory;
	private final CitRuleReplacer replacer;
	private final CitRuleRenderingCopier renderingCopier;
	private final CitTexturePathNormalizer pathNormalizer;
	private final CitStandaloneTextureRegistrar textureRegistrar;
	private final CitBakedModelInstaller bakedModelInstaller;
	private final CitUpdateIconsInvoker updateIconsInvoker;
	private final boolean available;

	private volatile Method cachedUpdateModelTextureMethod;
	private volatile ItemModelGenerator cachedItemModelGenerator;

	public CitInjector() {
		this.resolver = new CitClassResolver();
		this.registry = new CitSlotRegistry();
		this.diagnostics = new CitDiagnostics(resolver, registry);
		this.scanner = new CitSlotScanner(resolver, registry, diagnostics);
		this.ruleFactory = new CitRuleFactory(resolver);
		this.replacer = new CitRuleReplacer(resolver);
		this.renderingCopier = new CitRuleRenderingCopier(resolver);
		this.pathNormalizer = new CitTexturePathNormalizer(resolver);
		this.textureRegistrar = new CitStandaloneTextureRegistrar(resolver);
		this.bakedModelInstaller = new CitBakedModelInstaller(resolver);
		this.updateIconsInvoker = new CitUpdateIconsInvoker(resolver);

		if (!resolver.classesResolved()) {
			this.available = false;
			ModLogger.get().info("OptiFine CIT classes not found; LiveCitRuleInjector disabled");
			return;
		}

		if (!resolver.introspectionComplete()) {
			this.available = false;
			ModLogger.get().error(
					"OptiFine CIT introspection incomplete: ruleTableFields={}, constructor={}",
					resolver.ruleTableFieldCount(), resolver.propertiesConstructor());
			return;
		}

		this.available = true;
		diagnostics.logIntrospection();
	}

	public boolean isAvailable() {
		return available;
	}

	public TextureAtlasSprite getSpriteForSlot(SlotType type, int slotIndex) {
		Object rule = registry.get(type, slotIndex);
		if (rule == null) return null;
		try {
			Field field = resolver.customItemPropertiesClass().getDeclaredField("sprite");
			field.setAccessible(true);
			Object value = field.get(rule);
			if (value instanceof TextureAtlasSprite) {
				return (TextureAtlasSprite) value;
			}
		} catch (Throwable ignored) {
		}
		return null;
	}

	public IBakedModel getBakedModelForSlot(SlotType type, int slotIndex) {
		Object rule = registry.get(type, slotIndex);
		if (rule == null) return null;
		// try both - OF renamed the field across versions
		for (String fieldName : new String[]{"bakedModelFull", "bakedModelTexture"}) {
			try {
				Field field = resolver.customItemPropertiesClass().getDeclaredField(fieldName);
				field.setAccessible(true);
				Object value = field.get(rule);
				if (value instanceof IBakedModel) {
					return (IBakedModel) value;
				}
			} catch (Throwable ignored) {
			}
		}
		return null;
	}

	public void regenBakedModelForSlot(SlotType type, int slotIndex) {
		Object rule = registry.get(type, slotIndex);
		if (rule == null) return;
		Method updateModelTexture = cachedUpdateModelTexture();
		if (updateModelTexture == null) return;
		TextureMap atlas = Minecraft.getMinecraft().getTextureMapBlocks();
		ItemModelGenerator generator = cachedItemModelGenerator();
		try {
			updateModelTexture.invoke(rule, atlas, generator);
		} catch (Throwable t) {
			ModLogger.get().warn("regenBakedModelForSlot {}:{} failed: {}", type.protocolName(), slotIndex, t.toString());
		}
	}

	public void applyRule(SlotType type, int slotIndex, String propertiesContent, IAsyncCallback callback) {
		if (!available) {
			if (callback != null) callback.onComplete(false, "OptiFine not detected");
			return;
		}
		if (propertiesContent == null) {
			if (callback != null) callback.onComplete(false, "propertiesContent is null");
			return;
		}
		if (type == null || !registry.hasType(type)) {
			if (callback != null) callback.onComplete(false, "unknown slotType: " + (type == null ? "null" : type.protocolName()));
			return;
		}
		final SlotType slotType = type;
		final int idx = slotIndex;
		final String content = propertiesContent;
		final IAsyncCallback cb = callback;
		MainThread.run(new Runnable() {
			@Override
			public void run() {
				boolean ok = false;
				String error = null;
				try {
					ok = doApply(slotType, idx, content);
					if (!ok) error = "no rule registered for slot " + slotType.protocolName() + ":" + idx;
				} catch (Throwable t) {
					ModLogger.get().error("Live CIT rule injection failed for slot {}:{}", slotType.protocolName(), idx, t);
					error = t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
				}
				if (cb != null) cb.onComplete(ok, error);
			}
		});
	}

	public void forceRebuildSlotIndex() {
		ModLogger.get().info("forceRebuildSlotIndex called (post-refresh)");
		rebuildSlotIndex();
	}

	@SubscribeEvent
	public void onModelBake(ModelBakeEvent event) {
		ModLogger.get().info("ModelBakeEvent received - rebuilding slot index");
		rebuildSlotIndex();
	}

	private void rebuildSlotIndex() {
		scanner.rebuildSlotIndex();
	}

	private boolean doApply(SlotType slotType, int slotIndex, String propertiesContent) throws Exception {
		if (!registry.hasType(slotType)) return false;
		if (registry.bothEmpty()) rebuildSlotIndex();

		Object oldRule = registry.get(slotType, slotIndex);
		if (oldRule == null) {
			ModLogger.get().warn("No CIT rule indexed for slot {}:{} (map size={}, known slots={})",
					slotType.protocolName(), slotIndex, registry.size(slotType), registry.keySet(slotType));
			return false;
		}

		Properties parsed = new Properties();
		parsed.load(new StringReader(propertiesContent));

		String path = resolvePathForSlot(oldRule, slotType, slotIndex);
		Object newRule = ruleFactory.create(parsed, path);

		renderingCopier.copyRenderingFields(oldRule, newRule);

		int replacements = replacer.replaceInTables(oldRule, newRule);
		replacer.registerMissingItemAssociations(oldRule, newRule);
		registry.put(slotType, slotIndex, newRule);

		updateIconsInvoker.invokeUpdateIconsIfPresent(newRule);
		pathNormalizer.normalizeRuleTexturePaths(newRule, slotType, slotIndex);
		textureRegistrar.ensureStandaloneTexturesRegistered(newRule, slotType, slotIndex);
		bakedModelInstaller.installSlotBakedModelFull(newRule, slotType, slotIndex);

		ModLogger.get().info("CIT rule for slot {}:{} replaced ({} table cells updated)", slotType.protocolName(), slotIndex, replacements);
		return true;
	}

	private String resolvePathForSlot(Object oldRule, SlotType slotType, int slotIndex) {
		String basePath = readPath(oldRule);
		String name = FieldAccess.readString(oldRule, "name");
		if (basePath != null && !basePath.isEmpty() && name != null && !name.isEmpty()) {
			String normalizedBase = basePath.startsWith("/") ? basePath : "/" + basePath;
			if (normalizedBase.endsWith("/")) normalizedBase = normalizedBase.substring(0, normalizedBase.length() - 1);
			return normalizedBase + "/" + name + ".properties";
		}
		return "/mcpatcher/cit/_live/" + slotType.protocolName() + "_" + CitBakedModelInstaller.pad3(slotIndex) + ".properties";
	}

	private String readPath(Object rule) {
		if (resolver.pathField() != null) {
			try {
				Object value = resolver.pathField().get(rule);
				if (value instanceof String) return (String) value;
			} catch (Throwable ignored) {
			}
		}
		for (String candidate : new String[]{"basePath", "path"}) {
			String value = FieldAccess.readString(rule, candidate);
			if (value != null) return value;
		}
		return null;
	}

	private Method cachedUpdateModelTexture() {
		Method hit = cachedUpdateModelTextureMethod;
		if (hit != null) return hit;
		try {
			Method m = resolver.customItemPropertiesClass().getDeclaredMethod(
					"updateModelTexture", TextureMap.class, ItemModelGenerator.class);
			m.setAccessible(true);
			cachedUpdateModelTextureMethod = m;
			return m;
		} catch (Throwable t) {
			ModLogger.get().warn("CustomItemProperties.updateModelTexture not found: {}", t.toString());
			return null;
		}
	}

	private ItemModelGenerator cachedItemModelGenerator() {
		ItemModelGenerator hit = cachedItemModelGenerator;
		if (hit != null) return hit;
		try {
			Field f = resolver.customItemsClass().getDeclaredField("itemModelGenerator");
			f.setAccessible(true);
			Object v = f.get(null);
			if (v instanceof ItemModelGenerator) {
				cachedItemModelGenerator = (ItemModelGenerator) v;
				return cachedItemModelGenerator;
			}
		} catch (Throwable ignored) {
		}
		cachedItemModelGenerator = new ItemModelGenerator();
		return cachedItemModelGenerator;
	}
}
