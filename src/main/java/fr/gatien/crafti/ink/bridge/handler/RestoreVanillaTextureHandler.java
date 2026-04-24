package fr.gatien.crafti.ink.bridge.handler;

import com.google.gson.JsonObject;
import fr.gatien.crafti.ink.bridge.protocol.AckResponder;
import fr.gatien.crafti.ink.bridge.protocol.JsonFields;
import fr.gatien.crafti.ink.common.MainThread;
import fr.gatien.crafti.ink.core.ModLogger;
import fr.gatien.crafti.ink.render.texture.TextureSwapService;
import fr.gatien.crafti.ink.render.texture.VanillaTextureReader;

public final class RestoreVanillaTextureHandler implements IMessageHandler {

	private final TextureSwapService textureSwap;

	public RestoreVanillaTextureHandler(TextureSwapService textureSwap) {
		this.textureSwap = textureSwap;
	}

	@Override
	public void handle(JsonObject message, AckResponder ack) {
		String location = JsonFields.string(message, "location");
		if (location == null || location.isEmpty()) {
			ack.error("restore_vanilla_texture missing 'location'");
			return;
		}

		// mc thread - default resource pack + the swap are both client-only
		MainThread.run(() -> {
			byte[] vanillaBytes;
			try {
				vanillaBytes = VanillaTextureReader.readPngBytes(location);
			} catch (Throwable t) {
				ModLogger.get().warn("restore_vanilla_texture: could not read vanilla bytes for {}: {}",
						location, t.toString());
				ack.error("vanilla resource not found: " + t.getMessage());
				return;
			}

			textureSwap.swap(location, vanillaBytes, (ok, error) -> {
				if (!ack.hasId()) {
					if (!ok) ModLogger.get().warn("Restore swap failed for {}: {}", location, error);
					return;
				}
				if (ok) ack.ok();
				else ack.error(error);
			});
		});
	}
}
