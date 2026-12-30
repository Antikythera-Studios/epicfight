package yesman.epicfight.mixin.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yesman.epicfight.client.gui.widgets.common.GuiPopupQueue;

@Mixin(GuiGraphicsExtractor.class)
public abstract class MixinGuiGraphicsExtractor implements GuiPopupQueue {
    @Unique private List<Runnable> epicfight$popups;

    @Override
    public void epicfight$deferPopup(Runnable draw) {
        if (this.epicfight$popups == null) {
            this.epicfight$popups = new ArrayList<>();
        }
        var graphics = (GuiGraphicsExtractor) (Object) this;
        var transform = new Matrix3x2f(graphics.pose());
        this.epicfight$popups.add(() -> {
            graphics.pose().pushMatrix().set(transform);
            try {
                draw.run();
            } finally {
                graphics.pose().popMatrix();
            }
        });
    }

    @Inject(method = "extractDeferredElements", at = @At("HEAD"))
    private void epicfight$extractPopups(CallbackInfo callback) {
        var popups = this.epicfight$popups;
        if (popups == null) {
            return;
        }
        this.epicfight$popups = null;
        var graphics = (GuiGraphicsExtractor) (Object) this;
        graphics.nextStratum();
        popups.forEach(Runnable::run);
    }
}
