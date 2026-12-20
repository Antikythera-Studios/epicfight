package yesman.epicfight.compat.kubejs;

import dev.latvian.mods.kubejs.KubeJSPlugin;
import dev.latvian.mods.kubejs.registry.BuilderBase;
import dev.latvian.mods.kubejs.registry.RegistryInfo;
import dev.latvian.mods.kubejs.script.BindingsEvent;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.latvian.mods.rhino.util.wrap.TypeWrappers;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.RegistryObject;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.data.reloader.SkillManager;
import yesman.epicfight.client.ClientEngine;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.compat.kubejs.skill.CustomChargeableSkill;
import yesman.epicfight.compat.kubejs.skill.CustomPassiveSkill;
import yesman.epicfight.compat.kubejs.skill.CustomSkill;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillDataKeys;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.entity.eventlistener.PlayerEventListener;

public class EpicFightKubeJSPlugin extends KubeJSPlugin {
    public static final RegistryInfo<Skill> SKILL_REGISTRY = RegistryInfo.of(SkillManager.SKILL_REGISTRY_KEY, Skill.class);

    @Override
    public void init() {
        SKILL_REGISTRY.addType("basic", CustomSkill.CustomSkillBuilder.class, CustomSkill.CustomSkillBuilder::new);
        SKILL_REGISTRY.addType("passive", CustomPassiveSkill.CustomPassiveSkillBuilder.class, CustomPassiveSkill.CustomPassiveSkillBuilder::new);
        SKILL_REGISTRY.addType("chargeable", CustomChargeableSkill.CustomChargeableSkillBuilder.class, CustomChargeableSkill.CustomChargeableSkillBuilder::new);
    }

    @Override
    public void registerBindings(BindingsEvent event) {
        event.add("EpicFightCapabilities", EpicFightCapabilities.class);
        event.add("ServerPlayerPatch", ServerPlayerPatch.class);
        event.add("PlayerPatch", PlayerPatch.class);
        event.add("EventType", PlayerEventListener.EventType.class);
        event.add("SkillSlots", SkillSlots.class);
        event.add("SkillDataKeys", SkillDataKeys.class);

        event.add("EFUtils", EFUtilsJS.class);

        if (event.getType() == ScriptType.CLIENT && FMLEnvironment.dist.isClient()) {
            event.add("ClientEngine", ClientEngine.getInstance());
            event.add("ControlEngine", ClientEngine.getInstance().controlEngine);
            event.add("LocalPlayerPatch", LocalPlayerPatch.class);
        }
    }

    @Override
    public void registerTypeWrappers(ScriptType type, TypeWrappers typeWrappers) {
        typeWrappers.registerSimple(Skill.class, o -> {
            if (o == null || o instanceof Skill) return (Skill) o;
            if (o instanceof RegistryObject<?> reg) return (Skill) reg.get();
            if (o instanceof BuilderBase<?> builder) return SkillManager.getSkill(builder.id.toString());
            if (o instanceof CharSequence || o instanceof ResourceLocation) return SkillManager.getSkill(o.toString());
            throw new IllegalArgumentException("Object " + o + " of class " + o.getClass().getName() + " cannot be converted to type yesman.epicfight.skill.Skill");
        });
        typeWrappers.registerSimple(AssetAccessor.class, o -> o instanceof CharSequence, o -> getAnimation(o.toString()));
        typeWrappers.registerSimple(AnimationAccessor.class, o -> o instanceof CharSequence, o -> getAnimation(o.toString()));
    }

    private static AnimationAccessor<?> getAnimation(String id) {
        AnimationAccessor<?> animation = AnimationManager.byKey(id);

        if (animation == null) {
            throw new IllegalArgumentException("No animation with id '" + id + "'");
        }

        return animation;
    }
}
