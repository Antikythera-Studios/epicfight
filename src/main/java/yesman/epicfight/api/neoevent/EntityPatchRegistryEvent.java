package yesman.epicfight.api.neoevent;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import yesman.epicfight.world.capabilities.entitypatch.EntityPatch;
import yesman.epicfight.world.capabilities.provider.CommonEntityPatchProvider;

import java.util.Map;
import java.util.function.Function;

/// Kept so addons made for older versions still work, new ones use [EpicFightEventHooks.Registry#ENTITY_PATCH].
@Deprecated
public class EntityPatchRegistryEvent extends Event implements IModBusEvent {
	private final Map<EntityType<?>, Function<Entity, EntityPatch<?>>> typeEntry;

	public EntityPatchRegistryEvent(Map<EntityType<?>, Function<Entity, EntityPatch<?>>> typeEntry) {
		this.typeEntry = typeEntry;
	}

    public Map<EntityType<?>, Function<Entity, EntityPatch<?>>> getTypeEntry() {
        return this.typeEntry;
    }

    public <T extends Entity> void registerEntityPatch(
            EntityType<T> entityType,
            Function<T, EntityPatch<T>> entityPatchFactory
    ) {
        CommonEntityPatchProvider.registerEntityPatch(
                typeEntry,
                entityType,
                entityPatchFactory
        );
    }

    public <T extends Entity> void registerEntityPatchUnsafe(
            EntityType<T> entityType,
            Function<? super T, ? extends EntityPatch<? extends T>> entityPatchFactory
    ) {
        CommonEntityPatchProvider.registerEntityPatchUnsafe(
                typeEntry,
                entityType,
                entityPatchFactory
        );
    }
}
