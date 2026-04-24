package fr.gatien.crafti.ink.render.texture;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import fr.gatien.crafti.ink.common.IAsyncCallback;
import fr.gatien.crafti.ink.common.MainThread;
import fr.gatien.crafti.ink.core.ModLogger;
import fr.gatien.crafti.ink.optifine.cit.CitInjector;
import fr.gatien.crafti.ink.slot.SlotLocationPattern;
import fr.gatien.crafti.ink.slot.SlotRef;

public final class TextureSwapService {

	private final AtlasSpriteIndex atlasSpriteIndex = new AtlasSpriteIndex();
	private final CitInjector citInjector;

	public TextureSwapService(CitInjector citInjector) {
		this.citInjector = citInjector;
	}

	@SubscribeEvent
	public void onTextureStitchPost(TextureStitchEvent.Post event) {
		atlasSpriteIndex.rebuild(event.map);
	}

	public void swap(String location, byte[] pngBytes, IAsyncCallback callback) {
		MainThread.run(() -> {
			boolean ok = false;
			String error = null;
			try {
				ok = doSwap(location, pngBytes);
				if (!ok) error = "target texture not found or dimension mismatch";
			} catch (Throwable t) {
				ModLogger.get().error("Live texture swap failed for {}", location, t);
				error = t.getMessage();
			}
			if (callback != null) callback.onComplete(ok, error);
		});
	}

	// raw rgba path for color drags 
	// skips png encode/decode, pre-packs ARGB
	// off-thread so the MC-thread step is basically memcpy + gl upload
	public void swapRawRgba(String location, byte[] rgbaBytes, int width, int height, IAsyncCallback callback) {
		final int[] argb;
		try {
			argb = ArgbPacker.packRgbaToArgb(rgbaBytes, width, height);
		} catch (Throwable t) {
			ModLogger.get().error("Raw pixel pack failed for {}", location, t);
			if (callback != null) callback.onComplete(false, t.getMessage());
			return;
		}
		MainThread.run(() -> {
			boolean ok = false;
			String error = null;
			try {
				ok = doSwapRawArgb(location, argb, width, height);
				if (!ok) error = "target texture not found or dimension mismatch";
			} catch (Throwable t) {
				ModLogger.get().error("Raw pixel swap failed for {}", location, t);
				error = t.getMessage();
			}
			if (callback != null) callback.onComplete(ok, error);
		});
	}

	private boolean doSwap(String location, byte[] pngBytes) throws Exception {
		TextureAtlasSprite sprite = atlasSpriteIndex.lookup(location);
		if (sprite == null && atlasSpriteIndex.isEmpty()) {
			atlasSpriteIndex.rebuild(Minecraft.getMinecraft().getTextureMapBlocks());
			sprite = atlasSpriteIndex.lookup(location);
		}
		SlotRef slot = citInjector != null ? SlotLocationPattern.matchLiveLocation(location) : null;
		if (sprite == null && slot != null) {
			sprite = citInjector.getSpriteForSlot(slot.type(), slot.index());
		}
		if (sprite != null) {
			boolean ok = AtlasSpriteUploader.uploadPng(sprite, pngBytes);
			if (ok && slot != null) citInjector.regenBakedModelForSlot(slot.type(), slot.index());
			return ok;
		}
		if (StandaloneTextureUploader.uploadPng(location, pngBytes)) return true;
		SwapDiagnostics.logSwapMiss(location, atlasSpriteIndex);
		return false;
	}

	private boolean doSwapRawArgb(String location, int[] argb, int width, int height) throws Exception {
		TextureAtlasSprite sprite = atlasSpriteIndex.lookup(location);
		if (sprite == null && atlasSpriteIndex.isEmpty()) {
			atlasSpriteIndex.rebuild(Minecraft.getMinecraft().getTextureMapBlocks());
			sprite = atlasSpriteIndex.lookup(location);
		}
		SlotRef slot = citInjector != null ? SlotLocationPattern.matchLiveLocation(location) : null;
		if (sprite == null && slot != null) {
			sprite = citInjector.getSpriteForSlot(slot.type(), slot.index());
		}
		if (sprite != null) {
			boolean ok = AtlasSpriteUploader.upload(sprite, argb, width, height);
			if (ok && slot != null) citInjector.regenBakedModelForSlot(slot.type(), slot.index());
			return ok;
		}
		return StandaloneTextureUploader.uploadRawArgb(location, argb, width, height);
	}
}
