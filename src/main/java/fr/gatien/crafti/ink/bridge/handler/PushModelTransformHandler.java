package fr.gatien.crafti.ink.bridge.handler;

import com.google.gson.JsonObject;
import fr.gatien.crafti.ink.bridge.protocol.AckResponder;
import fr.gatien.crafti.ink.bridge.protocol.JsonFields;
import fr.gatien.crafti.ink.core.ModLogger;
import fr.gatien.crafti.ink.render.model.ModelTransformService;

public final class PushModelTransformHandler implements IMessageHandler {

	private final ModelTransformService modelTransform;

	public PushModelTransformHandler(ModelTransformService modelTransform) {
		this.modelTransform = modelTransform;
	}

	@Override
	public void handle(JsonObject message, AckResponder ack) {
		String location = JsonFields.string(message, "location");
		JsonObject transforms = JsonFields.object(message, "transforms");
		if (location == null || transforms == null) {
			ack.error("push_model_transform missing fields");
			return;
		}

		modelTransform.applyTransforms(location, transforms, (ok, error) -> {
			if (!ack.hasId()) {
				if (!ok) ModLogger.get().warn("Model transform failed for {}: {}", location, error);
				return;
			}
			if (ok) ack.ok();
			else ack.error(error);
		});
	}
}
