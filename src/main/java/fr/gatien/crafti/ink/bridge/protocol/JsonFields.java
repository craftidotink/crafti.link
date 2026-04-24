package fr.gatien.crafti.ink.bridge.protocol;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public final class JsonFields {

	private JsonFields() {}

	public static String typeOf(JsonObject obj) {
		return string(obj, "type");
	}

	public static Long idOf(JsonObject obj) {
		if (obj == null || !obj.has("id")) return null;
		JsonElement el = obj.get("id");
		if (el == null || !el.isJsonPrimitive()) return null;
		try {
			return el.getAsLong();
		} catch (NumberFormatException e) {
			return null;
		}
	}

	public static String string(JsonObject obj, String field) {
		if (obj == null || !obj.has(field)) return null;
		JsonElement el = obj.get(field);
		if (el == null || !el.isJsonPrimitive()) return null;
		return el.getAsString();
	}

	public static boolean bool(JsonObject obj, String field, boolean fallback) {
		if (obj == null || !obj.has(field)) return fallback;
		JsonElement el = obj.get(field);
		if (el == null || !el.isJsonPrimitive()) return fallback;
		try {
			return el.getAsBoolean();
		} catch (Exception e) {
			return fallback;
		}
	}

	public static Integer integer(JsonObject obj, String field) {
		if (obj == null || !obj.has(field)) return null;
		JsonElement el = obj.get(field);
		if (el == null || !el.isJsonPrimitive()) return null;
		try {
			return el.getAsInt();
		} catch (NumberFormatException e) {
			return null;
		}
	}

	public static JsonObject object(JsonObject obj, String field) {
		if (obj == null || !obj.has(field)) return null;
		JsonElement el = obj.get(field);
		if (el == null || !el.isJsonObject()) return null;
		return el.getAsJsonObject();
	}
}
