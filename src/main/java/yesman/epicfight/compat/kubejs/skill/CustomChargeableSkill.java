package yesman.epicfight.compat.kubejs.skill;

import java.util.function.Consumer;

import dev.latvian.mods.kubejs.typings.Info;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import yesman.epicfight.client.events.engine.ControlEngine;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.client.input.EpicFightKeyMappings;
import yesman.epicfight.compat.kubejs.CallbackUtils;
import yesman.epicfight.network.server.SPSkillExecutionFeedback;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillCategories;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.modules.ChargeableSkill;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

public class CustomChargeableSkill extends CustomSkill implements ChargeableSkill {
    public record CastSkillContext(Skill getSkill, SkillContainer getSkillContainer, SPSkillExecutionFeedback getFeedbackPacket) {}
    public record GatherChargingArgumentsContext(Skill getSkill, LocalPlayerPatch getCaster, ControlEngine getControlEngine, FriendlyByteBuf getBuffer) {}

    private static final int DEFAULT_MAX_CHARGING_TICKS = 20;

    private final Consumer<PlayerPatch<?>> startCharging;
    private final Consumer<SkillContainer> resetCharging;
    private final int allowedMaxChargingTicks;
    private final int maxChargingTicks;
    private final int minChargingTicks;
    private final Consumer<CastSkillContext> castSkill;
    private final Consumer<GatherChargingArgumentsContext> gatherChargingArguments;
    private final Consumer<PlayerPatch<?>> chargingTick;
    private final String keyMapping;

    public CustomChargeableSkill(CustomChargeableSkillBuilder builder) {
        super(builder);
        this.startCharging = builder.startCharging;
        this.resetCharging = builder.resetCharging;
        this.maxChargingTicks = builder.maxChargingTicks > 0 ? builder.maxChargingTicks : builder.allowedMaxChargingTicks > 0 ? builder.allowedMaxChargingTicks : DEFAULT_MAX_CHARGING_TICKS;
        this.allowedMaxChargingTicks = builder.allowedMaxChargingTicks > 0 ? builder.allowedMaxChargingTicks : this.maxChargingTicks;
        this.minChargingTicks = builder.minChargingTicks;
        this.castSkill = builder.castSkill;
        this.gatherChargingArguments = builder.gatherChargingArguments;
        this.chargingTick = builder.chargingTick;
        this.keyMapping = builder.keyMapping;
    }

    @Override
    public void startHolding(SkillContainer container)
    {
        ChargeableSkill.super.startHolding(container);
        if (startCharging != null)
        {
            CallbackUtils.safeCallback(startCharging, container.getExecutor(), "Error while executing startCharging for skill: " + getRegistryName());
        }
    }

    @Override
    public void resetHolding(SkillContainer container)
    {
        ChargeableSkill.super.resetHolding(container);
        if (resetCharging != null) {
            CallbackUtils.safeCallback(resetCharging, container, "Error while executing resetCharging for skill: " + getRegistryName());
        }
    }

    @Override
    public int getAllowedMaxChargingTicks() {
        return allowedMaxChargingTicks;
    }

    @Override
    public int getMaxChargingTicks() {
        return maxChargingTicks;
    }

    @Override
    public int getMinChargingTicks() {
        return minChargingTicks;
    }

    @Override
    public void onStopHolding(SkillContainer skillContainer, SPSkillExecutionFeedback spSkillExecutionFeedback) {
        if (castSkill != null) {
            CallbackUtils.safeCallback(castSkill, new CastSkillContext(this, skillContainer, spSkillExecutionFeedback), "Error while executing onCastSkill for skill: " + getRegistryName());
        }
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public void executeOnClient(SkillContainer container, FriendlyByteBuf args)
    {
        super.executeOnClient(container, args);
        container.getExecutor().resetHolding();
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public void cancelOnClient(SkillContainer container, FriendlyByteBuf args)
    {
        super.cancelOnClient(container, args);
        container.getExecutor().resetHolding();
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public void gatherHoldArguments(SkillContainer container, ControlEngine controlEngine, FriendlyByteBuf buffer)
    {
        if (gatherChargingArguments != null) {
            CallbackUtils.safeCallback(gatherChargingArguments, new GatherChargingArgumentsContext(this, container.getClientExecutor(), controlEngine, buffer), "Error while executing gatherChargingArguments for skill: " + getRegistryName());
        }
    }

    @Override
    public void holdTick(SkillContainer container)
    {
        ChargeableSkill.super.holdTick(container);
        if (chargingTick != null) {
            CallbackUtils.safeCallback(chargingTick, container.getExecutor(), "Error while executing chargingTick for skill: " + getRegistryName());
        }
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public KeyMapping getKeyMapping() {
        for (KeyMapping mapping : Minecraft.getInstance().options.keyMappings) {
            if (mapping.getName().equals(this.keyMapping)) {
                return mapping;
            }
        }

        if (this.category == SkillCategories.DODGE) return EpicFightKeyMappings.DODGE;
        if (this.category == SkillCategories.GUARD) return EpicFightKeyMappings.GUARD;
        if (this.category == SkillCategories.MOVER) return EpicFightKeyMappings.MOVER_SKILL;
        return EpicFightKeyMappings.WEAPON_INNATE_SKILL;
    }

    @Info("""
        Creates a new chargeable skill. It is a weapon innate skill that is held by default. These are optional:
        - maxChargingTicks: 20 ticks by default
        - allowedMaxChargingTicks: the same as maxChargingTicks by default
        - minChargingTicks
        - setKeyMapping: the key of the skill category by default
        """)
    public static class CustomChargeableSkillBuilder extends CustomSkillBuilder {
        private Consumer<PlayerPatch<?>> startCharging;
        private Consumer<SkillContainer> resetCharging;
        private int allowedMaxChargingTicks;
        private int maxChargingTicks;
        private int minChargingTicks;
        private Consumer<CastSkillContext> castSkill;
        private Consumer<GatherChargingArgumentsContext> gatherChargingArguments;
        private Consumer<PlayerPatch<?>> chargingTick;
        private String keyMapping;

        public CustomChargeableSkillBuilder(ResourceLocation id) {
            super(id);
            this.category = SkillCategories.WEAPON_INNATE;
            this.activateType = ActivateType.HELD;
        }

        @Info("""
                Called when the skill starts charging.
                """)
        public CustomChargeableSkillBuilder startCharging(Consumer<PlayerPatch<?>> startCharging) {
            this.startCharging = startCharging;
            return this;
        }

        @Info("""
                Called when the skill charge is reset.
                """)
        public CustomChargeableSkillBuilder resetCharging(Consumer<SkillContainer> resetCharging) {
            this.resetCharging = resetCharging;
            return this;
        }

        @Info("""
                The maximum amount of ticks the skill can be charged.
                """)
        public CustomChargeableSkillBuilder allowedMaxChargingTicks(int allowedMaxChargingTicks) {
            this.allowedMaxChargingTicks = allowedMaxChargingTicks;
            return this;
        }

        @Info("""
                The cap for the amount of ticks the skill can be charged.
                """)
        public CustomChargeableSkillBuilder maxChargingTicks(int maxChargingTicks) {
            this.maxChargingTicks = maxChargingTicks;
            return this;
        }

        @Info("""
                The minimum amount of ticks the skill can be charged before it is cast.
                """)
        public CustomChargeableSkillBuilder minChargingTicks(int minChargingTicks) {
            this.minChargingTicks = minChargingTicks;
            return this;
        }

        @Info("""
                Called when the skill is done charging and the key is released.
                """)
        public CustomChargeableSkillBuilder onCastSkill(Consumer<CastSkillContext> castSkill) {
            this.castSkill = castSkill;
            return this;
        }

        @Info("""
                Called when the skill has started charging.
                """)
        public CustomChargeableSkillBuilder gatherChargingArguments(Consumer<GatherChargingArgumentsContext> gatherChargingArguments) {
            this.gatherChargingArguments = gatherChargingArguments;
            return this;
        }

        @Info("""
                The key mapping that is used to charge the skill.
                This uses a string that matches the ID of the key mapping. IDs of key mappings can be found in the `options.txt` file in the Minecraft directory. (e.g. `key.jump` or `key.attack`)
                """)
        public CustomChargeableSkillBuilder setKeyMapping(String keyMapping) {
            this.keyMapping = keyMapping;
            return this;
        }

        public CustomChargeableSkillBuilder onChargingTick(Consumer<PlayerPatch<?>> chargingTick) {
            this.chargingTick = chargingTick;
            return this;
        }

        @Override
        public CustomChargeableSkill createObject() {
            return new CustomChargeableSkill(this);
        }
    }
}
