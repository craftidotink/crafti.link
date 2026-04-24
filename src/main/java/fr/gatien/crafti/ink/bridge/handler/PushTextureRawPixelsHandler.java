package fr.gatien.crafti.ink.bridge.handler;

import com.google.gson.JsonObject;
import fr.gatien.crafti.ink.bridge.protocol.AckResponder;
import fr.gatien.crafti.ink.bridge.protocol.JsonFields;
import fr.gatien.crafti.ink.common.Base64s;
import fr.gatien.crafti.ink.core.ModLogger;
import fr.gatien.crafti.ink.render.texture.TextureSwapService;

public final class PushTextureRawPixelsHandler implements IMessageHandler {

	private final TextureSwapService textureSwap;

	public PushTextureRawPixelsHandler(TextureSwapService textureSwap) {
		this.textureSwap = textureSwap;
	}

	@Override
	public void handle(JsonObject message, AckResponder ack) {
		String location = JsonFields.string(message, "location");
		String rgbaBase64 = JsonFields.string(message, "rgbaBase64");
		Integer width = JsonFields.integer(message, "width");
		Integer height = JsonFields.integer(message, "height");
		if (location == null || rgbaBase64 == null || width == null || height == null) {
			ack.error("push_texture_raw_pixels missing fields");
			return;
		}
		byte[] rgba = Base64s.tryDecode(rgbaBase64);
		if (rgba == null) {
			ack.error("invalid base64");
			return;
		}

		textureSwap.swapRawRgba(location, rgba, width, height, (ok, error) -> {
			if (!ack.hasId()) {
				if (!ok) ModLogger.get().warn("Raw swap failed for {}: {}", location, error);
				return;
			}
			if (ok) ack.ok();
			else ack.error(error);
		});
	}
}
