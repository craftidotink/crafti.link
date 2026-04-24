package fr.gatien.crafti.ink.bridge.protocol;

import com.google.gson.JsonObject;

public final class Messages {

	public static final int PROTOCOL_VERSION = 1;

	private Messages() {}

	public static JsonObject buildReady(boolean hasOptifine, String mcVersion, String modVersion) {
		JsonObject obj = new JsonObject();
		obj.addProperty("type", MessageType.READY.wire());
		obj.addProperty("protocolVersion", PROTOCOL_VERSION);
		obj.addProperty("hasOptifine", hasOptifine);
		obj.addProperty("mcVersion", mcVersion);
		obj.addProperty("modVersion", modVersion);
		return obj;
	}

	public static JsonObject buildAck(long id, boolean ok, String error, String info) {
		JsonObject obj = new JsonObject();
		obj.addProperty("type", MessageType.ACK.wire());
		obj.addProperty("id", id);
		obj.addProperty("ok", ok);
		if (error != null) obj.addProperty("error", error);
		if (info != null) obj.addProperty("info", info);
		return obj;
	}
}
