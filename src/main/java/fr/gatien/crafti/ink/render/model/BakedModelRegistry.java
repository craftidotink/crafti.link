package fr.gatien.crafti.ink.render.model;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.util.IRegistry;
import net.minecraft.util.RegistrySimple;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import fr.gatien.crafti.ink.core.ModLogger;

public final class BakedModelRegistry {

	private static final String CIT_PATH_MARKER = "mcpatcher/cit";
	private static final String INVENTORY_VARIANT = "#inventory";

	private final ConcurrentMap<String, IBakedModel> modelsByLocation = new ConcurrentHashMap<>();
	private final ConcurrentMap<String, IBakedModel> modelsByLowerLocation = new ConcurrentHashMap<>();

	public void rebuild(IRegistry<ModelResourceLocation, IBakedModel> registry) {
		modelsByLocation.clear();
		modelsByLowerLocation.clear();
		if (registry == null) return;

		Set<ModelResourceLocation> keys = readKeys(registry);
		if (keys == null) return;

		int count = 0;
		for (ModelResourceLocation key : keys) {
			if (key == null) continue;
			String keyString = key.toString();
			if (!keyString.toLowerCase().contains(CIT_PATH_MARKER)) continue;
			IBakedModel model = registry.getObject(key);
			if (model == null) continue;
			modelsByLocation.put(keyString, model);
			modelsByLowerLocation.put(keyString.toLowerCase(), model);
			count++;
		}
		ModLogger.get().info("Live model index rebuilt with {} CIT entries", count);
	}

	public IBakedModel lookup(String location) {
		IBakedModel hit = modelsByLocation.get(location);
		if (hit != null) return hit;

		hit = modelsByLocation.get(location + INVENTORY_VARIANT);
		if (hit != null) return hit;

		String lower = location.toLowerCase();
		hit = modelsByLowerLocation.get(lower + INVENTORY_VARIANT);
		if (hit != null) return hit;

		hit = modelsByLowerLocation.get(lower);
		if (hit != null) return hit;

		for (Map.Entry<String, IBakedModel> entry : modelsByLocation.entrySet()) {
			if (entry.getKey().startsWith(location)) return entry.getValue();
		}
		for (Map.Entry<String, IBakedModel> entry : modelsByLowerLocation.entrySet()) {
			if (entry.getKey().startsWith(lower)) return entry.getValue();
		}
		return null;
	}

	public boolean isEmpty() {
		return modelsByLocation.isEmpty();
	}

	public void rebuildFromCurrentModelManager() {
		try {
			ModelManager manager = Minecraft.getMinecraft().getRenderItem().getItemModelMesher().getModelManager();
			IRegistry<ModelResourceLocation, IBakedModel> registry = ReflectionHelper.getPrivateValue(
					ModelManager.class,
					manager,
					"modelRegistry",   // dev
					"field_174958_a"   // srg
			);
			rebuild(registry);
		} catch (Throwable t) {
			ModLogger.get().error("Cannot read ModelManager.modelRegistry", t);
		}
	}

	@SuppressWarnings("unchecked")
	private static Set<ModelResourceLocation> readKeys(IRegistry<ModelResourceLocation, IBakedModel> registry) {
		if (registry instanceof RegistrySimple) {
			return ((RegistrySimple<ModelResourceLocation, IBakedModel>) registry).getKeys();
		}
		ModLogger.get().error("Unsupported model registry type: {}", registry.getClass().getName());
		return null;
	}
}
