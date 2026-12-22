package yesman.epicfight.mixin.client;

import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

/// Gives shader packs the texture center of the whole face for each triangle, applied after the mixin of Iris that adds fillExtendedData
@Mixin(value = BufferBuilder.class, priority = 1500)
public abstract class MixinBufferBuilderIris {
	@Shadow private long vertexPointer;
	@Shadow @Final private VertexFormat format;
	@Shadow @Final private int[] offsetsByElement;
	
	@ModifyVariable(method = "fillExtendedData(I)V", at = @At(value = "STORE", ordinal = 2), index = 3, remap = false, require = 0)
	private float epicfight$midU(float average, int vertexAmount) {
		return vertexAmount == 3 ? this.epicfight$faceCenter(0) : average;
	}
	
	@ModifyVariable(method = "fillExtendedData(I)V", at = @At(value = "STORE", ordinal = 2), index = 4, remap = false, require = 0)
	private float epicfight$midV(float average, int vertexAmount) {
		return vertexAmount == 3 ? this.epicfight$faceCenter(4) : average;
	}
	
	@Unique
	private float epicfight$faceCenter(int axisOffset) {
		long stride = this.format.getVertexSize();
		long uv = this.offsetsByElement[VertexFormatElement.UV0.id()] + axisOffset;
		float first = MemoryUtil.memGetFloat(this.vertexPointer - stride * 2 + uv);
		float second = MemoryUtil.memGetFloat(this.vertexPointer - stride + uv);
		float third = MemoryUtil.memGetFloat(this.vertexPointer + uv);
		
		return (Math.min(first, Math.min(second, third)) + Math.max(first, Math.max(second, third))) * 0.5F;
	}
}
