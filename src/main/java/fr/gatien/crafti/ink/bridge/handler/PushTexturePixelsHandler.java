package fr.gatien.crafti.ink.bridge.handler;

import com.google.gson.JsonObject;
import fr.gatien.crafti.ink.bridge.protocol.AckResponder;
import fr.gatien.crafti.ink.bridge.protocol.JsonFields;
import fr.gatien.crafti.ink.common.Base64s;
import fr.gatien.crafti.ink.core.ModLogger;
import fr.gatien.crafti.ink.render.texture.TextureSwapService;

public final class PushTexturePixelsHandler implements IMessageHandler {

	private final TextureSwapService textureSwap;

	public PushTexturePixelsHandler(TextureSwapService textureSwap) {
		this.textureSwap = textureSwap;
	}

	@Override
	public void handle(JsonObject message, AckResponder ack) {
		String location = JsonFields.string(message, "location");
		String pngBase64 = JsonFields.string(message, "pngBase64");
		if (location == null || pngBase64 == null) {
			ack.error("push_texture_pixels missing fields");
			return;
		}
		byte[] pngBytes = Base64s.tryDecode(pngBase64);
		if (pngBytes == null) {
			ack.error("invalid base64");
			return;
		}

		textureSwap.swap(location, pngBytes, (ok, error) -> {
			if (!ack.hasId()) {
				if (!ok) ModLogger.get().warn("Swap failed for {}: {}", location, error);
				return;
			}
			if (ok) ack.ok();
			else ack.error(error);
		});
	}
}
