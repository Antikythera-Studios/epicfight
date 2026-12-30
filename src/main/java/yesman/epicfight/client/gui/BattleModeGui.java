package yesman.epicfight.client.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import yesman.epicfight.api.utils.math.Vec2i;
import yesman.epicfight.client.gui.screen.config.HUDLocationsScreen;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.config.ClientConfig;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlot;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.skill.modules.ChargeableSkill;

public class BattleModeGui {
    private static final int HIDDEN_STEP = 7;
    private final List<SkillContainer> skillIcons = new ArrayList<>();
    private final Minecraft minecraft;
    private boolean visible;
    private int previousSlide = HIDDEN_STEP;
    private int slide = HIDDEN_STEP;
    private float previousStamina;
    private float stamina;

    public BattleModeGui(Minecraft minecraft) {
        this.minecraft = minecraft;
    }

    public void init(LocalPlayerPatch playerPatch) {
        this.skillIcons.clear();
        this.previousStamina = this.stamina = playerPatch.getStamina();
        this.visible = playerPatch.isEpicFightMode();
        this.previousSlide = this.slide = this.visible ? 0 : HIDDEN_STEP;
    }

    public void tick(LocalPlayerPatch playerPatch) {
        this.previousStamina = this.stamina;
        this.stamina = playerPatch.getStamina();
        this.previousSlide = this.slide;
        this.slide += Integer.compare(this.visible ? 0 : HIDDEN_STEP, this.slide);
    }

    public void extract(GuiGraphicsExtractor graphics, DeltaTracker delta, LocalPlayerPatch playerPatch) {
        if (this.minecraft.gui.screen() instanceof HUDLocationsScreen
            || !playerPatch.getOriginal().isAlive() || playerPatch.getOriginal().isSpectator()) {
            return;
        }

        float partialTick = delta.getGameTimeDeltaPartialTick(false);
        if (this.slide < HIDDEN_STEP || this.previousSlide < HIDDEN_STEP) {
            graphics.pose().pushMatrix();
            try {
                graphics.pose().translate(0, Mth.lerp(partialTick, this.previousSlide, this.slide) * 8 + 4);
                this.extractStamina(graphics, playerPatch.getMaxStamina(), partialTick);
                this.extractNormalSkills(graphics, playerPatch, partialTick);
                var weapon = playerPatch.getSkill(SkillSlots.WEAPON_INNATE);
                if (weapon != null && !weapon.isEmpty() && weapon.getSkill().shouldDraw(weapon)) {
                    var position = ClientConfig.getWeaponInnatePosition();
                    weapon.getSkill().drawOnGui(this, weapon, graphics, position.x, position.y, partialTick);
                }
            } finally {
                graphics.pose().popMatrix();
            }
        }

        if (playerPatch.getHoldingSkill() instanceof ChargeableSkill skill && skill.getMaxChargingTicks() > 0) {
            Vec2i position = ClientConfig.getChargingBarPosition();
            float charge = Mth.lerp(partialTick, playerPatch.getChargingTicksO(), playerPatch.getChargingTicks());
            CombatHudGraphics.meter(graphics, EntityUI.BATTLE_ICON, position.x, position.y, 238, 13,
                1, 71, 57, 238, 13, charge / skill.getMaxChargingTicks(), 0xFFFFFFFF);
            graphics.centeredText(this.getFont(), Component.translatable(skill.asSkill().getTranslationKey()),
                position.x + 119, position.y - 12, 0xFFFFFFFF);
        }
    }

    private void extractStamina(GuiGraphicsExtractor graphics, float maximum, float partialTick) {
        float displayed = Mth.lerp(partialTick, this.previousStamina, this.stamina);
        if (maximum > 0 && displayed < maximum) {
            float ratio = CombatHudGraphics.progress(displayed / maximum);
            Vec2i position = ClientConfig.getStaminaPosition();
            int tint = 0xFFFF0040 | Math.round(255 * ratio) << 8;
            CombatHudGraphics.meter(graphics, EntityUI.BATTLE_ICON, position.x, position.y, 118, 4,
                2, 38, 47, 237, 9, ratio, tint);
        }
    }

    private void extractNormalSkills(GuiGraphicsExtractor graphics, LocalPlayerPatch playerPatch, float partialTick) {
        this.skillIcons.clear();
        for (SkillSlot slot : SkillSlot.ENUM_MANAGER.universalValues()) {
            if (slot != SkillSlots.WEAPON_INNATE) {
                SkillContainer container = playerPatch.getSkill(slot);
                if (container != null && !container.isEmpty() && container.getSkill().shouldDraw(container)) {
                    this.skillIcons.add(container);
                }
            }
        }

        var alignment = ClientConfig.passiveAlignDirection;
        var horizontal = ClientConfig.passiveBaseX;
        var vertical = ClientConfig.passiveBaseY;
        int x = horizontal.positionGetter.apply(graphics.guiWidth(), ClientConfig.passiveX);
        int y = vertical.positionGetter.apply(graphics.guiHeight(), ClientConfig.passiveY);
        Vec2i slot = alignment.startCoordGetter.get(x, y, 24, 24, this.skillIcons.size(), horizontal, vertical);

        for (SkillContainer container : this.skillIcons) {
            container.getSkill().drawOnGui(this, container, graphics, slot.x, slot.y, partialTick);
            slot = alignment.nextPositionGetter.getNext(horizontal, vertical, slot, 24, 24);
        }
    }

    public void slideUp() {
        this.visible = true;
    }

    public void slideDown() {
        this.visible = false;
    }

    public Font getFont() {
        return this.minecraft.font;
    }
}
