package yesman.epicfight.api.client.neoevent;

import com.google.gson.JsonElement;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import yesman.epicfight.api.client.event.types.registry.RegisterPatchedRenderersEvent;
import yesman.epicfight.client.renderer.patched.entity.PatchedEntityRenderer;
import yesman.epicfight.client.renderer.patched.item.RenderItemBase;

import java.util.function.Function;

/// Kept so addons made for older versions still work, new ones use [RegisterPatchedRenderersEvent].
@Deprecated
@SuppressWarnings("rawtypes")
public abstract class PatchedRenderersEvent extends Event implements IModBusEvent {
	public static class RegisterItemRenderer extends PatchedRenderersEvent {
		private final RegisterPatchedRenderersEvent.Item event;
		
		public RegisterItemRenderer(RegisterPatchedRenderersEvent.Item event) {
			this.event = event;
		}
		
		public void addItemRenderer(ResourceLocation rl, Function<JsonElement, RenderItemBase> provider) {
			this.event.addItemRenderer(rl, provider);
		}
	}
	
	public static class Add extends PatchedRenderersEvent {
		private final RegisterPatchedRenderersEvent.AddEntity event;
		
		public Add(RegisterPatchedRenderersEvent.AddEntity event) {
			this.event = event;
		}
		
		public void addPatchedEntityRenderer(EntityType<?> entityType, Function<EntityType<?>, PatchedEntityRenderer> provider) {
			this.event.addPatchedEntityRenderer(entityType, provider);
		}
		
		public EntityRendererProvider.Context getContext() {
			return this.event.getContext();
		}
	}
	
	public static class Modify extends PatchedRenderersEvent {
		private final RegisterPatchedRenderersEvent.ModifyEntity event;
		
		public Modify(RegisterPatchedRenderersEvent.ModifyEntity event) {
			this.event = event;
		}
		
		public PatchedEntityRenderer get(EntityType<?> entityType) {
			return this.event.get(entityType);
		}
	}
}
