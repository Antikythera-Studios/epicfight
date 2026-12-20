package yesman.epicfight.mixin.client;

import java.nio.ByteBuffer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexFormat;

/// Gives shader packs the texture center of the whole face for each triangle, applied after the mixin of Iris that adds fillExtendedData
@Mixin(value = BufferBuilder.class, priority = 1500)
public abstract class MixinBufferBuilderIris {
	@Unique private static final int EPICFIGHT$U_OFFSET = 16;
	@Unique private static final int EPICFIGHT$V_OFFSET = 20;
	
	@Shadow private ByteBuffer buffer;
	@Shadow private int nextElementByte;
	@Shadow private VertexFormat format;
	
	@ModifyVariable(method = "fillExtendedData(I)V", at = @At(value = "STORE", ordinal = 2), index = 3, remap = false, require = 0)
	private float epicfight$midU(float average, int vertexAmount) {
		return vertexAmount == 3 ? this.epicfight$faceCenter(EPICFIGHT$U_OFFSET) : average;
	}
	
	@ModifyVariable(method = "fillExtendedData(I)V", at = @At(value = "STORE", ordinal = 2), index = 4, remap = false, require = 0)
	private float epicfight$midV(float average, int vertexAmount) {
		return vertexAmount == 3 ? this.epicfight$faceCenter(EPICFIGHT$V_OFFSET) : average;
	}
	
	@Unique
	private float epicfight$faceCenter(int offset) {
		int stride = this.format.getVertexSize();
		float first = this.buffer.getFloat(this.nextElementByte - stride * 3 + offset);
		float second = this.buffer.getFloat(this.nextElementByte - stride * 2 + offset);
		float third = this.buffer.getFloat(this.nextElementByte - stride + offset);
		
		return (Math.min(first, Math.min(second, third)) + Math.max(first, Math.max(second, third))) * 0.5F;
	}
}
