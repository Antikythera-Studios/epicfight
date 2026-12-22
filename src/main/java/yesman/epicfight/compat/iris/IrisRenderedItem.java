package yesman.epicfight.compat.iris;

import javax.annotation.Nullable;

import it.unimi.dsi.fastutil.objects.Object2IntFunction;
import net.irisshaders.iris.shaderpack.materialmap.NamespacedId;
import net.irisshaders.iris.shaderpack.materialmap.WorldRenderingSettings;
import net.irisshaders.iris.uniforms.CapturedRenderingState;
import net.minecraft.resources.ResourceLocation;

final class IrisRenderedItem {
	private IrisRenderedItem() {
	}
	
	static void set(@Nullable ResourceLocation item) {
		Object2IntFunction<NamespacedId> itemIds = WorldRenderingSettings.INSTANCE.getItemIds();
		
		if (itemIds != null) {
			CapturedRenderingState.INSTANCE.setCurrentRenderedItem(item == null ? 0 : itemIds.applyAsInt(new NamespacedId(item.getNamespace(), item.getPath())));
		}
	}
}
