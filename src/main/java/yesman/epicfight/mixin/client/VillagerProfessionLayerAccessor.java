package yesman.epicfight.mixin.client;

import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import net.minecraft.client.renderer.entity.layers.VillagerProfessionLayer;
import net.minecraft.client.resources.metadata.animation.VillagerMetadataSection;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.villager.VillagerType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(VillagerProfessionLayer.class)
public interface VillagerProfessionLayerAccessor {
    @Accessor("typeHatCache")
    Object2ObjectMap<ResourceKey<VillagerType>, VillagerMetadataSection.Hat> epicfight$getTypeHatCache();

    @Accessor("professionHatCache")
    Object2ObjectMap<ResourceKey<VillagerProfession>, VillagerMetadataSection.Hat> epicfight$getProfessionHatCache();

    @Invoker("getIdentifier")
    Identifier epicfight$getTexture(String category, Holder<?> entry);
}
