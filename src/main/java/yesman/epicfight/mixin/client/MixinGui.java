package yesman.epicfight.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yesman.epicfight.api.client.camera.EpicFightCameraAPI;
import yesman.epicfight.client.events.engine.RenderEngine;
import yesman.epicfight.client.gui.CombatHudGraphics;
import yesman.epicfight.client.gui.EntityUI;
import yesman.epicfight.config.ClientConfig;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

@Mixin(Hud.class)
public abstract class MixinGui {
    @Shadow @Final
    private Minecraft minecraft;
    @Shadow @Final
    private static Identifier CROSSHAIR_SPRITE;

    @WrapOperation(
        method = "extractCrosshair",
        at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIII)V")
    )
    private void epicfight$overrideCrosshair(GuiGraphicsExtractor graphics, GuiPipeline pipeline, Identifier sprite,
                                            int x, int y, int width, int height, Operation<Void> original) {
        if (this.epicfight$showMiningCrosshair()) {
            epicfight$miningCrosshair(graphics, x, y);
        } else {
            original.call(graphics, pipeline, sprite, x, y, width, height);
        }
    }

    @Inject(method = "extractCrosshair", at = @At("TAIL"))
    private void epicfight$thirdPersonCrosshair(GuiGraphicsExtractor graphics, CallbackInfo callback) {
        if (this.minecraft.options.getCameraType().isFirstPerson()
            || this.minecraft.player == null || this.minecraft.player.isSpectator()
            || this.minecraft.debugEntries.isCurrentlyEnabled(DebugScreenEntries.THREE_DIMENSIONAL_CROSSHAIR)
            || !EpicFightCameraAPI.getInstance().isTPSMode()) {
            return;
        }

        int x = (graphics.guiWidth() - 15) / 2;
        int y = (graphics.guiHeight() - 15) / 2;
        if (this.epicfight$showMiningCrosshair()) {
            epicfight$miningCrosshair(graphics, x, y);
        } else {
            graphics.blitSprite(GuiPipeline.CROSSHAIR, CROSSHAIR_SPRITE, x, y, 15, 15);
        }
    }

    @Unique
    private boolean epicfight$showMiningCrosshair() {
        if (!ClientConfig.mineBlockGuideOption.switchCrosshair()) {
            return false;
        }

        var patch = EpicFightCapabilities.ClientModule.getCachedLocalPlayerPatch();
        return patch != null && (patch.isVanillaMode()
            ? RenderEngine.hitResultEquals(this.minecraft.hitResult, HitResult.Type.BLOCK)
            : !patch.canPlayAttackAnimation());
    }

    @Unique
    private static void epicfight$miningCrosshair(GuiGraphicsExtractor graphics, int x, int y) {
        if (CombatHudGraphics.hasTexture(EntityUI.BATTLE_ICON)) {
            graphics.blit(GuiPipeline.CROSSHAIR, EntityUI.BATTLE_ICON, x, y, 0, 240, 15, 15, 256, 256);
        } else {
            graphics.blit(GuiPipeline.TEXTURED, Identifier.withDefaultNamespace("textures/item/iron_pickaxe.png"),
                x, y, 0, 0, 15, 15, 16, 16, 16, 16);
        }
    }
}
