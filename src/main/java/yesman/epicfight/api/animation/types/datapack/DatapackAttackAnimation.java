package yesman.epicfight.api.animation.types.datapack;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import yesman.epicfight.api.animation.AnimationClip;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.asset.JsonAssetLoader;
import yesman.epicfight.api.client.animation.property.ClientAnimationProperties;
import yesman.epicfight.api.client.animation.property.TrailInfo;
import yesman.epicfight.api.collider.Collider;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.gameasset.ColliderPreset;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

import java.util.Locale;
import java.util.NoSuchElementException;

public class DatapackAttackAnimation extends AttackAnimation implements DatapackAnimation<DatapackAttackAnimation> {
	private static Phase[] convertListTagToPhases(ListTag listTag, Armature armature) {
        float start = 0.0F;
        Phase[] phases = new Phase[listTag.size()];

        for (int i = 0; i < phases.length; i++) {
            String phaseName = "Phase " + i;
            CompoundTag phase = listTag.getCompound(i).orElseThrow(
                () -> new NoSuchElementException(phaseName + ": Expected a compound"));
            float antic = phase.getFloat("antic").orElseThrow(() -> new NoSuchElementException(phaseName + ": Antic not specified"));
            float preDelay = phase.getFloat("preDelay").orElseThrow(() -> new NoSuchElementException(phaseName + ": Pre-Delay not specified"));
            float contact = phase.getFloat("contact").orElseThrow(() -> new NoSuchElementException(phaseName + ": Contact not specified"));
            float recovery = phase.getFloat("recovery").orElseThrow(() -> new NoSuchElementException(phaseName + ": Recovery not specified"));
            String handName = phase.getString("hand").orElseThrow(() -> new NoSuchElementException(phaseName + ": Hand not specified"));
            String jointAddress = phase.getString("joint").orElseThrow(() -> new NoSuchElementException(phaseName + ": Joint not specified"));

            InteractionHand hand = InteractionHand.valueOf(handName.toUpperCase(Locale.ROOT));
            String jointName = jointAddress.substring(jointAddress.lastIndexOf('.') + 1);
            Joint joint = armature.searchJointByName(jointName);
            if (joint == null) {
                throw new NoSuchElementException(phaseName + ": Unknown joint " + jointAddress);
            }

            Collider collider = null;
            var colliderTag = phase.getCompound("collider");
            if (colliderTag.isPresent()) {
                try {
                    collider = ColliderPreset.deserializeSimpleCollider(colliderTag.get());
                } catch (IllegalArgumentException ignored) {
                    // Preserve the weapon collider fallback for older malformed custom collider tags.
                }
            }

            phases[i] = new Phase(start, antic, preDelay, contact, recovery, recovery, hand, joint, collider);
            start = recovery;
        }
        return phases;
    }

	protected AnimationClip clip;
	protected EditorAnimation fakeAnimation;
	protected Identifier registryName;
	
	public DatapackAttackAnimation(float convertTime, String path, AssetAccessor<? extends Armature> armature, ListTag phases) {
		super(convertTime, path, armature, convertListTagToPhases(phases, armature.get()));
		
		((DatapackAnimation<DatapackAttackAnimation>)this).setRegistryName(Identifier.parse(path));
		this.accessor = this;
	}
	
	public DatapackAttackAnimation(float convertTime, String path, AssetAccessor<? extends Armature> armature, Phase... phases) {
		super(convertTime, path, armature, phases);
		
		((DatapackAnimation<DatapackAttackAnimation>)this).setRegistryName(Identifier.parse(path));
		this.accessor = this;
	}
	
	@Override
	public void setCreator(EditorAnimation fakeAnimation) {
		this.fakeAnimation = fakeAnimation;
	}
	
	@Override
	public EditorAnimation getCreator() {
		return this.fakeAnimation;
	}
	
	@Override
	public void setAnimationClip(AnimationClip clip) {
		this.clip = clip;
	}
	
	@Override
	public AnimationClip getAnimationClip() {
		return this.clip;
	}
	
	@Override
	public void putOnPlayer(AnimationPlayer animationPlayer, LivingEntityPatch<?> entitypatch) {
		animationPlayer.setPlayAnimation(this);
		animationPlayer.tick(entitypatch);
	}
	
	@Override
	public EditorAnimation readAnimationFromJson(JsonAssetLoader.TransformFormat transformFormat, JsonArray rawAnimationJson) {
		EditorAnimation fakeAnimation = new EditorAnimation(this.registryName().toString(), this.armature, this.clip, transformFormat, rawAnimationJson);
		fakeAnimation.setAnimationClass(EditorAnimation.AnimationType.ATTACK);
		fakeAnimation.setParameter("convertTime", this.transitionTime);
		fakeAnimation.setParameter("path", this.registryName().toString());
		fakeAnimation.setParameter("armature", this.armature);
		
		ListTag listTag = new ListTag();
		
		for (AttackAnimation.Phase phase : this.phases) {
			CompoundTag compTag = new CompoundTag();
			
			compTag.putFloat("start", phase.start);
			compTag.putFloat("antic", phase.antic);
			compTag.putFloat("preDelay", phase.preDelay);
			compTag.putFloat("contact", phase.contact);
			compTag.putFloat("recovery", phase.recovery);
			compTag.putFloat("end", phase.end);
			compTag.putString("hand", phase.hand.toString());
			
			if (phase.colliders[0].getSecond() != null) {
				compTag.put("collider", phase.colliders[0].getSecond().serialize(new CompoundTag()));
			}
			
			compTag.putString("joint", this.armature.registryName() +"."+ phase.colliders[0].getFirst().getName());
			
			listTag.add(compTag);
		}
		
		fakeAnimation.setParameter("phases", listTag);
		
		this.getProperty(ClientAnimationProperties.TRAIL_EFFECT).ifPresent((trailInfos) -> {
			JsonArray trailArray = new JsonArray();
			
			for (TrailInfo trailInfo : trailInfos) {
				JsonObject trailObj = new JsonObject();
				trailObj.addProperty("start_time", trailInfo.startTime());
				trailObj.addProperty("end_time", trailInfo.endTime());
				trailObj.addProperty("joint", trailInfo.joint());
				trailObj.addProperty("item_skin_hand", trailInfo.hand().toString());
				trailArray.add(trailObj);
			}
			
			fakeAnimation.getPropertiesJson().add("trail_effects", trailArray);
			fakeAnimation.addProperty(ClientAnimationProperties.TRAIL_EFFECT, trailInfos);
		});
		
		this.fakeAnimation = fakeAnimation;
		
		return fakeAnimation;
	}

	@Override
	public DatapackAttackAnimation get() {
		return this;
	}
	
	@Override
	public void setRegistryName(Identifier registryName) {
		this.registryName = registryName;
	}
	
	@Override
	public Identifier registryName() {
		return this.registryName;
	}

	@Override
	public boolean isPresent() {
		return true;
	}
}
