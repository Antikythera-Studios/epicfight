package yesman.epicfight.api.animation.types.datapack;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import com.google.common.collect.Maps;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import yesman.epicfight.api.animation.AnimationClip;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.animation.JointTransform;
import yesman.epicfight.api.animation.TransformSheet;
import yesman.epicfight.api.animation.types.AirSlashAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.BasicAttackAnimation;
import yesman.epicfight.api.animation.types.DashAttackAnimation;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.animation.types.EmoteAnimation;
import yesman.epicfight.api.animation.types.HitAnimation;
import yesman.epicfight.api.animation.types.KnockdownAnimation;
import yesman.epicfight.api.animation.types.LongHitAnimation;
import yesman.epicfight.api.animation.types.MovementAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.asset.JsonAssetLoader;
import yesman.epicfight.api.client.animation.AnimationSubFileReader;
import yesman.epicfight.api.collider.Collider;
import yesman.epicfight.api.collider.MultiOBBCollider;
import yesman.epicfight.api.collider.OBBCollider;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.ParseUtil;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

@OnlyIn(Dist.CLIENT)
public class EditorAnimation extends StaticAnimation implements AnimationAccessor<EditorAnimation> {
	public static final String BASIS_ATTACK_SPEED = "basis_attack_speed";
	public static final String ATTACK_SPEED_FACTOR = "attack_speed_factor";
	
	private static final List<String> PHASE_TIMES = List.of("antic", "preDelay", "contact", "recovery");
	private static final float TRIM_EPSILON = 0.001F;
	
	private AnimationType animationType;
	private AnimationClip animationClip;
	private Map<String, Object> constructorParams = Maps.newLinkedHashMap();
	private JsonArray rawAnimation;
	private JsonObject properties = new JsonObject();
	private JsonObject serializedProperties = new JsonObject();
	
	public EditorAnimation(String path, AssetAccessor<? extends Armature> armature, AnimationClip clip, JsonArray rawAnimation) {
		super(ResourceLocation.withDefaultNamespace(""), 0.0F, false, "", armature);
		
		this.animationClip = clip;
		this.rawAnimation = rawAnimation;
		this.constructorParams.put("path", path);
		this.constructorParams.put("armature", armature);
	}
	
	@SuppressWarnings("unchecked")
	public <T> T getParameter(String key) {
		return (T)this.constructorParams.get(key);
	}
	
	public void setParameter(String key, Object value) {
		if (this.constructorParams.containsKey(key)) {
			this.constructorParams.put(key, value);
		} else {
			throw new IllegalStateException("No key " + key);
		}
	}
	
	public AnimationType getAnimationClass() {
		return this.animationType;
	}
	
	public JsonObject getPropertiesJson() {
		return this.properties;
	}
	
	/// The "properties" object of the animation file, read by [AnimationManager].
	public JsonObject getSerializedProperties() {
		return this.serializedProperties;
	}
	
	public void setAnimationClass(AnimationType animationClass) {
		String prevPath = this.getParameter("path");
		
		this.constructorParams.clear();
		PARAMETERS.get(animationClass).keySet().forEach((k) -> this.constructorParams.put(k, null));
		
		this.setParameter("armature", this.getArmature());
		this.setParameter("path", prevPath);
		
		if (AttackAnimation.class.isAssignableFrom(animationClass.getAnimationClass())) {
			this.setParameter("phases", new ListTag());
		} else {
			this.serializedProperties.remove(BASIS_ATTACK_SPEED);
			this.serializedProperties.remove(ATTACK_SPEED_FACTOR);
		}
		
		this.animationType = animationClass;
	}
	
	@Override
	public float getTransitionTime() {
		Object convTime = this.getParameter("convertTime");
		return convTime == null ? 0.0F : (float)convTime;
	}
	
	@Override
	public AnimationClip getAnimationClip() {
		return this.animationClip;
	}
	
	@Override
	public ResourceLocation getRegistryName() {
		return ResourceLocation.parse((String)this.constructorParams.get("path"));
	}
	
	@Override
	public void putOnPlayer(AnimationPlayer animationPlayer, LivingEntityPatch<?> entitypatch) {
		animationPlayer.setPlayAnimation(this.getAccessor());
		animationPlayer.tick(entitypatch);
	}
	
	public JsonArray getRawAnimationJson() {
		return this.rawAnimation;
	}
	
	public String getInvocationCommand() throws Exception {
		if (this.animationType == null) {
			throw new IllegalStateException("Animation type is not defined.");
		}
		
		switch (this.animationType) {
		case STATIC, MOVEMENT, EMOTE:
			return String.format("(%s#F,%b#Z,%s#java.lang.String,%s#" + Armature.class.getTypeName() + ")#%s", this.constructorParams.get("convertTime"), this.constructorParams.get("isRepeat"), this.constructorParams.get("path"), this.constructorParams.get("armature"), this.animationType.animCls.getTypeName());
		case SHORT_HIT, LONG_HIT, KNOCK_DOWN:
			return String.format("(%s#F,%s#java.lang.String,%s#" + Armature.class.getTypeName() + ")#%s", this.constructorParams.get("convertTime"), this.constructorParams.get("path"), this.constructorParams.get("armature"), this.animationType.animCls.getTypeName());
		case ATTACK, BASIC_ATTACK, DASH_ATTACK, AIR_SLASH:
			ListTag phasesTag = this.getParameter("phases");
			StringBuilder sb = new StringBuilder("[");
			float start = 0.0F;
			
			
			for (int i = 0; i < phasesTag.size(); i++) {
				CompoundTag phaseCompound = phasesTag.getCompound(i);
				float antic = phaseCompound.getFloat("antic");
				float preDelay = phaseCompound.getFloat("preDelay");
				float contact = phaseCompound.getFloat("contact");
				float recovery = phaseCompound.getFloat("recovery");
				float end;
				
				if (i < phasesTag.size() - 1) {
					CompoundTag nextTag = phasesTag.getCompound(i + 1);
					end = nextTag.getFloat("antic");
				} else {
					end = recovery;
				}
				
				String hand = phaseCompound.getString("hand");
				String joint = phaseCompound.getString("joint");
				String colliderInvokeCommand;
				
				if (phaseCompound.contains("collider")) {
					CompoundTag colliderTag = phaseCompound.getCompound("collider");
					int colliderCount = colliderTag.getInt("number");
					ListTag center = colliderTag.getList("center", Tag.TAG_DOUBLE);
					ListTag size = colliderTag.getList("size", Tag.TAG_DOUBLE);
					
					if (colliderCount == 1) {
						colliderInvokeCommand = String.format("(%s#D,%s#D,%s#D,%s#D,%s#D,%s#D)#%s", size.get(0), size.get(1), size.get(2), center.get(0), center.get(1), center.get(2), OBBCollider.class.getTypeName());
					} else {
						colliderInvokeCommand = String.format("(%d#I,%s#D,%s#D,%s#D,%s#D,%s#D,%s#D)#%s", colliderCount, size.get(0), size.get(1), size.get(2), center.get(0), center.get(1), center.get(2), MultiOBBCollider.class.getTypeName());
					}
				} else {
					colliderInvokeCommand = "null#" + Collider.class.getTypeName();
				}
				
				sb.append(String.format("(%s#F,%s#F,%s#F,%s#F,%s#F,%s#F,%s#net.minecraft.world.InteractionHand,%s#" + Joint.class.getTypeName() + ",%s)", start, antic, preDelay, contact, recovery, end, hand, joint, colliderInvokeCommand));
				
				if (i < phasesTag.size() - 1) {
					sb.append(",");
					start = end;
				}
			}
			
			sb.append("]#" + AttackAnimation.Phase.class.getTypeName());
			
			return String.format("(%s#F,%s#java.lang.String,%s#" + Armature.class.getTypeName() + ",%s)#%s",
					this.constructorParams.get("convertTime"),
					this.constructorParams.get("path"),
					this.constructorParams.get("armature"), 
					sb.toString(),
					this.animationType.animCls.getTypeName());
		}
		
		throw new IllegalStateException("Invalid animation type: " + this.animationType);
	}
	
	public EditorAnimation deepCopy() {
		EditorAnimation fakeAnimation = new EditorAnimation(this.getParameter("path"), this.armature, this.animationClip, this.rawAnimation);
		fakeAnimation.animationType = this.animationType;
		fakeAnimation.constructorParams.clear();
		fakeAnimation.constructorParams.putAll(this.constructorParams);
		fakeAnimation.constructorParams.computeIfPresent("phases", (key, phases) -> ((ListTag)phases).copy());
		fakeAnimation.properties = this.properties.deepCopy();
		fakeAnimation.serializedProperties = this.serializedProperties.deepCopy();
		
		return fakeAnimation;
	}
	
	/// Cuts off everything before the start and after the end, and moves the phases and trails to their new times.
	public void trim(float start, float end) {
		JsonArray trimmed = new JsonArray();
		boolean root = true;
		
		for (JsonElement element : this.rawAnimation) {
			JsonObject jointObject = element.getAsJsonObject();
			Joint joint = this.getArmature().get().searchJointByName(jointObject.get("name").getAsString());
			
			if (joint != null) {
				trimmed.add(trimJoint(jointObject, this.animationClip.getJointTransform(joint.getName()), joint, root, start, end));
				root = false;
			}
		}
		
		JsonObject rootJson = new JsonObject();
		rootJson.add("animation", trimmed);
		
		this.rawAnimation = trimmed;
		this.animationClip = new JsonAssetLoader(rootJson, this.getRegistryName()).loadAnimationClip(this.getArmature().get());
		
		if (this.getParameter("phases") instanceof ListTag phases) {
			phases.removeIf((phase) -> isOutside((CompoundTag)phase, "antic", "recovery", start, end));
			phases.forEach((phase) -> PHASE_TIMES.forEach((key) -> {
				if (phase instanceof CompoundTag phaseTag && phaseTag.contains(key)) {
					phaseTag.putFloat(key, trimTime(phaseTag.getFloat(key), start, end));
				}
			}));
		}
		
		if (this.properties.has("trail_effects")) {
			JsonArray trails = new JsonArray();
			
			for (JsonElement element : this.properties.getAsJsonArray("trail_effects")) {
				JsonObject trail = element.getAsJsonObject();
				float trailStart = trail.get("start_time").getAsFloat();
				float trailEnd = trail.get("end_time").getAsFloat();
				
				if (trailEnd > start && trailStart < end) {
					trail.addProperty("start_time", trimTime(trailStart, start, end));
					trail.addProperty("end_time", trimTime(trailEnd, start, end));
					trails.add(trail);
				}
			}
			
			this.properties.add("trail_effects", trails);
		}
	}
	
	private static boolean isOutside(CompoundTag tag, String beginKey, String endKey, float start, float end) {
		return tag.contains(endKey) && tag.getFloat(endKey) <= start || tag.contains(beginKey) && tag.getFloat(beginKey) >= end;
	}
	
	private static float trimTime(float time, float start, float end) {
		return Math.round(Mth.clamp(time - start, 0.0F, end - start) * 10000.0F) / 10000.0F;
	}
	
	private static JsonObject trimJoint(JsonObject jointObject, TransformSheet sheet, Joint joint, boolean root, float start, float end) {
		JsonArray times = jointObject.getAsJsonArray("time");
		JsonArray transforms = jointObject.getAsJsonArray("transform");
		JsonArray newTimes = new JsonArray();
		JsonArray newTransforms = new JsonArray();
		boolean matrixFormat = !transforms.isEmpty() && transforms.get(0).isJsonArray();
		float last = -1.0F;
		
		for (int i = 0; i < times.size(); i++) {
			float time = times.get(i).getAsFloat();
			
			if (time < start - TRIM_EPSILON || time > end + TRIM_EPSILON) {
				continue;
			}
			
			if (newTimes.isEmpty() && time > start + TRIM_EPSILON) {
				newTimes.add(0.0F);
				newTransforms.add(serializeTransform(sheet.getInterpolatedTransform(start), joint, root, matrixFormat));
			}
			
			last = trimTime(time, start, end);
			newTimes.add(last);
			newTransforms.add(transforms.get(i));
		}
		
		if (newTimes.isEmpty()) {
			newTimes.add(0.0F);
			newTransforms.add(serializeTransform(sheet.getInterpolatedTransform(start), joint, root, matrixFormat));
			last = 0.0F;
		}
		
		float length = trimTime(end, start, end);
		
		if (last < length - TRIM_EPSILON) {
			newTimes.add(length);
			newTransforms.add(serializeTransform(sheet.getInterpolatedTransform(end), joint, root, matrixFormat));
		}
		
		JsonObject trimmed = new JsonObject();
		trimmed.add("name", jointObject.get("name"));
		trimmed.add("time", newTimes);
		trimmed.add("transform", newTransforms);
		
		return trimmed;
	}
	
	/// Writes a transform the way [JsonAssetLoader#getTransformSheet] reads it.
	private static JsonElement serializeTransform(JointTransform transform, Joint joint, boolean root, boolean matrixFormat) {
		if (matrixFormat) {
			OpenMatrix4f matrix = transform.toMatrix().mulFront(joint.getLocalTransform());
			
			if (root) {
				matrix.mulFront(JsonAssetLoader.MINECRAFT_TO_BLENDER_COORD);
			}
			
			return toJsonArray(OpenMatrix4f.transpose(matrix, null).toList());
		}
		
		JsonObject attributes = new JsonObject();
		attributes.add("loc", toJsonArray(List.of(transform.translation().x, transform.translation().y, transform.translation().z)));
		attributes.add("rot", toJsonArray(List.of(transform.rotation().w, -transform.rotation().x, -transform.rotation().y, -transform.rotation().z)));
		attributes.add("sca", toJsonArray(List.of(transform.scale().x, transform.scale().y, transform.scale().z)));
		
		return attributes;
	}
	
	private static JsonArray toJsonArray(List<Float> values) {
		JsonArray array = new JsonArray();
		values.forEach(array::add);
		
		return array;
	}
	
	@SuppressWarnings({ "rawtypes", "unchecked" })
	public DatapackAnimation<? extends StaticAnimation> createAnimation() throws Throwable {
		try {
			if (this.animationType == null) {
				throw new IllegalStateException("Animation type is not defined.");
			}
			
			Map<String, Class<?>> map = PARAMETERS.get(this.animationType);
			Class[] paramClasses = map.values().toArray(new Class[0]);
			Object[] params = this.constructorParams.values().toArray();
			Constructor<? extends DatapackAnimation> constructor = switchType(this.animationType).getConstructor(paramClasses);
			
			DatapackAnimation<? extends StaticAnimation> animation = constructor.newInstance(params);
			animation.setAnimationClip(this.animationClip);
			animation.setCreator(this);
			
			AnimationSubFileReader.SUBFILE_CLIENT_PROPERTY.apply(this.properties, animation.get());
			
			return animation;
		} catch (IllegalArgumentException e) {
			e.printStackTrace();
			
			StringBuilder sb = new StringBuilder();
			Iterator<Map.Entry<String, Object>> iter = this.constructorParams.entrySet().iterator();
			
			while (iter.hasNext()) {
				Map.Entry<String, Object> entry = iter.next();
				sb.append(String.format(iter.hasNext() ? "%s(%s:%s), " : "%s(%s:%s)", entry.getKey(), entry.getValue(), entry.getValue() == null ? null : entry.getValue().getClass().getSimpleName()));
			}
			
			throw new IllegalArgumentException(String.format("Invalid arguments for %s: %s", ParseUtil.snakeToSpacedCamel(this.animationType.toString()), sb.toString()));
		} catch (InvocationTargetException e) {
			e.printStackTrace();
			throw e.getTargetException();
		} catch (Exception e) {
			e.printStackTrace();
			throw e;
		}
	}
	
	private static final Map<AnimationType, Map<String, Class<?>>> PARAMETERS = Maps.newHashMap();
	private static final Map<AnimationType, Class<? extends DatapackAnimation<? extends StaticAnimation>>> FAKE_ANIMATIONS = Maps.newHashMap();
	
	static {
		Map<String, Class<?>> staticAnimationParameters = Maps.newLinkedHashMap();
		staticAnimationParameters.put("convertTime", float.class);
		staticAnimationParameters.put("isRepeat", boolean.class);
		staticAnimationParameters.put("path", String.class);
		staticAnimationParameters.put("armature", AssetAccessor.class);
		
		Map<String, Class<?>> hitAnimationParameters = Maps.newLinkedHashMap();
		hitAnimationParameters.put("convertTime", float.class);
		hitAnimationParameters.put("path", String.class);
		hitAnimationParameters.put("armature", AssetAccessor.class);
		
		Map<String, Class<?>> attackAnimationParameters = Maps.newLinkedHashMap();
		attackAnimationParameters.put("convertTime", float.class);
		attackAnimationParameters.put("path", String.class);
		attackAnimationParameters.put("armature", AssetAccessor.class);
		attackAnimationParameters.put("phases", ListTag.class);
		
		PARAMETERS.put(AnimationType.STATIC, staticAnimationParameters);
		PARAMETERS.put(AnimationType.MOVEMENT, staticAnimationParameters);
		PARAMETERS.put(AnimationType.EMOTE, staticAnimationParameters);
		PARAMETERS.put(AnimationType.ATTACK, attackAnimationParameters);
		PARAMETERS.put(AnimationType.BASIC_ATTACK, attackAnimationParameters);
		PARAMETERS.put(AnimationType.DASH_ATTACK, attackAnimationParameters);
		PARAMETERS.put(AnimationType.AIR_SLASH, attackAnimationParameters);
		PARAMETERS.put(AnimationType.SHORT_HIT, hitAnimationParameters);
		PARAMETERS.put(AnimationType.LONG_HIT, hitAnimationParameters);
		PARAMETERS.put(AnimationType.KNOCK_DOWN, hitAnimationParameters);
		
		FAKE_ANIMATIONS.put(AnimationType.STATIC, DatapackStaticAnimation.class);
		FAKE_ANIMATIONS.put(AnimationType.MOVEMENT, DatapackMovementAnimation.class);
		FAKE_ANIMATIONS.put(AnimationType.EMOTE, DatapackEmoteAnimation.class);
		FAKE_ANIMATIONS.put(AnimationType.ATTACK, DatapackAttackAnimation.class);
		FAKE_ANIMATIONS.put(AnimationType.BASIC_ATTACK, DatapackBasicAttackAnimation.class);
		FAKE_ANIMATIONS.put(AnimationType.DASH_ATTACK, DatapackDashAttackAnimation.class);
		FAKE_ANIMATIONS.put(AnimationType.AIR_SLASH, DatapackAirSlashAnimation.class);
		FAKE_ANIMATIONS.put(AnimationType.SHORT_HIT, DatapackHitAnimation.class);
		FAKE_ANIMATIONS.put(AnimationType.LONG_HIT, DatapackLongHitAnimation.class);
		FAKE_ANIMATIONS.put(AnimationType.KNOCK_DOWN, DatapackKnockdownAnimation.class);
	}
	
	public static Class<? extends DatapackAnimation<? extends StaticAnimation>> switchType(AnimationType cls) {
		return FAKE_ANIMATIONS.get(cls);
	}
	
	public static Class<? extends DatapackAnimation<? extends StaticAnimation>> switchType(Class<? extends StaticAnimation> cls) {
		for (AnimationType animType : AnimationType.values()) {
			if (animType.animCls == cls) {
				return FAKE_ANIMATIONS.get(animType);
			}
		}
		
		return DatapackStaticAnimation.class;
	}
	
	@OnlyIn(Dist.CLIENT)
	public static enum AnimationType {
		STATIC(StaticAnimation.class),
		MOVEMENT(MovementAnimation.class),
		ATTACK(AttackAnimation.class),
		BASIC_ATTACK(BasicAttackAnimation.class),
		DASH_ATTACK(DashAttackAnimation.class),
		AIR_SLASH(AirSlashAnimation.class),
		SHORT_HIT(HitAnimation.class),
		LONG_HIT(LongHitAnimation.class),
		KNOCK_DOWN(KnockdownAnimation.class),
		EMOTE(EmoteAnimation.class);
		
		final Class<? extends StaticAnimation> animCls;
		
		AnimationType(Class<? extends StaticAnimation> animCls) {
			this.animCls = animCls;
		}
		
		public Class<? extends StaticAnimation> getAnimationClass() {
			return this.animCls;
		}
		
		@Override
		public String toString() {
			return ParseUtil.snakeToSpacedCamel(this.name() + "_ANIMATION");
		}
	}

	@Override
	public EditorAnimation get() {
		return this;
	}

	@Override
	public ResourceLocation registryName() {
		return this.getRegistryName();
	}

	@Override
	public boolean isPresent() {
		return true;
	}

	@Override
	public int id() {
		return -1;
	}
	
	@Override
	public boolean inRegistry() {
		return false;
	}
	
	@SuppressWarnings("unchecked")
	@Override
	public <A extends DynamicAnimation> AnimationAccessor<A> getAccessor() {
		return (AnimationAccessor<A>)this;
	}
}