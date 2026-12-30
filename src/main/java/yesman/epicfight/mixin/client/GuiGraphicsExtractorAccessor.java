package yesman.epicfight.mixin.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GuiGraphicsExtractor.class)
public interface GuiGraphicsExtractorAccessor {
    @Accessor("mouseX") int epicfight$rawMouseX();
    @Accessor("mouseY") int epicfight$rawMouseY();
    @org.spongepowered.asm.mixin.Mutable @Accessor("mouseX") void epicfight$setMouseX(int x);
    @org.spongepowered.asm.mixin.Mutable @Accessor("mouseY") void epicfight$setMouseY(int y);

    @Accessor("guiRenderState")
    GuiRenderState epicfight$getGuiRenderState();
}
