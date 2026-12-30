package yesman.epicfight.data.tags;

import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import yesman.epicfight.registry.entries.EpicFightItems;

public final class EpicFightItemTagsProvider extends TagsProvider<Item> {
    public EpicFightItemTagsProvider(PackOutput output, CompletableFuture<Provider> registries) {
        super(output, Registries.ITEM, registries);
    }

	@Override
	protected void addTags(Provider provider) {
		// For enchantability
		this.tag(ItemTags.SWORDS)
			.add(
				EpicFightItems.DIAMOND_DAGGER.getKey(),
				EpicFightItems.DIAMOND_GREATSWORD.getKey(),
				EpicFightItems.DIAMOND_LONGSWORD.getKey(),
				EpicFightItems.DIAMOND_SPEAR.getKey(),
				EpicFightItems.DIAMOND_TACHI.getKey(),
				EpicFightItems.GLOVE.getKey(),
				EpicFightItems.GOLDEN_DAGGER.getKey(),
				EpicFightItems.GOLDEN_GREATSWORD.getKey(),
				EpicFightItems.GOLDEN_LONGSWORD.getKey(),
				EpicFightItems.GOLDEN_SPEAR.getKey(),
				EpicFightItems.GOLDEN_TACHI.getKey(),
				EpicFightItems.IRON_DAGGER.getKey(),
				EpicFightItems.IRON_GREATSWORD.getKey(),
				EpicFightItems.IRON_LONGSWORD.getKey(),
				EpicFightItems.IRON_SPEAR.getKey(),
				EpicFightItems.IRON_TACHI.getKey(),
                EpicFightItems.NETHERITE_DAGGER.getKey(),
                EpicFightItems.NETHERITE_GREATSWORD.getKey(),
                EpicFightItems.NETHERITE_LONGSWORD.getKey(),
                EpicFightItems.NETHERITE_SPEAR.getKey(),
                EpicFightItems.NETHERITE_TACHI.getKey(),
				EpicFightItems.STONE_DAGGER.getKey(),
				EpicFightItems.STONE_GREATSWORD.getKey(),
				EpicFightItems.STONE_LONGSWORD.getKey(),
				EpicFightItems.STONE_SPEAR.getKey(),
				EpicFightItems.STONE_TACHI.getKey(),
                EpicFightItems.UCHIGATANA.getKey(),
				EpicFightItems.WOODEN_DAGGER.getKey(),
				EpicFightItems.WOODEN_GREATSWORD.getKey(),
				EpicFightItems.WOODEN_LONGSWORD.getKey(),
				EpicFightItems.WOODEN_SPEAR.getKey(),
				EpicFightItems.WOODEN_TACHI.getKey()
			);
	}
}
