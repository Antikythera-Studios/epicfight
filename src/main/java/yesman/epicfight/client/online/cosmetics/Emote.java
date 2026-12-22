package yesman.epicfight.client.online.cosmetics;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.EmoteAnimation;
import yesman.epicfight.main.EpicFightMod;

/// An emote players can pick in the emote wheel, read from the `epicfight/emote` folder of datapacks
public record Emote(ResourceLocation animationId, String title, float snapshotTimeStamp, PreviewCameraTransform previewCameraTransform) {
	public static final ResourceKey<Registry<Emote>> REGISTRY_KEY = ResourceKey.createRegistryKey(EpicFightMod.identifier("emote"));
	
	public static final Codec<Emote> CODEC = RecordCodecBuilder.create(instance ->
		instance.group(
			ResourceLocation.CODEC.fieldOf("animation").forGetter(Emote::animationId),
			Codec.STRING.fieldOf("title").forGetter(Emote::title),
			Codec.FLOAT.optionalFieldOf("snapshot_time_stamp", 0.0F).forGetter(Emote::snapshotTimeStamp),
			PreviewCameraTransform.CODEC.fieldOf("preview_camera_transform").forGetter(Emote::previewCameraTransform)
		)
		.apply(instance, Emote::new)
	);
	
	/// The animation to play, null when it is missing
	@Nullable
	public AnimationAccessor<? extends EmoteAnimation> animation() {
		return AnimationManager.byKey(this.animationId);
	}
	
	public record PreviewCameraTransform(double zoom, float xRot, float yRot, float xMove, float yMove) {
		public static final Codec<PreviewCameraTransform> CODEC = RecordCodecBuilder.create(instance ->
			instance.group(
				Codec.DOUBLE.fieldOf("zoom").forGetter(PreviewCameraTransform::zoom),
				Codec.FLOAT.fieldOf("x_rotation").forGetter(PreviewCameraTransform::xRot),
				Codec.FLOAT.fieldOf("y_rotation").forGetter(PreviewCameraTransform::yRot),
				Codec.FLOAT.fieldOf("x_translation").forGetter(PreviewCameraTransform::xMove),
				Codec.FLOAT.fieldOf("y_translation").forGetter(PreviewCameraTransform::yMove)
			)
			.apply(instance, PreviewCameraTransform::new)
		);
	}
}
