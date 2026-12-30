package yesman.epicfight.data;

import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.Recipe;
import yesman.epicfight.data.recipes.pack.EpicFightRecipeProvider;
import yesman.epicfight.data.tags.EpicFightItemTagsProvider;

public final class EpicFightDataGenerator implements DataGeneratorEntrypoint {
    @Override
    public void onInitializeDataGenerator(FabricDataGenerator generator) {
        var pack = generator.createPack();
        pack.addProvider(WeaponRecipes::new);
        pack.addProvider(EpicFightItemTagsProvider::new);
    }

    public static final class WeaponRecipes extends FabricRecipeProvider {
        public WeaponRecipes(FabricPackOutput output, CompletableFuture<Provider> registries) {
            super(output, registries);
        }

        @Override
        protected Identifier getRecipeIdentifier(Identifier id) {
            return id;
        }

        @Override
        protected RecipeProvider createRecipeProvider(Provider registries, BootstrapContext<Recipe<?>> recipes,
                                                       BootstrapContext<Advancement> advancements) {
            return new EpicFightRecipeProvider(recipes, advancements);
        }
    }
}
