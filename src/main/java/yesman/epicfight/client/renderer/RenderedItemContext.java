package yesman.epicfight.client.renderer;

import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/// Holds the item being drawn on an entity, so shader packs can pick the material of it
@OnlyIn(Dist.CLIENT)
public final class RenderedItemContext {
	private static Consumer<ResourceLocation> listener = item -> {};
	
	private RenderedItemContext() {
	}
	
	/// @param listener Receives the item, or null when the drawing has ended
	public static void setListener(Consumer<ResourceLocation> listener) {
		RenderedItemContext.listener = listener;
	}
	
	public static void set(@Nullable ResourceLocation item) {
		listener.accept(item);
	}
}
