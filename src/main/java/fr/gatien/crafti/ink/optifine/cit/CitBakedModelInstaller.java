package fr.gatien.crafti.ink.optifine.cit;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.util.ResourceLocation;
import fr.gatien.crafti.ink.core.ModLogger;
import fr.gatien.crafti.ink.optifine.reflect.FieldAccess;
import fr.gatien.crafti.ink.render.model.LiveSlotModel;
import fr.gatien.crafti.ink.render.model.ModelJsonTransforms;
import fr.gatien.crafti.ink.slot.SlotType;

final class CitBakedModelInstaller {

	private final CitClassResolver resolver;

	CitBakedModelInstaller(CitClassResolver resolver) {
		this.resolver = resolver;
	}

	void installSlotBakedModelFull(Object rule, SlotType slotType, int slotIndex) {
		if (slotType != SlotType.ITEM) return;
		String modelJsonText = readSlotModelJson(slotType, slotIndex);
		if (modelJsonText == null) {
			Object existing = FieldAccess.read(resolver.customItemPropertiesClass(), rule, "bakedModelFull");
			if (!(existing instanceof LiveSlotModel)) return;
			FieldAccess.write(resolver.customItemPropertiesClass(), rule, "bakedModelFull", null);
			ModLogger.get().info("Slot {}:{} cleared previous wrapper (no model JSON on disk)", slotType.protocolName(), slotIndex);
			return;
		}
		ItemCameraTransforms transforms = ModelJsonTransforms.buildFromJson(modelJsonText);
		boolean builtInRenderer = isBuiltInEntityModel(modelJsonText);
		IBakedModel base = selectBaseModel(rule, builtInRenderer);
		LiveSlotModel wrapper = new LiveSlotModel(base, transforms, builtInRenderer);
		if (FieldAccess.write(resolver.customItemPropertiesClass(), rule, "bakedModelFull", wrapper)) {
			ModLogger.get().info("Slot {}:{} wrapper installed (builtInRenderer={}, baseModel={})",
					slotType.protocolName(), slotIndex, builtInRenderer, base == null ? "null" : base.getClass().getSimpleName());
		} else {
			ModLogger.get().warn("Could not install bakedModelFull wrapper for slot {}:{}", slotType.protocolName(), slotIndex);
		}
	}

	String readSlotModelJson(SlotType slotType, int slotIndex) {
		String local = pad3(slotIndex);
		ResourceLocation rl = new ResourceLocation("minecraft", "mcpatcher/cit/_live/" + slotType.protocolName() + "_" + local + "_model.json");
		try {
			IResourceManager rm = Minecraft.getMinecraft().getResourceManager();
			IResource res = rm.getResource(rl);
			InputStream in = res.getInputStream();
			try {
				ByteArrayOutputStream buffer = new ByteArrayOutputStream();
				byte[] chunk = new byte[4096];
				int read;
				while ((read = in.read(chunk)) != -1) {
					buffer.write(chunk, 0, read);
				}
				return new String(buffer.toByteArray(), StandardCharsets.UTF_8);
			} finally {
				in.close();
			}
		} catch (Throwable ignored) {
			return null;
		}
	}

	// chests/skulls/shields etc - parent is "builtin/entity", they get drawn by a
	// TileEntityItemStackRenderer, not by the usual baked-quad path. we skip baking a base model.
	static boolean isBuiltInEntityModel(String modelJsonText) {
		if (modelJsonText == null) return false;
		return modelJsonText.contains("builtin/entity");
	}

	IBakedModel selectBaseModel(Object rule, boolean builtInRenderer) {
		if (builtInRenderer) return null;
		Object texture = FieldAccess.read(resolver.customItemPropertiesClass(), rule, "bakedModelTexture");
		return texture instanceof IBakedModel ? (IBakedModel) texture : null;
	}

	// editor writes item_000, item_001... zero-padded to 3 digits so the paths sort right
	static String pad3(int n) {
		if (n < 0) return String.valueOf(n);
		if (n < 10) return "00" + n;
		if (n < 100) return "0" + n;
		return String.valueOf(n);
	}
}
