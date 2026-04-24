package fr.gatien.crafti.ink.bridge.handler;

import com.google.gson.JsonObject;
import fr.gatien.crafti.ink.bridge.protocol.AckResponder;
import fr.gatien.crafti.ink.livepack.LivePackService;

public final class ReloadHandler implements IMessageHandler {

	private final LivePackService packService;

	public ReloadHandler(LivePackService packService) {
		this.packService = packService;
	}

	@Override
	public void handle(JsonObject message, AckResponder ack) {
		packService.requestReload(ack::ok);
	}
}
