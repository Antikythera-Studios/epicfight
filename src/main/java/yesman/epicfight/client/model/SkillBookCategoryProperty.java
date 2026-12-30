package yesman.epicfight.client.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import yesman.epicfight.registry.entries.EpicFightDataComponentTypes;

public record SkillBookCategoryProperty() implements SelectItemModelProperty<Identifier> {
    public static final Identifier ID = Identifier.fromNamespaceAndPath("epicfight", "skill_book_category");
    public static final Type<SkillBookCategoryProperty, Identifier> TYPE =
        Type.create(MapCodec.unit(new SkillBookCategoryProperty()), Identifier.CODEC);
    private static final Identifier DEFAULT_ICON = Identifier.fromNamespaceAndPath("epicfight", "skillbook");

    @Override
    public Identifier get(ItemStack stack, ClientLevel level, LivingEntity entity, int seed, ItemDisplayContext display) {
        var skill = stack.get(EpicFightDataComponentTypes.SKILL.get());
        return skill == null ? DEFAULT_ICON : skill.value().getCategory().bookIcon();
    }

    @Override
    public Codec<Identifier> valueCodec() {
        return Identifier.CODEC;
    }

    @Override
    public Type<SkillBookCategoryProperty, Identifier> type() {
        return TYPE;
    }
}
