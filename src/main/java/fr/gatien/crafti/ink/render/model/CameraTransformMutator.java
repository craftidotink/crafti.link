package fr.gatien.crafti.ink.render.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ItemTransformVec3f;
import net.minecraft.client.resources.model.IBakedModel;
import org.lwjgl.util.vector.Vector3f;
import fr.gatien.crafti.ink.core.ModLogger;

public final class CameraTransformMutator {

	private CameraTransformMutator() {}

	public static boolean mutate(String location, IBakedModel model, JsonObject transforms) {
		if (model == null) return false;

		ItemCameraTransforms ict = model.getItemCameraTransforms();
		// DEFAULT is a shared singleton, writing to it would leak into every item
		if (ict == null || ict == ItemCameraTransforms.DEFAULT) {
			ModLogger.get().warn("Refusing to mutate DEFAULT ItemCameraTransforms for {}", location);
			return false;
		}

		mutatePerspective(ict, ItemCameraTransforms.TransformType.THIRD_PERSON, "thirdperson", transforms, location);
		mutatePerspective(ict, ItemCameraTransforms.TransformType.FIRST_PERSON, "firstperson", transforms, location);
		mutatePerspective(ict, ItemCameraTransforms.TransformType.GUI, "gui", transforms, location);
		mutatePerspective(ict, ItemCameraTransforms.TransformType.GROUND, "ground", transforms, location);
		mutatePerspective(ict, ItemCameraTransforms.TransformType.HEAD, "head", transforms, location);
		mutatePerspective(ict, ItemCameraTransforms.TransformType.FIXED, "fixed", transforms, location);
		return true;
	}

	private static void mutatePerspective(ItemCameraTransforms ict, ItemCameraTransforms.TransformType type, String jsonKey, JsonObject transforms, String location) {
		if (transforms == null || !transforms.has(jsonKey)) return;
		JsonElement el = transforms.get(jsonKey);
		if (el == null || !el.isJsonObject()) return;
		JsonObject perspective = el.getAsJsonObject();

		ItemTransformVec3f target = ict.getTransform(type);
		if (target == null || target == ItemTransformVec3f.DEFAULT) {
			ModLogger.get().warn("Cannot mutate DEFAULT perspective '{}' for {} (use wrapper or re-bake model)", jsonKey, location);
			return;
		}

		writeVector(target.scale, perspective, "scale");
		writeVector(target.rotation, perspective, "rotation");
		writeVector(target.translation, perspective, "translation");
	}

	private static void writeVector(Vector3f target, JsonObject perspective, String key) {
		if (target == null || !perspective.has(key)) return;
		JsonElement el = perspective.get(key);
		if (el == null || !el.isJsonArray()) return;
		JsonArray arr = el.getAsJsonArray();
		if (arr.size() != 3) return;
		try {
			target.x = arr.get(0).getAsFloat();
			target.y = arr.get(1).getAsFloat();
			target.z = arr.get(2).getAsFloat();
		} catch (Exception ignored) {
		}
	}
}
