package yesman.epicfight.client.particle;

import java.util.List;


import com.google.common.collect.Lists;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.ParticleGroupRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.client.animation.property.TrailInfo;
import yesman.epicfight.client.renderer.EpicFightRenderTypes;
import yesman.epicfight.world.capabilities.entitypatch.EntityPatch;

public abstract class AbstractTrailParticle<T extends EntityPatch<?>> extends GeometryParticle {
	protected float rCol, gCol, bCol;
	protected float alpha = 1.0F;
	protected final TrailInfo trailInfo;
	protected final T owner;
	protected final List<TrailEdge> trailEdges;
	protected float startEdgeCorrection = 0.0F;
	protected boolean shouldRemove;
	
	protected AbstractTrailParticle(ClientLevel level, T entitypatch, TrailInfo trailInfo) {
		super(level, 0, 0, 0);
		
		this.hasPhysics = false;
		this.owner = entitypatch;
		this.trailEdges = Lists.newArrayList();
		this.trailInfo = trailInfo;
		
		Vec3 entityPos = entitypatch.getOriginal().position();
		this.move(entityPos.x, entityPos.y + entitypatch.getOriginal().getEyeHeight(), entityPos.z);
		
		float size = (float)Math.max(this.trailInfo.start().length(), this.trailInfo.end().length()) * 2.0F;
		this.setSize(size, size);
		
		this.rCol = Math.max(this.trailInfo.rCol(), 0.0F);
		this.gCol = Math.max(this.trailInfo.gCol(), 0.0F);
		this.bCol = Math.max(this.trailInfo.bCol(), 0.0F);
	}
	
	/**
	 * For datapack editor
	 */
	@Deprecated
	protected AbstractTrailParticle(T entitypatch, TrailInfo trailInfo) {
		super(null, 0, 0, 0);
		
		this.owner = entitypatch;
		this.trailEdges = Lists.newArrayList();
		this.trailInfo = trailInfo;
		this.rCol = Math.max(this.trailInfo.rCol(), 0.0F);
		this.gCol = Math.max(this.trailInfo.gCol(), 0.0F);
		this.bCol = Math.max(this.trailInfo.bCol(), 0.0F);
	}
	
	protected abstract boolean canContinue();
	
	protected boolean canCreateNextCurve() {
		return this.age % this.trailInfo.updateInterval() == 0 && !this.removed;
	}
	
	protected abstract void createNextCurve();
	
	public void tick() {
		if (this.shouldRemove) {
			if (this.age >= this.lifetime) {
				this.remove();
			}
		} else {
			if (!this.canContinue()) {
				this.shouldRemove = true;
				this.lifetime = this.age + this.trailInfo.trailLifetime();
			}
		}
		
		this.age++;
		this.trailEdges.removeIf(v -> !v.isAlive());
		
		if (!this.canCreateNextCurve()) {
			return;
		}
		
		this.createNextCurve();
	}
	
    @Override
    protected ParticleGroupRenderState captureGeometry(Camera camera, float partialTick) {
        TrailStrip strip = this.captureStrip(partialTick);
        if (strip == null) {
            return null;
        }
        PoseStack pose = new PoseStack();
        var layer = EpicFightRenderTypes.trail(this.trailInfo.texturePath());
        Vec3 origin = camera.position();
        return (collector, cameraState) -> collector.submitCustomGeometry(pose, layer,
            (framePose, output) -> strip.write(framePose, output, origin));
    }

    @Override
    protected AABB geometryBounds() {
        if (this.trailEdges.isEmpty()) {
            return this.getBoundingBox();
        }
        Vec3 initial = this.trailEdges.getFirst().start;
        double minX = initial.x, minY = initial.y, minZ = initial.z;
        double maxX = initial.x, maxY = initial.y, maxZ = initial.z;
        for (TrailEdge edge : this.trailEdges) {
            minX = Math.min(minX, Math.min(edge.start.x, edge.end.x));
            minY = Math.min(minY, Math.min(edge.start.y, edge.end.y));
            minZ = Math.min(minZ, Math.min(edge.start.z, edge.end.z));
            maxX = Math.max(maxX, Math.max(edge.start.x, edge.end.x));
            maxY = Math.max(maxY, Math.max(edge.start.y, edge.end.y));
            maxZ = Math.max(maxZ, Math.max(edge.start.z, edge.end.z));
        }
        return new AABB(minX, minY, minZ, maxX, maxY, maxZ).inflate(.01);
    }

    public void submitPreview(PoseStack pose, SubmitNodeCollector collector, float partialTick) {
        TrailStrip strip = this.captureStrip(partialTick);
        if (strip != null) {
            collector.submitCustomGeometry(pose, EpicFightRenderTypes.trail(this.trailInfo.texturePath()),
                (frame, output) -> strip.write(frame, output, Vec3.ZERO));
        }
    }

    private TrailStrip captureStrip(float partialTick) {
        int segmentCount = this.trailEdges.size() - 1;
        if (segmentCount < 1) {
            return null;
        }
        boolean startFade = this.trailEdges.getFirst().lifetime == 1;
        boolean endFade = this.trailEdges.getLast().lifetime == this.trailInfo.trailLifetime();
        int interpolatedEdges = this.trailInfo.interpolateCount() * 2;
        float start = this.startEdgeCorrection + (startFade ? interpolatedEdges * partialTick : 0);
        float end = segmentCount - (endFade ? interpolatedEdges * (1.0F - partialTick) : 0);
        float fade = 1.0F;
        if (this.shouldRemove) {
            float ticksLeft = this.lifetime - this.age;
            if (!TrailInfo.isValidTime(this.trailInfo.fadeTime())) {
                ticksLeft += 1.0F - partialTick;
            }
            fade = Math.clamp(ticksLeft / this.trailInfo.trailLifetime(), 0, 1);
        }

        List<TrailStrip.Edge> points = this.trailEdges.stream()
            .map(edge -> new TrailStrip.Edge(edge.start, edge.end))
            .toList();
        return new TrailStrip(points, start, end, this.rCol, this.gCol, this.bCol,
            this.alpha * fade, this.getLightCoords(partialTick));
    }

	protected void makeTrailEdges(List<Vec3> startPositions, List<Vec3> endPositions, List<TrailEdge> dest) {
		for (int i = 0; i < startPositions.size(); i++) {
			dest.add(new TrailEdge(startPositions.get(i), endPositions.get(i), this.trailInfo.trailLifetime()));
		}
	}
	
	@Override
	protected int getLightCoords(float partialTick) {
		if (this.level == null) {
			return LightCoordsUtil.FULL_BRIGHT;
		}
		TrailEdge latest = this.trailEdges.getLast();
		BlockPos position = BlockPos.containing(latest.start.lerp(latest.end, 0.5));
		if (!this.level.hasChunkAt(position)) {
			return super.getLightCoords(partialTick);
		}
		int ambient = LightCoordsUtil.getLightCoords(this.level, position);
		int block = Math.clamp(Math.max(this.trailInfo.blockLight(), LightCoordsUtil.block(ambient)), 0, 15);
		int sky = Math.clamp(Math.max(this.trailInfo.skyLight(), LightCoordsUtil.sky(ambient)), 0, 15);
		return LightCoordsUtil.pack(block, sky);
	}
	
	public static class TrailEdge {
		public final Vec3 start;
		public final Vec3 end;
		public int lifetime;
		
		public TrailEdge(Vec3 start, Vec3 end, int lifetime) {
			this.start = start;
			this.end = end;
			this.lifetime = lifetime;
		}
		
		public boolean isAlive() {
			return --this.lifetime > 0;
		}
	}
}
