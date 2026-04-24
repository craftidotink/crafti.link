package fr.gatien.crafti.ink.render.model;

import com.google.gson.JsonObject;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import fr.gatien.crafti.ink.common.IAsyncCallback;
import fr.gatien.crafti.ink.common.MainThread;
import fr.gatien.crafti.ink.core.ModLogger;
import fr.gatien.crafti.ink.optifine.cit.CitInjector;
import fr.gatien.crafti.ink.slot.SlotLocationPattern;
import fr.gatien.crafti.ink.slot.SlotRef;

public final class ModelTransformService {

	private final BakedModelRegistry registry = new BakedModelRegistry();
	private CitInjector citInjector;

	public ModelTransformService() {
	}

	// CIT injector is just a fallback for _live/{type}_{NNN}_model paths
	public void setCitInjector(CitInjector injector) {
		this.citInjector = injector;
	}

	public void applyTransforms(String location, JsonObject transforms, IAsyncCallback callback) {
		MainThread.run(() -> {
			boolean ok = false;
			String error = null;
			try {
				ok = doApply(location, transforms);
				if (!ok) error = "model not found for location " + location;
			} catch (Throwable t) {
				ModLogger.get().error("Live model transform failed for {}", location, t);
				error = t.getMessage();
			}
			if (callback != null) callback.onComplete(ok, error);
		});
	}

	@SubscribeEvent
	public void onModelBake(ModelBakeEvent event) {
		registry.rebuild(event.modelRegistry);
	}

	private boolean doApply(String location, JsonObject transforms) {
		IBakedModel model = registry.lookup(location);
		if (model == null && registry.isEmpty()) {
			registry.rebuildFromCurrentModelManager();
			model = registry.lookup(location);
		}
		if (model == null && citInjector != null) {
			SlotRef slot = SlotLocationPattern.matchLiveModelLocation(location);
			if (slot != null) model = citInjector.getBakedModelForSlot(slot.type(), slot.index());
		}
		if (model == null) return false;

		return CameraTransformMutator.mutate(location, model, transforms);
	}
}
