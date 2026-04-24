package fr.gatien.crafti.ink.bridge.handler;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import fr.gatien.crafti.ink.bridge.protocol.AckResponder;
import fr.gatien.crafti.ink.bridge.protocol.JsonFields;
import fr.gatien.crafti.ink.core.ModLogger;
import fr.gatien.crafti.ink.livepack.FileEntry;
import fr.gatien.crafti.ink.livepack.LivePackService;

public final class PushFilesHandler implements IMessageHandler {

	private final LivePackService packService;

	public PushFilesHandler(LivePackService packService) {
		this.packService = packService;
	}

	@Override
	public void handle(JsonObject message, AckResponder ack) {
		boolean requireReload = JsonFields.bool(message, "requireReload", false);
		String reloadLabel = JsonFields.string(message, "reloadLabel");
		List<FileEntry> files = new ArrayList<>();
		if (message.has("files") && message.get("files").isJsonArray()) {
			JsonArray arr = message.getAsJsonArray("files");
			for (JsonElement el : arr) {
				if (!el.isJsonObject()) continue;
				JsonObject file = el.getAsJsonObject();
				String path = JsonFields.string(file, "path");
				String content = JsonFields.string(file, "contentBase64");
				if (path == null || content == null) continue;
				files.add(new FileEntry(path, content));
			}
		}
		try {
			packService.pushFiles(files, requireReload, reloadLabel, ack::ok);
		} catch (Exception e) {
			ModLogger.get().error("push_files failed", e);
			ack.error(e.getMessage());
		}
	}
}
