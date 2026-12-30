package yesman.epicfight.mixin.client;

import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperties;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yesman.epicfight.client.model.SkillBookCategoryProperty;

@Mixin(SelectItemModelProperties.class)
abstract class MixinSelectItemModelProperties {
    @Inject(method = "bootstrap", at = @At("TAIL"))
    private static void epicfight$registerSkillBookProperty(
            net.minecraft.core.WritableRegistry<SelectItemModelProperty.Type<?, ?>> registry, CallbackInfo info) {
        net.minecraft.core.Registry.register(registry, SkillBookCategoryProperty.ID, SkillBookCategoryProperty.TYPE);
    }
}
