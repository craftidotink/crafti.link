package fr.gatien.crafti.ink.render.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ItemTransformVec3f;
import org.lwjgl.util.vector.Vector3f;

public final class ModelJsonTransforms {

	private ModelJsonTransforms() {}

	public static ItemCameraTransforms buildFromJson(String modelJsonText) {
		JsonObject display = parseDisplay(modelJsonText);
		return new ItemCameraTransforms(
				buildPerspective(display, "thirdperson"),
				buildPerspective(display, "firstperson"),
				buildPerspective(display, "head"),
				buildPerspective(display, "gui"),
				buildPerspective(display, "ground"),
				buildPerspective(display, "fixed"));
	}

	private static JsonObject parseDisplay(String modelJsonText) {
		if (modelJsonText == null || modelJsonText.isEmpty()) return null;
		try {
			JsonElement root = new JsonParser().parse(modelJsonText);
			if (!root.isJsonObject()) return null;
			JsonElement display = root.getAsJsonObject().get("display");
			return display != null && display.isJsonObject() ? display.getAsJsonObject() : null;
		} catch (Throwable ignored) {
			return null;
		}
	}

	private static ItemTransformVec3f buildPerspective(JsonObject display, String key) {
		Vector3f rotation = new Vector3f();
		Vector3f translation = new Vector3f();
		// scale defaults to 1,1,1 not 0 - same as the vanilla model loader
		Vector3f scale = new Vector3f(1.0F, 1.0F, 1.0F);
		if (display != null && display.has(key)) {
			JsonElement el = display.get(key);
			if (el != null && el.isJsonObject()) {
				JsonObject perspective = el.getAsJsonObject();
				readVector(rotation, perspective, "rotation");
				readVector(translation, perspective, "translation");
				readVector(scale, perspective, "scale");
			}
		}
		return new ItemTransformVec3f(rotation, translation, scale);
	}

	private static void readVector(Vector3f target, JsonObject perspective, String key) {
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
