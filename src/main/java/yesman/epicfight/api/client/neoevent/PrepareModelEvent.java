package yesman.epicfight.api.client.neoevent;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.client.renderer.patched.entity.PatchedEntityRenderer;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/// Kept so addons made for older versions still work, new ones use [EpicFightClientEventHooks.Render#PREPARE_MODEL_TO_RENDER].
@Deprecated
public class PrepareModelEvent extends Event implements ICancellableEvent {
	private final SkinnedMesh mesh;
	private final LivingEntityPatch<?> entitypatch;
	private final MultiBufferSource buffer;
	private final PoseStack poseStack;
	private final int packedLight;
	private final float partialTicks;
	
	private final PatchedEntityRenderer<?, ?, ?, ?> renderer;
	
	public PrepareModelEvent(PatchedEntityRenderer<?, ?, ?, ?> renderer, SkinnedMesh mesh, LivingEntityPatch<?> entitypatch, MultiBufferSource buffer, PoseStack poseStack, int packedLight, float partialTicks) {
		this.renderer = renderer;
		this.mesh = mesh;
		this.entitypatch = entitypatch;
		this.buffer = buffer;
		this.poseStack = poseStack;
		this.packedLight = packedLight;
		this.partialTicks = partialTicks;
	}

	public SkinnedMesh getMesh() {
		return this.mesh;
	}
	
	public LivingEntityPatch<?> getEntityPatch() {
		return this.entitypatch;
	}

	public MultiBufferSource getBuffer() {
		return this.buffer;
	}

	public PoseStack getPoseStack() {
		return this.poseStack;
	}

	public int getPackedLight() {
		return this.packedLight;
	}

	public float getPartialTicks() {
		return this.partialTicks;
	}

	public PatchedEntityRenderer<?, ?, ?, ?> getRenderer() {
		return this.renderer;
	}
}
