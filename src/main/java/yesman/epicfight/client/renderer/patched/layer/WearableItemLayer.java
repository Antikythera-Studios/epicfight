package yesman.epicfight.client.renderer.patched.layer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import org.joml.Vector4f;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.armortrim.ArmorTrim;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.asset.JsonAssetLoader;
import yesman.epicfight.api.client.event.EpicFightClientEventHooks;
import yesman.epicfight.api.client.event.types.render.AnimatedArmorTextureEvent;
import yesman.epicfight.api.client.model.Mesh.DrawingFunction;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.api.client.model.Meshes;
import yesman.epicfight.api.client.model.rebake.ArmorLook;
import yesman.epicfight.api.client.model.rebake.ArmorRebaker;
import yesman.epicfight.api.client.model.rebake.BodyDeformation;
import yesman.epicfight.api.client.model.rebake.JointNames;
import yesman.epicfight.api.client.model.rebake.ModelSnapshot;
import yesman.epicfight.api.client.model.rebake.RebakedMesh;
import yesman.epicfight.api.client.model.rebake.TemplateRig;
import yesman.epicfight.api.client.model.transformer.HumanoidModelBaker;
import yesman.epicfight.api.exception.AssetLoadingException;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.ColorUtil;
import yesman.epicfight.api.utils.ParseUtil;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.events.engine.RenderEngine;
import yesman.epicfight.client.mesh.HumanoidMesh;
import yesman.epicfight.client.renderer.EpicFightRenderTypes;
import yesman.epicfight.client.renderer.RenderedItemContext;
import yesman.epicfight.main.EpicFightMod;
import yesman.epicfight.mixin.client.MixinHumanoidArmorLayer;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public class WearableItemLayer<E extends LivingEntity, T extends LivingEntityPatch<E>, M extends HumanoidModel<E>, AM extends HumanoidMesh> extends ModelRenderLayer<E, T, M, HumanoidArmorLayer<E, M, M>, AM> {
	private record ArmorKey(ResourceLocation item, EquipmentSlot slot, int tint, boolean slim, String layer, int shape, String sheet, int look) {
	}
	
	/// The model of an armor piece while it could not be rebaked, which is shared if it is one of the default armor meshes.
	private record Fallback(SkinnedMesh mesh, boolean shared) {
	}
	
	private static final EquipmentSlot[] ARMOR_DRAW_ORDER = {
		EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.HEAD
	};
	
	private static final Map<ArmorKey, SkinnedMesh> ARMOR_MODELS = new HashMap<> ();
	private static final Map<ResourceLocation, SkinnedMesh> ASSIGNED_MODELS = new HashMap<> ();
	private static final Map<ArmorKey, Fallback> FALLBACK_MODELS = new HashMap<> ();
	private static final Set<ResourceLocation> NOT_HAND_RIGGED = new HashSet<> ();
	
	private static final VertexConsumer UNUSED_ARMOR_BUFFER = new BufferBuilder(new ByteBufferBuilder(256), VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
	private static final VertexConsumer UNUSED_GLINT_BUFFER = new BufferBuilder(new ByteBufferBuilder(256), VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
	
	public static void clearModels() {
		ARMOR_MODELS.values().forEach(SkinnedMesh::destroy);
		ARMOR_MODELS.clear();
		ASSIGNED_MODELS.values().forEach(SkinnedMesh::destroy);
		ASSIGNED_MODELS.clear();
		FALLBACK_MODELS.values().stream().filter(fallback -> !fallback.shared()).map(Fallback::mesh).forEach(SkinnedMesh::destroy);
		FALLBACK_MODELS.clear();
		NOT_HAND_RIGGED.clear();
		ArmorRebaker.clear();
	}
	
	/// Assigns a mesh to an item, which is used instead of a rebaked one until the models are reloaded.
	public static void putModel(ResourceLocation rl, SkinnedMesh skinnedMesh) {
		SkinnedMesh previous = skinnedMesh == null ? ASSIGNED_MODELS.remove(rl) : ASSIGNED_MODELS.put(rl, skinnedMesh);
		
		if (previous != null && previous != skinnedMesh) {
			previous.destroy();
		}
	}
	
	@Nullable
	public static SkinnedMesh getCachedModel(Item item) {
		return item instanceof ArmorItem armorItem ? getCachedModel(item, armorItem.getEquipmentSlot()) : null;
	}
	
	@Nullable
	public static SkinnedMesh getCachedModel(Item item, EquipmentSlot slot) {
		ResourceLocation key = BuiltInRegistries.ITEM.getKey(item);
		SkinnedMesh assigned = ASSIGNED_MODELS.get(key);
		
		if (assigned != null) {
			return assigned;
		}
		
		for (Map.Entry<ArmorKey, SkinnedMesh> entry : ARMOR_MODELS.entrySet()) {
			if (entry.getKey().item().equals(key) && entry.getKey().slot() == slot) {
				return entry.getValue();
			}
		}
		
		return null;
	}
	
	private final boolean firstPersonModel;
	private final TextureAtlas armorTrimAtlas;
	
	public WearableItemLayer(AssetAccessor<AM> meshProvider, boolean firstPersonModel, ModelManager modelManager) {
		super(meshProvider);
		
		this.firstPersonModel = firstPersonModel;
		this.armorTrimAtlas = modelManager.getAtlas(Sheets.ARMOR_TRIMS_SHEET);
	}
	
	private void renderArmor(PoseStack poseStack, MultiBufferSource multiBufferSource, int packedLight, SkinnedMesh model, Armature armature, float r, float g, float b, ResourceLocation armorTexture, OpenMatrix4f[] poses) {
		model.draw(poseStack, multiBufferSource, RenderType.armorCutoutNoCull(armorTexture), packedLight, r, g, b, 1.0F, OverlayTexture.NO_OVERLAY, armature, poses);
	}
	
	private void renderGlint(PoseStack poseStack, MultiBufferSource multiBufferSource, int packedLight, SkinnedMesh model, Armature armature, OpenMatrix4f[] poses) {
		RenderType glint = glintFromOtherMods(RenderType.armorEntityGlint(), ItemRenderer::getArmorFoilBuffer);
		model.draw(poseStack, multiBufferSource, glint, packedLight, 1.0F, 1.0F, 1.0F, 1.0F, OverlayTexture.NO_OVERLAY, armature, poses);
		
		if (model instanceof RebakedMesh rebaked && rebaked.hasDirectGlint()) {
			RenderType directGlint = glintFromOtherMods(RenderType.entityGlintDirect(), (buffers, renderType, withGlint) -> ItemRenderer.getFoilBufferDirect(buffers, renderType, false, withGlint));
			model.draw(poseStack, multiBufferSource, directGlint, packedLight, 1.0F, 1.0F, 1.0F, 1.0F, OverlayTexture.NO_OVERLAY, armature, poses);
		}
	}
	
	@FunctionalInterface
	private interface FoilBufferGetter {
		VertexConsumer get(MultiBufferSource multiBufferSource, RenderType renderType, boolean withGlint);
	}
	
	/// Asks a vanilla foil buffer, which mods change to recolor the glint, and keeps the given glint if nobody did.
	private static RenderType glintFromOtherMods(RenderType glint, FoilBufferGetter foilBufferGetter) {
		RenderType armor = RenderType.solid();
		RenderType[] result = { glint };
		
		foilBufferGetter.get(renderType -> {
			if (renderType == armor) {
				return UNUSED_ARMOR_BUFFER;
			}
			
			if (renderType != RenderType.armorEntityGlint() && renderType != RenderType.entityGlintDirect()) {
				result[0] = renderType;
			}
			
			return UNUSED_GLINT_BUFFER;
		}, armor, true);
		
		return result[0];
	}
	
	private void renderTrim(PoseStack poseStack, MultiBufferSource multiBufferSource, int packedLight, SkinnedMesh model, Armature armature, Holder<ArmorMaterial> armorMaterial, ArmorTrim armorTrim, EquipmentSlot slot, OpenMatrix4f[] poses) {
		TextureAtlasSprite textureatlassprite = this.armorTrimAtlas.getSprite(innerModel(slot) ? armorTrim.innerTexture(armorMaterial) : armorTrim.outerTexture(armorMaterial));
		VertexConsumer vertexConsumer = textureatlassprite.wrap(multiBufferSource.getBuffer(EpicFightRenderTypes.getTriangulated(Sheets.armorTrimsSheet(armorTrim.pattern().value().decal()))));
		boolean[] visibility = model instanceof RebakedMesh rebaked ? rebaked.beginTrim() : null;
		
		try {
			model.drawPosed(poseStack, vertexConsumer, DrawingFunction.NEW_ENTITY, packedLight, 1.0F, 1.0F, 1.0F, 1.0F, OverlayTexture.NO_OVERLAY, armature, poses);
		} finally {
			if (model instanceof RebakedMesh rebaked) {
				rebaked.endTrim(visibility);
			}
		}
	}
	
	@Override
	public void renderLayer(T entitypatch, E livingentity, HumanoidArmorLayer<E, M, M> vanillaLayer, PoseStack poseStack, MultiBufferSource buffers, int packedLight, OpenMatrix4f[] poses, float bob, float yRot, float xRot, float partialTicks) {
		try {
			BodyDeformation.prepare(Meshes.BIPED.get());
			BodyDeformation.beginFrame(entitypatch.getArmature(), poses);
		} catch (Exception e) {
			BodyDeformation.endFrame();
		}
		
		for (EquipmentSlot slot : ARMOR_DRAW_ORDER) {
			boolean firstPersonChest = false;
			
			if (entitypatch.isFirstPerson() && this.firstPersonModel) {
				if (slot != EquipmentSlot.CHEST) {
					continue;
				}
				
				firstPersonChest = true;
			}
			
			if (slot == EquipmentSlot.HEAD && this.firstPersonModel) {
				continue;
			}
			
			ItemStack itemstack = livingentity.getItemBySlot(slot);
			
			Item item = itemstack.getItem();
			
			if (!(item instanceof ArmorItem armorItem) || slot != armorItem.getEquipmentSlot()) {
				continue;
			}
			
			ModelSnapshot snapshot = null;
			poseStack.pushPose();
			
			try {
				RenderedItemContext.set(BuiltInRegistries.ITEM.getKey(armorItem));
				M vanillaModel = vanillaLayer.getArmorModel(slot);
				MixinHumanoidArmorLayer armorLayer = (MixinHumanoidArmorLayer)vanillaLayer;
				armorLayer.epicfight$setPartVisibility(vanillaModel, slot);
				ModelSnapshot untouched = ModelSnapshot.ofArmor(livingentity, itemstack, slot, vanillaModel);
				
				if (itemstack.hasFoil()) {
					// Mods pick the glint color from the stack passed here
					armorLayer.epicfight$getArmorModelHook(livingentity, itemstack, slot, vanillaModel);
				}
				
				Model armorModel = ClientHooks.getArmorModel(livingentity, itemstack, slot, vanillaModel);
				
				if (untouched != null) {
					untouched.restore();
				}
				
				SkinnedMesh armorMesh = this.getArmorModel(vanillaLayer, vanillaModel, armorModel, livingentity, armorItem, itemstack, slot);
				
				if (armorMesh == null) {
					continue;
				}
				
				if (armorMesh instanceof RebakedMesh rebaked) {
					ArmorLook.follow(rebaked, livingentity, itemstack, slot, vanillaLayer, armorModel, partialTicks);
				}
				
				snapshot = ModelSnapshot.of(armorModel);
				driveSourceAnimation(armorModel, livingentity, vanillaLayer, itemstack, slot, bob, yRot, xRot, partialTicks);
				
				if (armorMesh instanceof RebakedMesh rebaked && armorModel instanceof HumanoidModel<?> animationSource) {
					rebaked.bindAnimationSource(animationSource);
				}
				
				armorMesh.initialize();
				
				if (firstPersonChest) {
					hideAllButArms(armorMesh);
				}
				
				if (armorMesh instanceof RebakedMesh rebaked && rebaked.hasRecordedPasses()) {
					renderRecordedPasses(poseStack, buffers, packedLight, rebaked, entitypatch.getArmature(), poses);
				} else {
					ResourceLocation overriddenTexture = EpicFightClientEventHooks.Render.ANIMATED_ARMOR_TEXTURE.post(new AnimatedArmorTextureEvent(livingentity, itemstack, slot, vanillaModel)).getResultLocation();
					ArmorMaterial armormaterial = armorItem.getMaterial().value();
					int[] tints = ArmorRebaker.armorTints(livingentity, itemstack, armorItem);
					
					for (int layerIdx = 0; layerIdx < tints.length; layerIdx++) {
						if (tints[layerIdx] == 0) {
							continue;
						}
						
						ArmorMaterial.Layer armormaterial$layer = armormaterial.layers().get(layerIdx);
						Vector4f color = ColorUtil.unpackToARGBF(tints[layerIdx]);
						ResourceLocation texture = overriddenTexture != null
								? overriddenTexture
								: ParseUtil.tryGetOr(() -> armorMesh.getRenderProperties().customTexturePath(), () -> ClientHooks.getArmorTexture(livingentity, itemstack, armormaterial$layer, innerModel(slot), slot));
						this.renderArmor(poseStack, buffers, packedLight, armorMesh, entitypatch.getArmature(), color.x, color.y, color.z, texture, poses);
					}
				}
				
				ArmorTrim armorTrim = itemstack.get(DataComponents.TRIM);
				
				if (armorTrim != null) {
					this.renderTrim(poseStack, buffers, packedLight, armorMesh, entitypatch.getArmature(), armorItem.getMaterial(), armorTrim, slot, poses);
				}
				
				if (itemstack.hasFoil()) {
					this.renderGlint(poseStack, buffers, packedLight, armorMesh, entitypatch.getArmature(), poses);
				}
			} catch (Exception e) {
				EpicFightMod.LOGGER.debug("{} in {} failed to draw: {}", BuiltInRegistries.ITEM.getKey(armorItem), slot, e.toString());
			} finally {
				RenderedItemContext.set(null);
				poseStack.popPose();
				
				if (snapshot != null) {
					snapshot.restore();
				}
			}
		}
		
		BodyDeformation.endFrame();
	}
	
	/// Draws a rebaked piece with the render types, colors and light its own renderer used.
	private static void renderRecordedPasses(PoseStack poseStack, MultiBufferSource buffers, int packedLight, RebakedMesh mesh, Armature armature, OpenMatrix4f[] poses) {
		for (RenderType pass : mesh.capturedPasses()) {
			boolean[] visibility = mesh.restrictToPass(pass);
			
			try {
				mesh.draw(poseStack, buffers, pass, packedLight, 1.0F, 1.0F, 1.0F, 1.0F, OverlayTexture.NO_OVERLAY, armature, poses);
			} finally {
				mesh.restoreVisibility(visibility);
			}
		}
		
		if (!mesh.hasUnrecordedParts()) {
			return;
		}
		
		boolean[] visibility = mesh.restrictToUnrecorded();
		
		try {
			for (RebakedMesh.Pass pass : mesh.extraPasses()) {
				mesh.draw(poseStack, buffers, pass.renderType(), pass.fullBright() ? LightTexture.FULL_BRIGHT : packedLight, pass.red(), pass.green(), pass.blue(), pass.alpha(),
					OverlayTexture.NO_OVERLAY, armature, poses);
			}
		} finally {
			mesh.restoreVisibility(visibility);
		}
	}
	
	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void driveSourceAnimation(Model armorModel, LivingEntity livingentity, RenderLayer<?, ?> vanillaLayer, ItemStack itemstack, EquipmentSlot slot,
			float bob, float yRot, float xRot, float partialTicks) {
		boolean shouldSit = livingentity.isPassenger() && livingentity.getVehicle() != null && livingentity.getVehicle().shouldRiderSit();
		float limbSwingAmount = 0.0F;
		float limbSwing = 0.0F;
		
		if (!shouldSit && livingentity.isAlive()) {
			limbSwingAmount = Math.min(1.0F, livingentity.walkAnimation.speed(partialTicks));
			limbSwing = livingentity.walkAnimation.position(partialTicks);
			
			if (livingentity.isBaby()) {
				limbSwing *= 3.0F;
			}
		}
		
		try {
			if (armorModel instanceof HumanoidModel humanoidModel) {
				HumanoidModel wearer = ArmorRebaker.parentModelOf(vanillaLayer);
				
				if (wearer != null) {
					wearer.copyPropertiesTo(humanoidModel);
				}
				
				humanoidModel.setupAnim(livingentity, limbSwing, limbSwingAmount, bob, yRot, xRot);
			}
			
			IClientItemExtensions.of(itemstack).setupModelAnimations(livingentity, itemstack, slot, armorModel, limbSwing, limbSwingAmount, partialTicks, bob, yRot, xRot);
		} catch (Exception e) {
			EpicFightMod.LOGGER.debug("Could not animate the model of {}: {}", itemstack.getItem(), e.toString());
		}
		
		if (armorModel instanceof HumanoidModel<?> humanoidModel) {
			for (ModelPart part : new ModelPart[] { humanoidModel.head, humanoidModel.hat, humanoidModel.body, humanoidModel.rightArm, humanoidModel.leftArm, humanoidModel.rightLeg, humanoidModel.leftLeg }) {
				part.loadPose(part.getInitialPose());
			}
		}
	}
	
	private static void hideAllButArms(SkinnedMesh mesh) {
		if (mesh instanceof RebakedMesh rebaked) {
			rebaked.showOnlyRegions(JointNames.Region.ARM_LEFT, JointNames.Region.ARM_RIGHT);
			
			return;
		}
		
		mesh.getAllParts().forEach(part -> part.setHidden(true));
		
		for (String name : new String[] { "leftArm", "rightArm" }) {
			if (mesh.hasPart(name)) {
				mesh.getPart(name).setHidden(false);
			}
		}
	}
	
	@Nullable
	private SkinnedMesh getArmorModel(HumanoidArmorLayer<E, M, M> originalRenderer, M originalModel, Model forgeHooksArmorModel, E entityliving, ArmorItem armorItem, ItemStack itemstack, EquipmentSlot slot) {
		ResourceLocation registryName = BuiltInRegistries.ITEM.getKey(armorItem);
		SkinnedMesh assigned = ASSIGNED_MODELS.get(registryName);
		
		if (assigned != null) {
			return assigned;
		}
		
		int shape = ArmorRebaker.shapeOf(forgeHooksArmorModel);
		int look = ArmorLook.of(entityliving, itemstack, slot, originalRenderer, forgeHooksArmorModel, shape);
		ArmorKey key = new ArmorKey(registryName, slot, ArmorRebaker.tintOf(entityliving, itemstack), TemplateRig.isSlim(entityliving), originalRenderer.getClass().getName(),
			shape, ArmorRebaker.sheetOf(entityliving, itemstack, slot), look);
		
		if (!RenderEngine.getInstance().shouldRenderVanillaModel()) {
			SkinnedMesh cached = ARMOR_MODELS.get(key);
			
			if (cached != null) {
				return cached;
			}
		}
		
		ResourceManager resourceManager = Minecraft.getInstance().getResourceManager();
		ResourceLocation handRigged = registryName.withPath(path -> "animmodels/armor/" + path + ".json");
		
		if (!NOT_HAND_RIGGED.contains(handRigged)) {
			if (resourceManager.getResource(handRigged).isPresent()) {
				try {
					return cacheModel(key, new JsonAssetLoader(resourceManager, handRigged).loadSkinnedMesh(SkinnedMesh::new));
				} catch (AssetLoadingException e) {
					EpicFightMod.LOGGER.warn("Could not load {}: {}", handRigged, e.toString());
				}
			}
			
			NOT_HAND_RIGGED.add(handRigged);
		}
		
		RebakedMesh rebaked = ArmorRebaker.bake(entityliving, itemstack, slot, originalModel, forgeHooksArmorModel, originalRenderer, look);
		
		if (rebaked != null) {
			ArmorRebaker.forgetUnused(ARMOR_MODELS.values());
			
			return cacheModel(key, rebaked);
		}
		
		if (originalRenderer.getClass() != HumanoidArmorLayer.class) {
			return null;
		}
		
		Fallback fallback = FALLBACK_MODELS.get(key);
		
		if (fallback == null) {
			SkinnedMesh defaultMesh = this.mesh.get().getHumanoidArmorModel(slot).get();
			SkinnedMesh baked = HumanoidModelBaker.bakeArmor(entityliving, itemstack, armorItem, slot, originalModel, forgeHooksArmorModel, originalRenderer.getParentModel(), this.mesh.get());
			fallback = new Fallback(baked == null ? defaultMesh : baked, baked == null || baked == defaultMesh);
			FALLBACK_MODELS.put(key, fallback);
		}
		
		return fallback.mesh();
	}
	
	private static SkinnedMesh cacheModel(ArmorKey key, SkinnedMesh mesh) {
		SkinnedMesh previous = ARMOR_MODELS.put(key, mesh);
		
		if (previous != null && previous != mesh) {
			previous.destroy();
		}
		
		return mesh;
	}
	
	/**
	 * Copy from {@link HumanoidArmorLayer#usesInnerModel}
	 */
	private static boolean innerModel(EquipmentSlot slot) {
		return slot == EquipmentSlot.LEGS;
	}
	
	/**
	 * Code copy from {@link HumanoidArmorLayer#getArmorResource(Entity, ItemStack, EquipmentSlot, String)} since it's not a static
	 */
	public static ResourceLocation getArmorResource(Entity entity, ItemStack itemstack, EquipmentSlot slot, @Nullable String type) {
		ArmorItem item = (ArmorItem) itemstack.getItem();
		String texture = item.getMaterial().getRegisteredName();
		String domain = "minecraft";
		int idx = texture.indexOf(':');
		
		if (idx != -1) {
			domain = texture.substring(0, idx);
			texture = texture.substring(idx + 1);
		}
		
		ResourceLocation rl = ResourceLocation.parse(String.format(java.util.Locale.ROOT, "%s:textures/models/armor/%s_layer_%d%s.png", domain, texture, (innerModel(slot) ? 2 : 1), type == null ? "" : String.format(java.util.Locale.ROOT, "_%s", type)));
		
		return rl;
	}
}
