package yesman.epicfight.data.loot;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import yesman.epicfight.api.event.types.registry.RegisterMobSkillBookLootTableEvent;
import yesman.epicfight.config.CommonConfig;
import yesman.epicfight.data.loot.function.SetSkillFunction;
import yesman.epicfight.registry.entries.EpicFightItems;
import yesman.epicfight.registry.entries.EpicFightSkills;

public class EpicFightLootTables {

	public static void registerLootTableEvents() {
		// Register entity skill book loot tables first
		OnSkillBookDroppedByEntity.registerEntitySkillLootTable();

		LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
			if (source.isBuiltin()) {
				Identifier name = key.identifier();
				modifyBuiltinLootTable(name, tableBuilder);
				modifyEntityLootTable(name, tableBuilder);
			}
		});
	}

	/// Injects skill book drops into entity loot tables.
	/// Entity loot tables have keys like "minecraft:entities/zombie".
	private static void modifyEntityLootTable(Identifier name, LootTable.Builder tableBuilder) {
		if (!name.getNamespace().equals("minecraft") || !name.getPath().startsWith("entities/")) {
			return;
		}

		String entityTypeName = name.getPath().substring("entities/".length());
		// Find the entity type that matches this loot table
		for (var entry : OnSkillBookDroppedByEntity.getSkillLootPools().entrySet()) {
			EntityType<?> entityType = entry.getKey();
			Identifier entityKey = EntityType.getKey(entityType);
			if (entityKey.getPath().equals(entityTypeName)) {
				// Add all pool builders from the skill loot table to the entity's loot table
				for (var poolBuilder : entry.getValue()) {
					tableBuilder.withPool(poolBuilder);
				}
				break;
			}
		}
	}

	private static void modifyBuiltinLootTable(Identifier name, LootTable.Builder tableBuilder) {
		int modifier = CommonConfig.skillBookChestLootModifier;
		int dropChance = 100 + modifier;
		int antiDropChance = 100 - modifier;
		float dropChanceModifier = dropChance / (float)(antiDropChance + dropChance);

		if (name.equals(BuiltInLootTables.DESERT_PYRAMID.identifier())) {
			tableBuilder.withPool(LootPool.lootPool().setRolls(ContextIntProviders.between(1, 2))
				.add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
					EpicFightSkills.BERSERKER.asHolder(),
					EpicFightSkills.STAMINA_PILLAGER.asHolder(),
					EpicFightSkills.TECHNICIAN.asHolder(),
					EpicFightSkills.SWORD_MASTER.asHolder(),
					EpicFightSkills.GUARD.asHolder(),
					EpicFightSkills.STEP.asHolder(),
					EpicFightSkills.ROLL.asHolder(),
					EpicFightSkills.PHANTOM_ASCENT.asHolder()
				)).when(LootItemRandomChanceCondition.randomChance(dropChanceModifier)))
			);

			tableBuilder.withPool(LootPool.lootPool().when(LootItemRandomChanceCondition.randomChance(0.25F))
				.add(LootItem.lootTableItem(EpicFightItems.UCHIGATANA.get()))
			);
		}

		if (name.equals(BuiltInLootTables.JUNGLE_TEMPLE.identifier())) {
			tableBuilder.withPool(LootPool.lootPool().setRolls(ContextIntProviders.between(1, 2))
        		.add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
				EpicFightSkills.BERSERKER.asHolder(),
				EpicFightSkills.STAMINA_PILLAGER.asHolder(),
				EpicFightSkills.TECHNICIAN.asHolder(),
				EpicFightSkills.SWORD_MASTER.asHolder(),
				EpicFightSkills.GUARD.asHolder(),
				EpicFightSkills.STEP.asHolder(),
				EpicFightSkills.ROLL.asHolder(),
				EpicFightSkills.PHANTOM_ASCENT.asHolder()
        		))).when(LootItemRandomChanceCondition.randomChance(dropChanceModifier))
        	);

			tableBuilder.withPool(LootPool.lootPool().when(LootItemRandomChanceCondition.randomChance(0.25F))
				.add(LootItem.lootTableItem(EpicFightItems.UCHIGATANA.get()))
			);
		}

		if (name.equals(BuiltInLootTables.SIMPLE_DUNGEON.identifier())) {
			tableBuilder.withPool(LootPool.lootPool().setRolls(ContextIntProviders.between(1, 3))
        		.add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
				EpicFightSkills.BERSERKER.asHolder(),
				EpicFightSkills.STAMINA_PILLAGER.asHolder(),
				EpicFightSkills.TECHNICIAN.asHolder(),
				EpicFightSkills.SWORD_MASTER.asHolder(),
				EpicFightSkills.GUARD.asHolder(),
				EpicFightSkills.STEP.asHolder(),
				EpicFightSkills.ROLL.asHolder()
        		))).when(LootItemRandomChanceCondition.randomChance(dropChanceModifier * 0.3F))
        	);
		}

		if (name.equals(BuiltInLootTables.ABANDONED_MINESHAFT.identifier())) {
			tableBuilder.withPool(LootPool.lootPool().setRolls(ContextIntProviders.between(1, 3))
        		.add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
				EpicFightSkills.BERSERKER.asHolder(),
				EpicFightSkills.STAMINA_PILLAGER.asHolder(),
				EpicFightSkills.TECHNICIAN.asHolder(),
				EpicFightSkills.SWORD_MASTER.asHolder(),
				EpicFightSkills.GUARD.asHolder(),
				EpicFightSkills.STEP.asHolder(),
				EpicFightSkills.ROLL.asHolder()
        		))).when(LootItemRandomChanceCondition.randomChance(dropChanceModifier * 0.3F))
        	);
		}

		if (name.equals(BuiltInLootTables.PILLAGER_OUTPOST.identifier())) {
			tableBuilder.withPool(LootPool.lootPool().setRolls(ContextIntProviders.between(1, 3))
        		.add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
				EpicFightSkills.BERSERKER.asHolder(),
				EpicFightSkills.STAMINA_PILLAGER.asHolder(),
				EpicFightSkills.TECHNICIAN.asHolder(),
				EpicFightSkills.SWORD_MASTER.asHolder(),
				EpicFightSkills.GUARD.asHolder(),
				EpicFightSkills.STEP.asHolder(),
				EpicFightSkills.ROLL.asHolder()
        		))).when(LootItemRandomChanceCondition.randomChance(dropChanceModifier * 0.3F))
        	);
		}

		if (name.equals(BuiltInLootTables.UNDERWATER_RUIN_BIG.identifier())) {
			tableBuilder.withPool(LootPool.lootPool().setRolls(ContextIntProviders.between(1, 3))
        		.add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
				EpicFightSkills.BERSERKER.asHolder(),
				EpicFightSkills.STAMINA_PILLAGER.asHolder(),
				EpicFightSkills.TECHNICIAN.asHolder(),
				EpicFightSkills.SWORD_MASTER.asHolder(),
				EpicFightSkills.GUARD.asHolder(),
				EpicFightSkills.STEP.asHolder(),
				EpicFightSkills.ROLL.asHolder(),
				EpicFightSkills.PHANTOM_ASCENT.asHolder()
        		))).when(LootItemRandomChanceCondition.randomChance(dropChanceModifier * 0.3F))
        	);
		}

		if (name.equals(BuiltInLootTables.SHIPWRECK_MAP.identifier())) {
			tableBuilder.withPool(LootPool.lootPool().setRolls(ContextIntProviders.between(1, 2))
        		.add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
				EpicFightSkills.BERSERKER.asHolder(),
				EpicFightSkills.STAMINA_PILLAGER.asHolder(),
				EpicFightSkills.TECHNICIAN.asHolder(),
				EpicFightSkills.SWORD_MASTER.asHolder(),
				EpicFightSkills.GUARD.asHolder(),
				EpicFightSkills.STEP.asHolder(),
				EpicFightSkills.ROLL.asHolder()
        		))).when(LootItemRandomChanceCondition.randomChance(dropChanceModifier * 0.3F))
        	);
		}

		if (name.equals(BuiltInLootTables.STRONGHOLD_LIBRARY.identifier())) {
			tableBuilder.withPool(LootPool.lootPool().setRolls(ContextIntProviders.between(1, 5))
				.add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
				EpicFightSkills.BERSERKER.asHolder(),
				EpicFightSkills.STAMINA_PILLAGER.asHolder(),
				EpicFightSkills.TECHNICIAN.asHolder(),
				EpicFightSkills.SWORD_MASTER.asHolder(),
				EpicFightSkills.HYPERVITALITY.asHolder(),
				EpicFightSkills.FORBIDDEN_STRENGTH.asHolder(),
				EpicFightSkills.GUARD.asHolder(),
				EpicFightSkills.STEP.asHolder(),
				EpicFightSkills.ROLL.asHolder(),
				EpicFightSkills.PHANTOM_ASCENT.asHolder()
				))).when(LootItemRandomChanceCondition.randomChance(dropChanceModifier * 0.3F))
			);
		}

		if (name.equals(BuiltInLootTables.WOODLAND_MANSION.identifier())) {
			tableBuilder.withPool(LootPool.lootPool().setRolls(ContextIntProviders.between(1, 5))
				.add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
				EpicFightSkills.BERSERKER.asHolder(),
				EpicFightSkills.STAMINA_PILLAGER.asHolder(),
				EpicFightSkills.TECHNICIAN.asHolder(),
				EpicFightSkills.SWORD_MASTER.asHolder(),
				EpicFightSkills.HYPERVITALITY.asHolder(),
				EpicFightSkills.FORBIDDEN_STRENGTH.asHolder(),
				EpicFightSkills.GUARD.asHolder(),
				EpicFightSkills.STEP.asHolder(),
				EpicFightSkills.ROLL.asHolder(),
				EpicFightSkills.PHANTOM_ASCENT.asHolder()
				))).when(LootItemRandomChanceCondition.randomChance(dropChanceModifier * 0.3F))
			);
		}

		if (name.equals(BuiltInLootTables.BASTION_OTHER.identifier())) {
			tableBuilder.withPool(LootPool.lootPool().setRolls(ContextIntProviders.between(1, 4))
				.add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
				EpicFightSkills.BERSERKER.asHolder(),
				EpicFightSkills.STAMINA_PILLAGER.asHolder(),
				EpicFightSkills.TECHNICIAN.asHolder(),
				EpicFightSkills.SWORD_MASTER.asHolder(),
				EpicFightSkills.HYPERVITALITY.asHolder(),
				EpicFightSkills.FORBIDDEN_STRENGTH.asHolder(),
				EpicFightSkills.GUARD.asHolder(),
				EpicFightSkills.STEP.asHolder(),
				EpicFightSkills.ROLL.asHolder(),
				EpicFightSkills.PHANTOM_ASCENT.asHolder()
				))).when(LootItemRandomChanceCondition.randomChance(dropChanceModifier * 0.3F))
			);
		}
	}

    /// Registers entity skill book drop loot tables. Called when the SKILLBOOK_LOOT_TABLE
    /// event fires. Uses event.add() with LootPool.Builder so pool builders are tracked
    /// for Fabric loot table injection.
    public static void createSkillLootTable(RegisterMobSkillBookLootTableEvent event) {
        int modifier = CommonConfig.skillBookMobDropChanceModifier;
        int dropChance = 100 + modifier;
        int antiDropChance = 100 - modifier;
        float dropChanceModifier = antiDropChance == 0 ? Float.MAX_VALUE : dropChance / (float) antiDropChance;

        event.add(EntityTypes.ZOMBIE, LootPool.lootPool()
            .setRolls(ContextIntProviders.exactly(1))
            .when(LootItemRandomChanceCondition.randomChance(0.025F * dropChanceModifier))
            .add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
                1.0F, EpicFightSkills.BERSERKER.asHolder(),
                1.0F, EpicFightSkills.STAMINA_PILLAGER.asHolder(),
                1.0F, EpicFightSkills.ROLL.asHolder(),
                1.0F, EpicFightSkills.STEP.asHolder(),
                1.0F, EpicFightSkills.GUARD.asHolder(),
                0.5F, EpicFightSkills.ENDURANCE.asHolder()
            )))
        );

        event.add(EntityTypes.HUSK, LootPool.lootPool()
            .setRolls(ContextIntProviders.exactly(1)).when(LootItemRandomChanceCondition.randomChance(0.025F * dropChanceModifier))
            .add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
                1.0F, EpicFightSkills.BERSERKER.asHolder(),
                1.0F, EpicFightSkills.STAMINA_PILLAGER.asHolder(),
                1.0F, EpicFightSkills.ROLL.asHolder(),
                1.0F, EpicFightSkills.STEP.asHolder(),
                1.0F, EpicFightSkills.GUARD.asHolder(),
                0.5F, EpicFightSkills.ENDURANCE.asHolder()
            )))
        );

        event.add(EntityTypes.DROWNED, LootPool.lootPool()
            .setRolls(ContextIntProviders.exactly(1)).when(LootItemRandomChanceCondition.randomChance(0.025F * dropChanceModifier))
            .add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
                1.0F, EpicFightSkills.BERSERKER.asHolder(),
                1.0F, EpicFightSkills.STAMINA_PILLAGER.asHolder(),
                1.0F, EpicFightSkills.ROLL.asHolder(),
                1.0F, EpicFightSkills.STEP.asHolder(),
                1.0F, EpicFightSkills.GUARD.asHolder(),
                0.5F, EpicFightSkills.ENDURANCE.asHolder()
            )))
        );

        event.add(EntityTypes.SKELETON, LootPool.lootPool()
            .setRolls(ContextIntProviders.exactly(1)).when(LootItemRandomChanceCondition.randomChance(0.025F * dropChanceModifier))
            .add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
                1.0F, EpicFightSkills.SWORD_MASTER.asHolder(),
                1.0F, EpicFightSkills.TECHNICIAN.asHolder(),
                1.0F, EpicFightSkills.ROLL.asHolder(),
                1.0F, EpicFightSkills.STEP.asHolder(),
                1.0F, EpicFightSkills.GUARD.asHolder(),
                0.5F, EpicFightSkills.EMERGENCY_ESCAPE.asHolder()
            )))
        );

        event.add(EntityTypes.STRAY, LootPool.lootPool()
            .setRolls(ContextIntProviders.exactly(1)).when(LootItemRandomChanceCondition.randomChance(0.025F * dropChanceModifier))
            .add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
                1.0F, EpicFightSkills.SWORD_MASTER.asHolder(),
                1.0F, EpicFightSkills.TECHNICIAN.asHolder(),
                1.0F, EpicFightSkills.ROLL.asHolder(),
                1.0F, EpicFightSkills.STEP.asHolder(),
                1.0F, EpicFightSkills.GUARD.asHolder(),
                0.5F, EpicFightSkills.EMERGENCY_ESCAPE.asHolder()
            )))
        );

        event.add(EntityTypes.SPIDER, LootPool.lootPool()
            .setRolls(ContextIntProviders.exactly(1)).when(LootItemRandomChanceCondition.randomChance(0.025F * dropChanceModifier))
            .add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
                EpicFightSkills.ROLL.asHolder(),
                EpicFightSkills.STEP.asHolder(),
                EpicFightSkills.GUARD.asHolder()
            )))
        );

        event.add(EntityTypes.CAVE_SPIDER, LootPool.lootPool()
            .setRolls(ContextIntProviders.exactly(1)).when(LootItemRandomChanceCondition.randomChance(0.025F * dropChanceModifier))
            .add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
                EpicFightSkills.ROLL.asHolder(),
                EpicFightSkills.STEP.asHolder(),
                EpicFightSkills.GUARD.asHolder()
            )))
        );

        event.add(EntityTypes.CREEPER, LootPool.lootPool()
            .setRolls(ContextIntProviders.exactly(1)).when(LootItemRandomChanceCondition.randomChance(0.025F * dropChanceModifier))
            .add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
                EpicFightSkills.HYPERVITALITY.asHolder(),
                EpicFightSkills.IMPACT_GUARD.asHolder()
            )))
        );

        event.add(EntityTypes.ENDERMAN, LootPool.lootPool()
            .setRolls(ContextIntProviders.exactly(1)).when(LootItemRandomChanceCondition.randomChance(0.025F * dropChanceModifier))
            .add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
                EpicFightSkills.HYPERVITALITY.asHolder(),
                EpicFightSkills.FORBIDDEN_STRENGTH.asHolder(),
                EpicFightSkills.ENDURANCE.asHolder(),
                EpicFightSkills.EMERGENCY_ESCAPE.asHolder(),
                EpicFightSkills.PARRYING.asHolder(),
                EpicFightSkills.IMPACT_GUARD.asHolder()
            )))
        );

        event.add(EntityTypes.VINDICATOR, LootPool.lootPool()
            .setRolls(ContextIntProviders.exactly(1)).when(LootItemRandomChanceCondition.randomChance(0.025F * dropChanceModifier))
            .add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
                EpicFightSkills.HYPERVITALITY.asHolder(),
                EpicFightSkills.BERSERKER.asHolder(),
                EpicFightSkills.GUARD.asHolder(),
                EpicFightSkills.STEP.asHolder(),
                EpicFightSkills.ROLL.asHolder()
            )))
        );

        event.add(EntityTypes.PILLAGER, LootPool.lootPool()
            .setRolls(ContextIntProviders.exactly(1)).when(LootItemRandomChanceCondition.randomChance(0.025F * dropChanceModifier))
            .add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
                EpicFightSkills.HYPERVITALITY.asHolder(),
                EpicFightSkills.STAMINA_PILLAGER.asHolder(),
                EpicFightSkills.GUARD.asHolder(),
                EpicFightSkills.STEP.asHolder(),
                EpicFightSkills.ROLL.asHolder()
            )))
        );

        event.add(EntityTypes.WITCH, LootPool.lootPool()
            .setRolls(ContextIntProviders.exactly(1)).when(LootItemRandomChanceCondition.randomChance(0.025F * dropChanceModifier))
            .add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
                EpicFightSkills.FORBIDDEN_STRENGTH.asHolder(),
                EpicFightSkills.BERSERKER.asHolder()
            )))
        );

        event.add(EntityTypes.EVOKER, LootPool.lootPool()
            .setRolls(ContextIntProviders.exactly(1)).when(LootItemRandomChanceCondition.randomChance(0.025F * dropChanceModifier))
            .add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
                EpicFightSkills.PARRYING.asHolder(),
                EpicFightSkills.IMPACT_GUARD.asHolder()
            )))
        );

        event.add(EntityTypes.EVOKER, LootPool.lootPool()
            .setRolls(ContextIntProviders.exactly(1)).when(LootItemRandomChanceCondition.randomChance(0.1F * dropChanceModifier))
            .add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
                EpicFightSkills.DEATH_HARVEST.asHolder(),
                EpicFightSkills.EMERGENCY_ESCAPE.asHolder()
            )))
        );

        event.add(EntityTypes.PIGLIN, LootPool.lootPool()
            .setRolls(ContextIntProviders.exactly(1)).when(LootItemRandomChanceCondition.randomChance(0.025F * dropChanceModifier))
            .add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
                EpicFightSkills.SWORD_MASTER.asHolder(),
                EpicFightSkills.STAMINA_PILLAGER.asHolder(),
                EpicFightSkills.GUARD.asHolder(),
                EpicFightSkills.STEP.asHolder(),
                EpicFightSkills.ROLL.asHolder()
            )))
        );

        event.add(EntityTypes.PIGLIN_BRUTE, LootPool.lootPool()
            .setRolls(ContextIntProviders.exactly(1)).when(LootItemRandomChanceCondition.randomChance(0.025F * dropChanceModifier))
            .add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
                EpicFightSkills.HYPERVITALITY.asHolder(),
                EpicFightSkills.PARRYING.asHolder(),
                EpicFightSkills.ENDURANCE.asHolder(),
                EpicFightSkills.IMPACT_GUARD.asHolder()
            )))
        );

        event.add(EntityTypes.ZOMBIFIED_PIGLIN, LootPool.lootPool()
            .setRolls(ContextIntProviders.exactly(1)).when(LootItemRandomChanceCondition.randomChance(0.025F * dropChanceModifier))
            .add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
                EpicFightSkills.BERSERKER.asHolder(),
                EpicFightSkills.STAMINA_PILLAGER.asHolder(),
                EpicFightSkills.GUARD.asHolder(),
                EpicFightSkills.STEP.asHolder(),
                EpicFightSkills.ROLL.asHolder()
            )))
        );

        event.add(EntityTypes.WITHER_SKELETON, LootPool.lootPool()
            .setRolls(ContextIntProviders.exactly(1)).when(LootItemRandomChanceCondition.randomChance(0.025F * dropChanceModifier))
            .add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
                1.0F, EpicFightSkills.SWORD_MASTER.asHolder(),
                1.0F, EpicFightSkills.STAMINA_PILLAGER.asHolder(),
                1.0F, EpicFightSkills.GUARD.asHolder(),
                1.0F, EpicFightSkills.STEP.asHolder(),
                1.0F, EpicFightSkills.ROLL.asHolder(),
                0.75F, EpicFightSkills.DEATH_HARVEST.asHolder()
            )))
        );

        event.add(EntityTypes.WITHER, LootPool.lootPool()
            .setRolls(ContextIntProviders.exactly(1))
            .add(LootItem.lootTableItem(EpicFightItems.SKILLBOOK.get()).apply(SetSkillFunction.builder(
                EpicFightSkills.DEATH_HARVEST.asHolder()
            )))
        );
    }
}
