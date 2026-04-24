package fr.gatien.crafti.ink.render.model;

import java.util.Collections;
import java.util.List;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.util.EnumFacing;

// wraps the base model just to override its camera transforms. OF renders CIT
// items through IBakedModel and ItemCameraTransforms is immutable per instance,
// so swapping the wrapper is the only clean way to live-edit the display block.
public final class LiveSlotModel implements IBakedModel {

	private final IBakedModel base;
	private final ItemCameraTransforms transforms;
	private final boolean builtInRenderer;

	public LiveSlotModel(IBakedModel base, ItemCameraTransforms transforms, boolean builtInRenderer) {
		this.base = base;
		this.transforms = transforms;
		this.builtInRenderer = builtInRenderer;
	}

	public ItemCameraTransforms getTransforms() {
		return transforms;
	}

	@Override
	public List<BakedQuad> getFaceQuads(EnumFacing side) {
		if (base == null) return Collections.emptyList();
		return base.getFaceQuads(side);
	}

	@Override
	public List<BakedQuad> getGeneralQuads() {
		if (base == null) return Collections.emptyList();
		return base.getGeneralQuads();
	}

	@Override
	public boolean isAmbientOcclusion() {
		return base != null && base.isAmbientOcclusion();
	}

	@Override
	public boolean isGui3d() {
		return base == null || base.isGui3d();
	}

	@Override
	public boolean isBuiltInRenderer() {
		if (builtInRenderer) return true;
		return base != null && base.isBuiltInRenderer();
	}

	@Override
	public TextureAtlasSprite getParticleTexture() {
		return base != null ? base.getParticleTexture() : null;
	}

	@Override
	public ItemCameraTransforms getItemCameraTransforms() {
		return transforms;
	}
}
