package fr.gatien.crafti.ink.bridge.handler;

import com.google.gson.JsonObject;
import fr.gatien.crafti.ink.bridge.protocol.AckResponder;
import fr.gatien.crafti.ink.bridge.protocol.JsonFields;
import fr.gatien.crafti.ink.core.ModLogger;
import fr.gatien.crafti.ink.livepack.LivePackService;

public final class InitPackHandler implements IMessageHandler {

	private final LivePackService packService;

	public InitPackHandler(LivePackService packService) {
		this.packService = packService;
	}

	@Override
	public void handle(JsonObject message, AckResponder ack) {
		String mcmeta = JsonFields.string(message, "mcmeta");
		String cover = JsonFields.string(message, "coverPngBase64");
		if (mcmeta == null) {
			ack.error("init_pack missing 'mcmeta'");
			return;
		}
		try {
			packService.initPack(mcmeta, cover, ack::ok);
		} catch (Exception e) {
			ModLogger.get().error("init_pack failed", e);
			ack.error(e.getMessage());
		}
	}
}
