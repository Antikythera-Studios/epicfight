package yesman.epicfight.mixin.client;

import java.util.Optional;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(RenderType.class)
public interface RenderTypeAccessor {
    @Accessor("name")
    String epicfight$name();

    @Accessor("state")
    RenderSetup epicfight$state();

    @Mutable
    @Accessor("outline")
    void epicfight$setOutline(Optional<RenderType> outline);

    @Invoker("create")
    static RenderType epicfight$create(String name, RenderSetup state) {
        throw new AssertionError("RenderType mixin was not applied");
    }
}
