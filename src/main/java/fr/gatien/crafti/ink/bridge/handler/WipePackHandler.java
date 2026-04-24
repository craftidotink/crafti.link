package fr.gatien.crafti.ink.bridge.handler;

import com.google.gson.JsonObject;
import fr.gatien.crafti.ink.bridge.protocol.AckResponder;
import fr.gatien.crafti.ink.core.ModLogger;
import fr.gatien.crafti.ink.livepack.LivePackService;

public final class WipePackHandler implements IMessageHandler {

	private final LivePackService packService;

	public WipePackHandler(LivePackService packService) {
		this.packService = packService;
	}

	@Override
	public void handle(JsonObject message, AckResponder ack) {
		// just FS, no mc thread hop. pushFiles right after will re-lay everything
		try {
			packService.wipePackContents();
			ack.ok();
		} catch (Exception e) {
			ModLogger.get().error("wipe_pack failed", e);
			ack.error(e.getMessage());
		}
	}
}
