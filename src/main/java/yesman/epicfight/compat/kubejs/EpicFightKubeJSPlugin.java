package yesman.epicfight.compat.kubejs;

import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.registry.BuilderBase;
import dev.latvian.mods.kubejs.registry.BuilderTypeRegistry;
import dev.latvian.mods.kubejs.script.BindingRegistry;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.latvian.mods.kubejs.script.TypeWrapperRegistry;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.registries.DeferredHolder;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.client.ClientEngine;
import yesman.epicfight.client.events.engine.ControlEngine;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.compat.kubejs.skill.CustomChargeableSkill;
import yesman.epicfight.compat.kubejs.skill.CustomPassiveSkill;
import yesman.epicfight.compat.kubejs.skill.CustomSkill;
import yesman.epicfight.registry.EpicFightRegistries;
import yesman.epicfight.registry.entries.EpicFightSkillDataKeys;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

public class EpicFightKubeJSPlugin implements KubeJSPlugin {
    @Override
	public void registerBuilderTypes(BuilderTypeRegistry registry) {
    	registry.addDefault(EpicFightRegistries.Keys.SKILL, CustomSkill.CustomSkillBuilder.class, CustomSkill.CustomSkillBuilder::new);
    	
    	registry.of(EpicFightRegistries.Keys.SKILL, reg -> {
    		reg.add("basic", CustomSkill.CustomSkillBuilder.class, CustomSkill.CustomSkillBuilder::new);
    		reg.add("passive", CustomPassiveSkill.CustomPassiveSkillBuilder.class, CustomPassiveSkill.CustomPassiveSkillBuilder::new);
    		reg.add("chargeable", CustomChargeableSkill.CustomChargeableSkillBuilder.class, CustomChargeableSkill.CustomChargeableSkillBuilder::new);
    	});
    }
    
    @Override
    public void registerBindings(BindingRegistry event) {
        event.add("EpicFightCapabilities", EpicFightCapabilities.class);
        event.add("ServerPlayerPatch", ServerPlayerPatch.class);
        event.add("PlayerPatch", PlayerPatch.class);
        //event.add("EventType", PlayerEventListener.EventType.class);
        event.add("SkillSlots", SkillSlots.class);
        event.add("EpicFightSkillDataKeys", EpicFightSkillDataKeys.class);

        event.add("EFUtils", EFUtilsJS.class);
        
        if (event.type() == ScriptType.CLIENT && FMLEnvironment.dist.isClient()) {
            event.add("ClientEngine", ClientEngine.getInstance());
            event.add("ControlEngine", ControlEngine.getInstance());
            event.add("LocalPlayerPatch", LocalPlayerPatch.class);
        }
    }

    @Override
    public void registerTypeWrappers(TypeWrapperRegistry typeWrappers) {
        typeWrappers.register(Skill.class, o -> {
            if (o == null || o instanceof Skill) return (Skill) o;
            if (o instanceof DeferredHolder<?, ?> holder) return (Skill) holder.get();
            if (o instanceof BuilderBase<?> builder) return EpicFightRegistries.SKILL.get(builder.id);
            if (o instanceof CharSequence || o instanceof ResourceLocation) return EpicFightRegistries.SKILL.get(ResourceLocation.parse(o.toString()));
            throw new IllegalArgumentException("Object " + o + " of class " + o.getClass().getName() + " cannot be converted to type yesman.epicfight.skill.Skill");
        });
        typeWrappers.register(AssetAccessor.class, (o, target) -> o instanceof CharSequence, o -> getAnimation(o.toString()));
        typeWrappers.register(AnimationAccessor.class, (o, target) -> o instanceof CharSequence, o -> getAnimation(o.toString()));
    }

    private static AnimationAccessor<?> getAnimation(String id) {
        AnimationAccessor<?> animation = AnimationManager.byKey(id);

        if (animation == null) {
            throw new IllegalArgumentException("No animation with id '" + id + "'");
        }

        return animation;
    }
}
