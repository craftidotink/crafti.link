package fr.gatien.crafti.ink.bridge.handler;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import fr.gatien.crafti.ink.bridge.protocol.AckResponder;
import fr.gatien.crafti.ink.bridge.protocol.JsonFields;
import fr.gatien.crafti.ink.core.ModLogger;
import fr.gatien.crafti.ink.livepack.LivePackService;

public final class RemoveFilesHandler implements IMessageHandler {

	private final LivePackService packService;

	public RemoveFilesHandler(LivePackService packService) {
		this.packService = packService;
	}

	@Override
	public void handle(JsonObject message, AckResponder ack) {
		boolean requireReload = JsonFields.bool(message, "requireReload", false);
		List<String> paths = new ArrayList<>();
		if (message.has("paths") && message.get("paths").isJsonArray()) {
			for (JsonElement el : message.getAsJsonArray("paths")) {
				if (el.isJsonPrimitive()) paths.add(el.getAsString());
			}
		}
		try {
			packService.removeFiles(paths, requireReload, ack::ok);
		} catch (Exception e) {
			ModLogger.get().error("remove_files failed", e);
			ack.error(e.getMessage());
		}
	}
}
