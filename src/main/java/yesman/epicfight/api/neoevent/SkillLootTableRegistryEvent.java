package yesman.epicfight.api.neoevent;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.Event;
import yesman.epicfight.api.event.types.registry.RegisterMobSkillBookLootTableEvent;

/// Kept so addons made for older versions still work, new ones use [EpicFightEventHooks.Registry#SKILLBOOK_LOOT_TABLE].
@Deprecated
public class SkillLootTableRegistryEvent extends Event{
	private final RegisterMobSkillBookLootTableEvent event;
	
	public SkillLootTableRegistryEvent(RegisterMobSkillBookLootTableEvent event) {
		this.event = event;
	}
	
	public LootTable.Builder get(EntityType<?> entityType) {
		return this.event.get(entityType);
	}
	
	public SkillLootTableRegistryEvent put(EntityType<?> entityType, LootTable.Builder builder) {
		this.event.put(entityType, builder);
		return this;
	}
	
	public SkillLootTableRegistryEvent add(EntityType<?> entityType, LootPool.Builder builder) {
		this.event.add(entityType, builder);
		return this;
	}
}
