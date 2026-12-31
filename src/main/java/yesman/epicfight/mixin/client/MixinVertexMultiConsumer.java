package yesman.epicfight.mixin.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexMultiConsumer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = VertexMultiConsumer.class)
public abstract class MixinVertexMultiConsumer {
	/// Uses a buffer once when both are the same, as sources that only collect vertices have a single one for every render type.
	@Inject(at = @At(value = "HEAD"), method = "create(Lcom/mojang/blaze3d/vertex/VertexConsumer;Lcom/mojang/blaze3d/vertex/VertexConsumer;)Lcom/mojang/blaze3d/vertex/VertexConsumer;", cancellable = true)
	private static void epicfight$create(VertexConsumer first, VertexConsumer second, CallbackInfoReturnable<VertexConsumer> info) {
		if (first == second) {
			info.setReturnValue(first);
		}
	}
}
