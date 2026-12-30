package yesman.epicfight.api.client.event.types.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.api.event.CancelableEvent;
import yesman.epicfight.api.event.Event;
import yesman.epicfight.client.renderer.patched.entity.PatchedEntityRenderer;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public class PrepareModelEvent extends Event implements CancelableEvent {
	private final SkinnedMesh mesh;
	private final LivingEntityPatch<?> entitypatch;
	private final SubmitNodeCollector collector;
	private final PoseStack poseStack;
	private final int packedLight;
	private final float partialTicks;
	private final PatchedEntityRenderer<?, ?, ?, ?> renderer;
	
	public PrepareModelEvent(PatchedEntityRenderer<?, ?, ?, ?> renderer, SkinnedMesh mesh, LivingEntityPatch<?> entitypatch, SubmitNodeCollector collector, PoseStack poseStack, int packedLight, float partialTicks) {
		this.renderer = renderer;
		this.mesh = mesh;
		this.entitypatch = entitypatch;
		this.collector = collector;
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

	public SubmitNodeCollector getCollector() {
		return this.collector;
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
