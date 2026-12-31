package yesman.epicfight.api.client.model.rebake;

import java.util.Set;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.armortrim.ArmorTrim;
import net.minecraft.world.item.component.DyedItemColor;
import yesman.epicfight.platform.neoforged.client.ClientHooks;
import yesman.epicfight.platform.neoforged.client.extensions.common.IClientItemExtensions;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.client.renderer.EpicFightRenderTypes;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.main.EpicFightMod;

public final class ArmorRebaker {
	private ArmorRebaker() {
	}
	
	record CacheKey(ResourceLocation item, EquipmentSlot slot, int tint, boolean slim, String layer, int shape,
			String sheet, int look) {
	}

	/// The textures of every material layer, so a piece that swaps one of them is baked again.
	public static String sheetOf(LivingEntity entity, ItemStack stack, EquipmentSlot slot) {
		return armorTextures(entity, stack, slot).toString();
	}

	/// @return The texture of each material layer of an armor item, in the order they are drawn.
	public static List<ResourceLocation> armorTextures(LivingEntity entity, ItemStack stack, EquipmentSlot slot) {
		List<ResourceLocation> textures = Lists.newArrayList();

		if (stack.getItem() instanceof ArmorItem armorItem) {
			for (ArmorMaterial.Layer layer : armorItem.getMaterial().value().layers()) {
				try {
					textures.add(ClientHooks.getArmorTexture(entity, stack, layer, slot == EquipmentSlot.LEGS, slot));
				} catch (Exception e) {
					EpicFightMod.LOGGER.debug("Could not read an armor texture of {}: {}", stack.getItem(), e.toString());
				}
			}
		}

		return textures;
	}

	public static int shapeOf(@Nullable Model armorModel) {
		if (!(armorModel instanceof HumanoidModel<?> humanoid)) {
			return 0;
		}

		int shape = 1;

		for (net.minecraft.client.model.geom.ModelPart part : new net.minecraft.client.model.geom.ModelPart[] {
				humanoid.head, humanoid.hat, humanoid.body, humanoid.rightArm, humanoid.leftArm,
				humanoid.rightLeg, humanoid.leftLeg }) {
			shape = shape * 31 + shapeOfPart(part);
		}

		return shape;
	}

	private static int shapeOfPart(@Nullable net.minecraft.client.model.geom.ModelPart part) {
		if (part == null) {
			return 0;
		}

		int shape = 17;

		for (net.minecraft.client.model.geom.ModelPart.Cube cube : part.cubes) {
			for (net.minecraft.client.model.geom.ModelPart.Polygon polygon : cube.polygons) {
				if (polygon == null) {
					continue;
				}

				for (net.minecraft.client.model.geom.ModelPart.Vertex vertex : polygon.vertices) {
					shape = shape * 31 + Float.floatToIntBits(vertex.pos.x());
					shape = shape * 31 + Float.floatToIntBits(vertex.pos.y());
					shape = shape * 31 + Float.floatToIntBits(vertex.pos.z());
				}
			}
		}

		for (Map.Entry<String, net.minecraft.client.model.geom.ModelPart> child : part.children.entrySet()) {
			shape = shape * 31 + child.getKey().hashCode();
			shape = shape * 31 + shapeOfPart(child.getValue());
		}

		return shape;
	}

	private static String layerNameOf(@Nullable RenderLayer<?, ?> layer) {
		return layer == null ? "-" : layer.getClass().getName();
	}

	/// @return The dye on an item, or 0 when it has none.
	public static int tintOf(ItemStack stack) {
		DyedItemColor dye = stack.get(DataComponents.DYED_COLOR);

		return dye == null ? 0 : 0xFF000000 | dye.rgb();
	}

	/// @return A value that changes with the colors of the material layers of an armor item.
	public static int tintOf(LivingEntity entity, ItemStack stack) {
		int tint = tintOf(stack);

		if (stack.getItem() instanceof ArmorItem armorItem) {
			for (int color : armorTints(entity, stack, armorItem)) {
				tint = tint * 31 + color;
			}
		}

		return tint;
	}

	/// @return The color of each material layer of an armor item, 0 for a layer that isn't drawn.
	public static int[] armorTints(LivingEntity entity, ItemStack stack, ArmorItem armorItem) {
		List<ArmorMaterial.Layer> layers = armorItem.getMaterial().value().layers();
		IClientItemExtensions extensions = IClientItemExtensions.of(stack);
		int fallbackColor = extensions.getDefaultDyeColor(stack);
		int[] tints = new int[layers.size()];

		for (int i = 0; i < tints.length; i++) {
			tints[i] = extensions.getArmorLayerTintColor(stack, entity, layers.get(i), i, fallbackColor);
		}

		return tints;
	}
	
	private static final Map<CacheKey, RebakedMesh> CACHE = Maps.newHashMap();

	private static final int MANY_MODELS = 512;

	private static final long FORGET_AFTER_MS = 60000L;

	private static final int SETTLED_EMPTY = 4;

	private static final Map<CacheKey, Integer> EMPTY_CAPTURES = Maps.newHashMap();
	
	private static final Map<CacheKey, Attempt> FAILURES = Maps.newHashMap();

	private static final java.util.Set<CacheKey> NOT_DRAWN = com.google.common.collect.Sets.newHashSet();

	private record Attempt(int count, long lastTried) {
	}

	private static final int EAGER_ATTEMPTS = 6;

	private static final long RETRY_INTERVAL_MS = 750L;

	private static final long SLOW_RETRY_INTERVAL_MS = 4000L;

	private static long retryDelay(int attempts) {
		if (attempts < EAGER_ATTEMPTS) {
			return RETRY_INTERVAL_MS;
		}

		return SLOW_RETRY_INTERVAL_MS;
	}
	
	private static boolean capturing;
	private static boolean capturingGlint;

	@Nullable
	private static ArmorTrim capturingTrim;
	
	public static void exportModels(java.io.File resourcePackDirectory) throws java.io.IOException {
		java.io.File zipFile = new java.io.File(resourcePackDirectory, "epicfight_custom_armors.zip");

		try (java.util.zip.ZipOutputStream out = new java.util.zip.ZipOutputStream(new java.io.FileOutputStream(zipFile))) {
			com.google.gson.Gson gson = new com.google.gson.GsonBuilder().create();

			for (Map.Entry<CacheKey, RebakedMesh> entry : CACHE.entrySet()) {
				CacheKey baked = entry.getKey();
				String name = baked.item().getPath() + "_" + baked.slot().getName();
				out.putNextEntry(new java.util.zip.ZipEntry(String.format("assets/%s/animmodels/armor/%s.json",
					baked.item().getNamespace(), name)));
				out.write(gson.toJson(entry.getValue().toJsonObject()).getBytes());
				out.closeEntry();
			}

			com.google.gson.JsonObject pack = new com.google.gson.JsonObject();
			pack.addProperty("description", "epicfight_custom_armor_models");
			pack.addProperty("pack_format", net.minecraft.SharedConstants.getCurrentVersion()
				.getPackVersion(net.minecraft.server.packs.PackType.CLIENT_RESOURCES));

			com.google.gson.JsonObject root = new com.google.gson.JsonObject();
			root.add("pack", pack);
			out.putNextEntry(new java.util.zip.ZipEntry("pack.mcmeta"));
			out.write(new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(root).getBytes());
			out.closeEntry();
		}
	}

	public static void clear() {
		EMPTY_CAPTURES.clear();
		CACHE.values().forEach(SkinnedMesh::destroy);
		CACHE.clear();
		NOT_DRAWN.clear();
		FAILURES.clear();
		ArmorLook.clear();
		TemplateRig.invalidate();
	}

	/// Drops the meshes that were not drawn for a while, once there are many of them.
	public static void forgetUnused(java.util.Collection<SkinnedMesh> models) {
		if (CACHE.size() <= MANY_MODELS) {
			return;
		}

		long unusedSince = System.currentTimeMillis() - FORGET_AFTER_MS;
		models.removeIf(mesh -> mesh instanceof RebakedMesh rebaked && rebaked.lastDrawnAt() < unusedSince);
		CACHE.values().removeIf(mesh -> {
			if (mesh.lastDrawnAt() >= unusedSince) {
				return false;
			}

			mesh.destroy();

			return true;
		});
	}

	public static boolean hasGivenUp(LivingEntity entity, ItemStack stack, EquipmentSlot slot, RenderLayer<?, ?> vanillaLayer) {
		ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());

		if (id == null) {
			return true;
		}

		return false;
	}
	
	@Nullable
	public static RebakedMesh cached(LivingEntity entity, ItemStack stack, EquipmentSlot slot, RenderLayer<?, ?> vanillaLayer,
			@Nullable Model armorModel, int look) {
		ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
		
		return id == null ? null : CACHE.get(new CacheKey(id, slot, tintOf(entity, stack), TemplateRig.isSlim(entity),
			layerNameOf(vanillaLayer), shapeOf(armorModel), sheetOf(entity, stack, slot), look));
	}
	
	@Nullable
	public static RebakedMesh bake(LivingEntity entity, ItemStack stack, EquipmentSlot slot,
			HumanoidModel<?> defaultModel, Model armorModel, RenderLayer<?, ?> vanillaLayer, int look) {
		ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
		
		if (id == null) {
			return null;
		}
		
		CacheKey key = new CacheKey(id, slot, tintOf(entity, stack), TemplateRig.isSlim(entity), layerNameOf(vanillaLayer),
			shapeOf(armorModel), sheetOf(entity, stack, slot), look);

		if (NOT_DRAWN.contains(key)) {
			return null;
		}

		RebakedMesh existing = CACHE.get(key);
		
		if (existing != null) {
			return existing;
		}
		
		Attempt attempt = FAILURES.get(key);

		if (capturing || (attempt != null
				&& System.currentTimeMillis() - attempt.lastTried() < retryDelay(attempt.count()))) {
			return null;
		}
		
		try {
			capturing = true;
			RebakedMesh baked = bakeUncached(key, entity, stack, slot, defaultModel, armorModel, vanillaLayer);
			
			if (baked != null) {
				baked.setDirectGlint(asksForDirectGlint(vanillaLayer, entity, stack, slot, armorModel));
				CACHE.put(key, baked);
				FAILURES.remove(key);
				EMPTY_CAPTURES.remove(key);
			} else {
				noteFailure(key, id, slot, "produced no geometry");
			}
			
			return baked;
		} catch (Throwable t) {
			noteFailure(key, id, slot, t.toString());
			
			return null;
		} finally {
			capturing = false;
		}
	}

	/// True while a piece is being recorded, when its glint and trim have to stay out of the mesh.
	public static boolean isCapturing() {
		return capturing && RenderSystem.isOnRenderThread();
	}

	/// Whether the recorded piece should look enchanted, which is only the case while looking for its glint.
	public static boolean isCapturingGlint() {
		return capturingGlint;
	}

	/// See-through armor is drawn without a depth offset, and asks for the glint without it.
	private static boolean asksForDirectGlint(RenderLayer<?, ?> vanillaLayer, LivingEntity entity, ItemStack stack, EquipmentSlot slot, Model armorModel) {
		CapturingVertexConsumer.Buffers buffers = new CapturingVertexConsumer.Buffers(new RawMesh());

		try {
			capturingGlint = true;
			drawLayer(buffers, vanillaLayer, entity, stack, slot, armorModel, parentModelOf(vanillaLayer), false, null, 0.0F);
		} finally {
			capturingGlint = false;
		}

		return buffers.requestedTypes().stream().anyMatch(EpicFightRenderTypes::isDirectGlint);
	}

	/// Finds the pieces that keep their look on trimmed armor, since many mods only trim some of theirs or none.
	private static void markUntrimmed(RawMesh mesh, RawMesh captured, boolean perPiece, RenderLayer<?, ?> vanillaLayer, LivingEntity entity,
			ItemStack stack, EquipmentSlot slot, Model armorModel, @Nullable HumanoidModel<?> parent) {
		RawMesh trimmed;

		try {
			capturingTrim = anyTrim(entity);

			if (capturingTrim == null) {
				return;
			}

			trimmed = captureLayer(vanillaLayer, entity, stack, slot, armorModel, parent, false);
		} finally {
			capturingTrim = null;
		}

		Set<List<Float>> trimPoints = new java.util.HashSet<>();
		List<RawMesh.Group> pieces = Lists.newArrayList();

		for (RawMesh.Group group : trimmed.groups()) {
			if (Sheets.ARMOR_TRIMS_SHEET.equals(group.texture)) {
				forEachVertex(trimmed, group, v -> trimPoints.add(pointOf(trimmed, v)));
			} else {
				pieces.add(group);
			}
		}

		if (!perPiece) {
			mesh.groups().forEach(group -> group.untrimmed = trimPoints.isEmpty());

			return;
		}

		// Moving pieces may be elsewhere in the second draw, so they are paired by the order they are drawn in
		it.unimi.dsi.fastutil.ints.IntArrayList before = new it.unimi.dsi.fastutil.ints.IntArrayList();
		it.unimi.dsi.fastutil.ints.IntArrayList after = new it.unimi.dsi.fastutil.ints.IntArrayList();
		captured.groups().forEach(group -> forEachVertex(captured, group, before::add));
		pieces.forEach(group -> forEachVertex(trimmed, group, after::add));

		if (before.size() != after.size()) {
			return;
		}

		Set<List<Float>> plainPoints = new java.util.HashSet<>();

		for (int i = 0; i < before.size(); i++) {
			if (!trimPoints.contains(pointOf(trimmed, after.getInt(i)))) {
				plainPoints.add(pointOf(captured, before.getInt(i)));
			}
		}

		for (RawMesh.Group group : mesh.groups()) {
			forEachVertex(mesh, group, v -> group.untrimmed |= plainPoints.contains(pointOf(mesh, v)));
		}
	}

	private static void forEachVertex(RawMesh mesh, RawMesh.Group group, java.util.function.IntConsumer action) {
		for (int t = group.firstTriangle; t < group.firstTriangle + group.triangleCount; t++) {
			for (int corner = 0; corner < 3; corner++) {
				action.accept(mesh.triangleVertex(t, corner));
			}
		}
	}

	private static List<Float> pointOf(RawMesh mesh, int v) {
		return List.of(mesh.px(v), mesh.py(v), mesh.pz(v));
	}

	@Nullable
	private static ArmorTrim anyTrim(LivingEntity entity) {
		var material = entity.registryAccess().registryOrThrow(Registries.TRIM_MATERIAL).holders().findFirst();
		var pattern = entity.registryAccess().registryOrThrow(Registries.TRIM_PATTERN).holders().findFirst();

		return material.isPresent() && pattern.isPresent() ? new ArmorTrim(material.get(), pattern.get()) : null;
	}

	private static void noteFailure(CacheKey key, ResourceLocation id, EquipmentSlot slot, String reason) {
		Attempt previous = FAILURES.get(key);
		int count = (previous == null ? 0 : previous.count()) + 1;
		FAILURES.put(key, new Attempt(count, System.currentTimeMillis()));
	}
	
	@Nullable
	private static RebakedMesh bakeUncached(CacheKey key, LivingEntity entity, ItemStack stack, EquipmentSlot slot,
			HumanoidModel<?> defaultModel, Model armorModel, RenderLayer<?, ?> vanillaLayer) {
		int jointCount = Armatures.BIPED.get().getJointNumber();
		TemplateRig rig = TemplateRig.get(jointCount, key.slim());
		
		if (rig == null) {
			return null;
		}
		
		HumanoidModel<?> parent = parentModelOf(vanillaLayer);
		RawMesh captured = captureLayer(vanillaLayer, entity, stack, slot, armorModel, parent, false);

		List<LiveSource> liveSources = Lists.newArrayList();
		RawMesh partTree = null;

		if (armorModel instanceof HumanoidModel<?> humanoidModel) {
			partTree = MeshCapture.captureHumanoid(humanoidModel, liveSources, parent);
		}

		RawMesh again = captureLayer(vanillaLayer, entity, stack, slot, armorModel, parent, false);
		boolean steady = sameGeometry(captured, again);

		java.util.Set<String> moving = partsThatMove(armorModel, entity);

		RawMesh drawn = captured.isEmpty() ? null : captured;
		String provenance;
		RawMesh mesh;
		boolean watchedItDraw;
		RawMesh silenced = null;

		if (drawn == null) {
			if (vanillaLayer != null && vanillaLayer.getClass() != HumanoidArmorLayer.class) {
				NOT_DRAWN.add(key);

				return null;
			}

			if (partTree == null || armorModel == null || armorModel.getClass() != HumanoidModel.class) {
				if (EMPTY_CAPTURES.merge(key, 1, Integer::sum) >= SETTLED_EMPTY) {
					NOT_DRAWN.add(key);
				}

				return null;
			}

			mesh = partTree;
			provenance = "part tree";
			watchedItDraw = false;
		} else if (partTree == null) {
			mesh = drawn;
			provenance = "vertex capture";
			watchedItDraw = true;
		} else {
			silenced = captureLayer(vanillaLayer, entity, stack, slot, armorModel, parent, true);
			boolean treeDrawsIt = drawsTheTree(captured, silenced);

			if (treeDrawsIt) {
				if (silenced.isEmpty()) {
					partTree = withoutUndrawnParts(partTree, liveSources, captured.vertexCount(), vanillaLayer, entity, stack, slot, (HumanoidModel<?>)armorModel, parent);
				}

				mesh = partTree;
				provenance = "part tree";
				watchedItDraw = false;
			} else {
				mesh = drawn;
				provenance = "vertex capture";
				watchedItDraw = true;
				liveSources.clear();
			}
		}

		if (provenance.equals("vertex capture") && steady) {
			JointNames.Region[] regions = regionPerVertexByProbing(vanillaLayer, entity, stack, slot, armorModel, parent, mesh);

			if (regions != null) {
				mesh = regroupedByRegion(mesh, regions);
			}
		}

		mesh.repairNormals();
		
		java.util.Set<ResourceLocation> sheets = new java.util.LinkedHashSet<> ();
		sheets.addAll(armorTextures(entity, stack, slot));

		for (RawMesh.Group group : captured.groups()) {
			if (group.texture != null) {
				sheets.add(group.texture);
			}
		}

		sheets.remove(null);

		TextureCoverage coverage = TextureCoverage.of(sheets);
		LiveMotion motion;

		try {
			mesh = mesh.splitConnectedPieces();
			motion = LiveMotion.attach(mesh, captured);

			if (drawn != null) {
				markUntrimmed(mesh, captured, watchedItDraw, vanillaLayer, entity, stack, slot, armorModel, parent);
			}

			java.util.Set<String> congruent = PartSubstitution.congruentGroups(mesh, rig);
			RawMesh bodyShaped = mesh.selectGroups(congruent::contains);
			RawMesh remainder = mesh.selectGroups(name -> !congruent.contains(name));

			if (!bodyShaped.isEmpty()) {
				PartSubstitution.Result substituted = PartSubstitution.substitute(bodyShaped, rig, jointCount, coverage);

				if (substituted != null && remainder.isEmpty()) {
					RebakedMesh built = MeshAssembler.assemble(substituted.mesh(), substituted.weights(), provenance, null);
					built.setColoursObserved(watchedItDraw);
					built.setExtraPasses(passesOf(drawn));
					built.addLiveSources(liveSources);
					built.setLiveMotion(motion);
					bindToBody(built, substituted.mesh());

					return built;
				}

				if (substituted != null) {
					WeightSolver.Report rest = new WeightSolver.Report();
					WeightSolver.Refined solved = WeightSolver.solveRefined(remainder, rig, rest);

					if (solved != null) {
						separateLimbHalves(solved.mesh(), solved.weights(), rig, moving);
						holdSmallPiecesRigid(solved.mesh(), solved.weights(), jointCount, moving);
						RawMesh combined = RawMesh.concat(substituted.mesh(), solved.mesh());
						SkinWeights weights = concat(substituted.weights(), solved.weights(), jointCount);
						RebakedMesh built = MeshAssembler.assemble(combined, weights, provenance + " + body", null);
						built.setColoursObserved(watchedItDraw);
						built.setExtraPasses(passesOf(drawn));
						built.addLiveSources(liveSources);
						built.setLiveMotion(motion);
						bindToBody(built, combined);

						return built;
					}
				}
			}
		} finally {
			if (coverage != null) {
				coverage.close();
			}
		}

		WeightSolver.Report report = new WeightSolver.Report();
		WeightSolver.Refined refined = WeightSolver.solveRefined(mesh, rig, report);

		if (refined == null) {
			return null;
		}

		separateLimbHalves(refined.mesh(), refined.weights(), rig, moving);
		holdSmallPiecesRigid(refined.mesh(), refined.weights(), jointCount, moving);

		RebakedMesh result = MeshAssembler.assemble(refined.mesh(), refined.weights(), provenance, null);
		result.setColoursObserved(watchedItDraw);
		result.setExtraPasses(passesOf(drawn));
		result.addLiveSources(liveSources);
		result.setLiveMotion(motion);
		bindToBody(result, refined.mesh());

		return result;
	}

	@Nullable
	public static HumanoidModel<?> parentModelOf(RenderLayer<?, ?> vanillaLayer) {
		try {
			if (vanillaLayer instanceof yesman.epicfight.mixin.client.MixinRenderLayer accessor
					&& accessor.epicfight$getParentModel() instanceof HumanoidModel<?> humanoid) {
				return humanoid;
			}
		} catch (Throwable t) {
			EpicFightMod.LOGGER.debug("Could not read the layer's parent model: {}", t.toString());
		}

		if (!warnedAboutParent) {
			warnedAboutParent = true;
		}

		return null;
	}

	private static boolean warnedAboutParent;

	private static SkinWeights concat(SkinWeights first, SkinWeights second, int jointCount) {
		SkinWeights out = new SkinWeights(first.vertexCount + second.vertexCount);
		int at = 0;

		for (SkinWeights source : new SkinWeights[] { first, second }) {
			for (int v = 0; v < source.vertexCount; v++) {
				float[] dense = new float[jointCount];

				for (int i = 0; i < source.counts[v]; i++) {
					int slot = v * TemplateRig.MAX_INFLUENCES + i;

					if (source.jointIds[slot] < jointCount) {
						dense[source.jointIds[slot]] += source.weights[slot];
					}
				}

				out.store(at++, dense);
			}
		}

		return out;
	}

	private static final java.util.Set<String> ANCHORS = java.util.Set.of(
		"/head", "/hat", "/body", "/right_arm", "/left_arm", "/right_leg", "/left_leg");

	static java.util.Set<String> partsThatMove(Model armorModel, LivingEntity entity) {
		java.util.Set<String> moving = com.google.common.collect.Sets.newHashSet();

		if (!(armorModel instanceof HumanoidModel<?> humanoid)) {
			return moving;
		}

		ModelSnapshot before = ModelSnapshot.of(humanoid);

		try {
			Map<String, float[]> first = Maps.newHashMap();
			Map<String, float[]> second = Maps.newHashMap();

			poseAt(humanoid, entity, 0.0F, 0.0F, 0.0F);
			recordPoses(humanoid, first);
			poseAt(humanoid, entity, 37.3F, 7.3F, 0.9F);
			recordPoses(humanoid, second);

			for (Map.Entry<String, float[]> entry : first.entrySet()) {
				float[] later = second.get(entry.getKey());

				if (later == null || ANCHORS.contains(entry.getKey())) {
					continue;
				}

				for (int i = 0; i < entry.getValue().length; i++) {
					if (Math.abs(entry.getValue()[i] - later[i]) > 1.0E-4F) {
						moving.add(entry.getKey());

						break;
					}
				}
			}
		} catch (Throwable t) {
			EpicFightMod.LOGGER.debug("Could not determine which parts animate: {}", t.toString());
		} finally {
			if (before != null) {
				before.restore();
			}
		}

		return moving;
	}

	@SuppressWarnings("unchecked")
	private static void poseAt(HumanoidModel<?> model, LivingEntity entity, float ageInTicks, float limbSwing, float limbSwingAmount) {
		((HumanoidModel<LivingEntity>) model).setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, 0.0F, 0.0F);
	}

	private static void recordPoses(HumanoidModel<?> model, Map<String, float[]> into) {
		record Named(String name, net.minecraft.client.model.geom.ModelPart part) {
		}

		for (Named root : new Named[] {
				new Named("/head", model.head), new Named("/hat", model.hat), new Named("/body", model.body),
				new Named("/right_arm", model.rightArm), new Named("/left_arm", model.leftArm),
				new Named("/right_leg", model.rightLeg), new Named("/left_leg", model.leftLeg) }) {
			if (root.part() != null) {
				recordBranch(root.name(), root.part(), into);
			}
		}
	}

	private static void recordBranch(String path, net.minecraft.client.model.geom.ModelPart part, Map<String, float[]> into) {
		into.put(path, new float[] { part.x, part.y, part.z, part.xRot, part.yRot, part.zRot,
			part.xScale, part.yScale, part.zScale });

		for (Map.Entry<String, net.minecraft.client.model.geom.ModelPart> child : part.children.entrySet()) {
			recordBranch(path + "/" + child.getKey(), child.getValue(), into);
		}
	}

	private static final float CROSSING_SHARE = 0.25F;

	private static final float CONGRUENT = 1.0F / 64.0F;

	private static final float SEAM = 2.0F / 16.0F;

	private static final float STICKS_OUT_SHARE = 0.5F;

	private record Fold(float below, float above, int jointBelow, int jointAbove, float boundary) {
	}

	@Nullable
	private static Fold foldWithin(RawMesh mesh, SkinWeights weights, RawMesh.Group group, int jointCount) {
		int lowest = -1;
		int highest = -1;

		for (int t = group.firstTriangle; t < group.firstTriangle + group.triangleCount; t++) {
			for (int corner = 0; corner < 3; corner++) {
				int vertex = mesh.triangleVertex(t, corner);

				if (lowest < 0 || mesh.py(vertex) < mesh.py(lowest)) {
					lowest = vertex;
				}

				if (highest < 0 || mesh.py(vertex) > mesh.py(highest)) {
					highest = vertex;
				}
			}
		}

		if (lowest < 0) {
			return null;
		}

		int below = dominantJoint(weights, lowest, jointCount);
		int above = dominantJoint(weights, highest, jointCount);

		if (below < 0 || above < 0 || below == above) {
			return null;
		}

		float boundary = Float.NaN;

		for (int t = group.firstTriangle; t < group.firstTriangle + group.triangleCount; t++) {
			for (int corner = 0; corner < 3; corner++) {
				int vertex = mesh.triangleVertex(t, corner);

				if (dominantJoint(weights, vertex, jointCount) != below
						&& (Float.isNaN(boundary) || mesh.py(vertex) < boundary)) {
					boundary = mesh.py(vertex);
				}
			}
		}

		if (Float.isNaN(boundary)) {
			return null;
		}

		return new Fold(boundary - mesh.py(lowest), mesh.py(highest) - boundary, below, above, boundary);
	}

	private static int dominantJoint(SkinWeights weights, int vertex, int jointCount) {
		int dominant = -1;
		float strongest = 0.0F;
		int base = vertex * TemplateRig.MAX_INFLUENCES;

		for (int i = 0; i < weights.counts[vertex]; i++) {
			if (weights.jointIds[base + i] < jointCount && weights.weights[base + i] > strongest) {
				strongest = weights.weights[base + i];
				dominant = weights.jointIds[base + i];
			}
		}

		return dominant;
	}

	private static final float CREASE_BAND = 1.0F / 32.0F;

	private static void articulate(RawMesh mesh, SkinWeights weights, RawMesh.Group group, int jointCount, Fold fold) {
		int crease = JointNames.creaseJoint(fold.jointBelow(), fold.jointAbove());
		boolean gusseted = crease >= 0 && crease < jointCount;

		for (int t = group.firstTriangle; t < group.firstTriangle + group.triangleCount; t++) {
			for (int corner = 0; corner < 3; corner++) {
				int vertex = mesh.triangleVertex(t, corner);
				float fromCrease = (mesh.py(vertex) - fold.boundary()) / SEAM;
				float[] dense = new float[jointCount];

				if (gusseted) {
					float across = Math.max(-1.0F, Math.min(1.0F, (mesh.py(vertex) - fold.boundary()) / CREASE_BAND));

					if (across <= 0.0F) {
						dense[fold.jointBelow()] += -across;
						dense[crease] += 1.0F + across;
					} else {
						dense[crease] += 1.0F - across;
						dense[fold.jointAbove()] += across;
					}
				} else {
					float toAbove = Math.max(0.0F, Math.min(1.0F, 0.5F + 0.5F * fromCrease));

					dense[fold.jointAbove()] += toAbove;
					dense[fold.jointBelow()] += 1.0F - toAbove;
				}

				weights.store(vertex, dense);
			}
		}
	}

	private static void bindTo(RawMesh mesh, SkinWeights weights, RawMesh.Group group, int jointCount, int joint) {
		float[] dense = new float[jointCount];
		dense[joint] = 1.0F;

		for (int t = group.firstTriangle; t < group.firstTriangle + group.triangleCount; t++) {
			for (int corner = 0; corner < 3; corner++) {
				weights.store(mesh.triangleVertex(t, corner), dense);
			}
		}
	}

	/// Keeps everything above an elbow or knee from being pulled by the lower half of the limb, and the other way around.
	private static void separateLimbHalves(RawMesh mesh, SkinWeights weights, TemplateRig rig, java.util.Set<String> moving) {
		for (RawMesh.Group group : mesh.groups()) {
			JointNames.Region region = JointNames.regionOf(group.name);
			int upper = region.fallbackJoint;
			int lower = JointNames.lowerJointOf(region);
			Vec3f hinge = lower < 0 ? null : rig.restingPlaceOf(lower);

			if (hinge == null || group.isEmpty() || animates(group.name, moving)) {
				continue;
			}

			int crease = JointNames.creaseJoint(upper, lower);
			int side = sideOfLimb(mesh, group, hinge);

			for (int t = group.firstTriangle; t < group.firstTriangle + group.triangleCount; t++) {
				for (int corner = 0; corner < 3; corner++) {
					int vertex = mesh.triangleVertex(t, corner);
					float height = mesh.py(vertex) - hinge.y;

					if (side == 0 && Math.abs(height) <= SEAM) {
						continue;
					}

					int own = side > 0 || side == 0 && height > 0.0F ? upper : lower;

					if (isPulledBy(weights, vertex, own == upper ? lower : upper, crease)) {
						float[] dense = new float[rig.jointCount];
						dense[own] = 1.0F;
						weights.store(vertex, dense);
					}
				}
			}
		}
	}

	/// Returns 1 for a piece that belongs to the upper half of the limb, -1 for the lower half, and 0 for one that has to bend.
	private static int sideOfLimb(RawMesh mesh, RawMesh.Group group, Vec3f hinge) {
		float[] low = { Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE };
		float[] high = { -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE };
		float nearest = Float.MAX_VALUE;
		float farthest = 0.0F;
		float root = 0.0F;

		for (int t = group.firstTriangle; t < group.firstTriangle + group.triangleCount; t++) {
			for (int corner = 0; corner < 3; corner++) {
				int vertex = mesh.triangleVertex(t, corner);
				float[] point = { mesh.px(vertex), mesh.py(vertex), mesh.pz(vertex) };
				float away = (float) Math.hypot(point[0] - hinge.x, point[2] - hinge.z);

				for (int axis = 0; axis < 3; axis++) {
					low[axis] = Math.min(low[axis], point[axis]);
					high[axis] = Math.max(high[axis], point[axis]);
				}

				if (away < nearest) {
					nearest = away;
					root = point[1];
				}

				farthest = Math.max(farthest, away);
			}
		}

		float height = high[1] - low[1];

		if (hinge.y - low[1] < height * CROSSING_SHARE) {
			return 1;
		}

		if (high[1] - hinge.y < height * CROSSING_SHARE) {
			return -1;
		}

		boolean aroundLimb = low[0] <= hinge.x && high[0] >= hinge.x && low[2] <= hinge.z && high[2] >= hinge.z;

		if (aroundLimb || farthest - nearest < height * STICKS_OUT_SHARE) {
			return 0;
		}

		return root >= hinge.y ? 1 : -1;
	}

	private static boolean isPulledBy(SkinWeights weights, int vertex, int joint, int crease) {
		int base = vertex * TemplateRig.MAX_INFLUENCES;

		for (int i = base; i < base + weights.counts[vertex]; i++) {
			if ((weights.jointIds[i] == joint || weights.jointIds[i] == crease) && weights.weights[i] > 0.0F) {
				return true;
			}
		}

		return false;
	}

	static void holdSmallPiecesRigid(RawMesh mesh, SkinWeights weights, int jointCount) {
		holdSmallPiecesRigid(mesh, weights, jointCount, java.util.Set.of());
	}

	static void holdSmallPiecesRigid(RawMesh mesh, SkinWeights weights, int jointCount, java.util.Set<String> moving) {
		Map<JointNames.Region, Fold> creases = new java.util.EnumMap<> (JointNames.Region.class);
		Map<JointNames.Region, java.util.List<Fold>> folds = new java.util.EnumMap<> (JointNames.Region.class);

		for (RawMesh.Group group : mesh.groups()) {
			if (group.isEmpty() || animates(group.name, moving)) {
				continue;
			}

			Fold fold = foldWithin(mesh, weights, group, jointCount);

			if (fold != null) {
				folds.computeIfAbsent(JointNames.regionOf(group.name), region -> Lists.newArrayList()).add(fold);
			}
		}

		folds.forEach((region, found) -> {
			Map<Long, Integer> votes = Maps.newHashMap();

			for (Fold fold : found) {
				votes.merge((long) fold.jointBelow() << 32 | fold.jointAbove(), 1, Integer::sum);
			}

			long agreed = votes.entrySet().stream().max(Map.Entry.comparingByValue()).get().getKey();
			java.util.List<Float> boundaries = Lists.newArrayList();

			for (Fold fold : found) {
				if (((long) fold.jointBelow() << 32 | fold.jointAbove()) == agreed) {
					boundaries.add(fold.boundary());
				}
			}

			java.util.Collections.sort(boundaries);

			creases.put(region, new Fold(0.0F, 0.0F, (int) (agreed >> 32), (int) agreed,
				boundaries.get(boundaries.size() / 2)));
		});

		for (RawMesh.Group group : mesh.groups()) {
			if (group.isEmpty()) {
				continue;
			}

			float lowest = Float.MAX_VALUE;
			float highest = -Float.MAX_VALUE;

			for (int t = group.firstTriangle; t < group.firstTriangle + group.triangleCount; t++) {
				for (int corner = 0; corner < 3; corner++) {
					float y = mesh.py(mesh.triangleVertex(t, corner));
					lowest = Math.min(lowest, y);
					highest = Math.max(highest, y);
				}
			}

			if (!animates(group.name, moving)) {
				Fold limb = creases.get(JointNames.regionOf(group.name));

				if (limb != null && lowest < limb.boundary() - CONGRUENT && highest > limb.boundary() + CONGRUENT) {
					float below = limb.boundary() - lowest;
					float above = highest - limb.boundary();

					if (highest - lowest > RebakeConfig.BENDABLE_LENGTH
							&& Math.min(below, above) >= (below + above) * CROSSING_SHARE) {
						articulate(mesh, weights, group, jointCount,
							new Fold(below, above, limb.jointBelow(), limb.jointAbove(), limb.boundary()));

						continue;
					}

					bindTo(mesh, weights, group, jointCount,
						below >= above ? limb.jointBelow() : limb.jointAbove());

					continue;
				}

				Fold fold = foldWithin(mesh, weights, group, jointCount);

				if (fold != null) {
					if (highest - lowest > RebakeConfig.BENDABLE_LENGTH
							&& Math.min(fold.below(), fold.above()) >= (fold.below() + fold.above()) * CROSSING_SHARE) {
						articulate(mesh, weights, group, jointCount, fold);

						continue;
					}

					bindTo(mesh, weights, group, jointCount,
						fold.below() >= fold.above() ? fold.jointBelow() : fold.jointAbove());

					continue;
				}

				if (highest - lowest > RebakeConfig.BENDABLE_LENGTH) {
					continue;
				}
			}

			int top = -1;
			float highestPoint = -Float.MAX_VALUE;

			for (int t = group.firstTriangle; t < group.firstTriangle + group.triangleCount; t++) {
				for (int corner = 0; corner < 3; corner++) {
					int vertex = mesh.triangleVertex(t, corner);

					if (mesh.py(vertex) > highestPoint) {
						highestPoint = mesh.py(vertex);
						top = vertex;
					}
				}
			}

			if (top < 0) {
				continue;
			}

			int strongest = -1;
			float strongestWeight = 0.0F;
			int base = top * TemplateRig.MAX_INFLUENCES;

			for (int i = 0; i < weights.counts[top]; i++) {
				if (weights.jointIds[base + i] < jointCount && weights.weights[base + i] > strongestWeight) {
					strongestWeight = weights.weights[base + i];
					strongest = weights.jointIds[base + i];
				}
			}

			if (strongest < 0) {
				continue;
			}

			float[] dense = new float[jointCount];
			dense[strongest] = 1.0F;

			for (int t = group.firstTriangle; t < group.firstTriangle + group.triangleCount; t++) {
				for (int corner = 0; corner < 3; corner++) {
					weights.store(mesh.triangleVertex(t, corner), dense);
				}
			}
		}
	}

	private static boolean animates(String groupName, java.util.Set<String> moving) {
		for (String path : moving) {
			if (groupName.startsWith(path)) {
				return true;
			}
		}

		return false;
	}

	private static List<RebakedMesh.Pass> passesOf(@Nullable RawMesh captured) {
		List<RebakedMesh.Pass> passes = Lists.newArrayList();

		if (captured == null) {
			return passes;
		}

		for (RawMesh.Group group : captured.groups()) {
			if (group.renderType == null || group.isEmpty()
					|| passes.stream().anyMatch(pass -> pass.renderType() == group.renderType)) {
				continue;
			}

			int vertex = captured.triangleVertex(group.firstTriangle, 0);
			passes.add(new RebakedMesh.Pass(group.renderType, captured.red(vertex), captured.green(vertex), captured.blue(vertex),
				captured.alpha(vertex), captured.emissive(vertex) > 0.5F));
		}

		return passes;
	}
	private static void bindToBody(RebakedMesh result, RawMesh source) {
		SurfaceBinder.bind(result, source);
	}
	
	/// Records what the armor layer draws for one piece, at the bind pose.
	static RawMesh captureWorn(RenderLayer<?, ?> vanillaLayer, LivingEntity entity, ItemStack stack, EquipmentSlot slot, Model armorModel, float partialTicks) {
		boolean nested = capturing;

		try {
			capturing = true;

			RawMesh drawn = new RawMesh();
			drawLayer(new CapturingVertexConsumer.Buffers(drawn), vanillaLayer, entity, stack, slot, armorModel, parentModelOf(vanillaLayer), false, null, partialTicks);

			return drawn;
		} finally {
			capturing = nested;
		}
	}

	private static RawMesh captureLayer(RenderLayer<?, ?> vanillaLayer, LivingEntity entity, ItemStack stack,
			EquipmentSlot slot, Model armorModel, @Nullable HumanoidModel<?> parent, boolean muteTree) {
		return captureLayer(vanillaLayer, entity, stack, slot, armorModel, parent, muteTree, null);
	}

	private static RawMesh captureLayer(RenderLayer<?, ?> vanillaLayer, LivingEntity entity, ItemStack stack,
			EquipmentSlot slot, Model armorModel, @Nullable HumanoidModel<?> parent, boolean muteTree,
			@Nullable java.util.function.Consumer<HumanoidModel<?>> displace) {
		RawMesh out = new RawMesh();
		drawLayer(new CapturingVertexConsumer.Buffers(out), vanillaLayer, entity, stack, slot, armorModel, parent, muteTree, displace, 0.0F);

		return out;
	}

	private static void drawLayer(CapturingVertexConsumer.Buffers buffers, RenderLayer<?, ?> vanillaLayer, LivingEntity entity,
			ItemStack stack, EquipmentSlot slot, Model armorModel, @Nullable HumanoidModel<?> parent, boolean muteTree,
			@Nullable java.util.function.Consumer<HumanoidModel<?>> displace, float partialTicks) {
		SlotIsolation isolation = SlotIsolation.begin(entity, stack, slot);
		ArmorTrim trim = capturingTrim == null ? stack.remove(DataComponents.TRIM) : stack.set(DataComponents.TRIM, capturingTrim);
		ModelSnapshot armorBefore = ModelSnapshot.of(armorModel);
		ModelSnapshot parentBefore = parent == null ? null : ModelSnapshot.of(parent);

		if (parent != null) {
			ModelSnapshot.restToBindPose(parent);

			if (displace != null) {
				displace.accept(parent);
			}
		}

		if (muteTree && armorModel instanceof HumanoidModel<?> humanoid) {
			muteTree(humanoid);
		}

		try (OffscreenCapture.Scope scope = OffscreenCapture.begin(buffers)) {
			PoseStack poseStack = new PoseStack();

			VanillaPoseSync.pushPartSpace(poseStack);

			((RenderLayer<LivingEntity, ?>) vanillaLayer).render(poseStack, buffers, 0, entity, 0.0F, 0.0F, partialTicks, 0.0F, 0.0F, 0.0F);
		} catch (Throwable t) {
			EpicFightMod.LOGGER.warn("Failed to capture {} in {}: {}",
				BuiltInRegistries.ITEM.getKey(stack.getItem()), slot, t.toString());
		} finally {
			buffers.finish();
			isolation.end();

			stack.set(DataComponents.TRIM, trim);

			if (parentBefore != null) {
				parentBefore.restore();
			}

			if (muteTree && armorBefore != null) {
				armorBefore.restore();
			}
		}
	}

	private static final float PROBE_NUDGE = 8.0F;

	private static final float PROBE_MOVED = 0.1F;

	@Nullable
	private static JointNames.Region[] regionPerVertexByProbing(RenderLayer<?, ?> vanillaLayer, LivingEntity entity,
			ItemStack stack, EquipmentSlot slot, Model armorModel, @Nullable HumanoidModel<?> parent, RawMesh atRest) {
		if (parent == null || atRest.vertexCount() == 0) {
			return null;
		}

		record Probe(JointNames.Region region, java.util.function.Consumer<HumanoidModel<?>> displace) {
		}

		Probe[] probes = {
			new Probe(JointNames.Region.HEAD_REGION, model -> model.head.x += PROBE_NUDGE),
			new Probe(JointNames.Region.TORSO_REGION, model -> model.body.x += PROBE_NUDGE),
			new Probe(JointNames.Region.ARM_RIGHT, model -> model.rightArm.x += PROBE_NUDGE),
			new Probe(JointNames.Region.ARM_LEFT, model -> model.leftArm.x += PROBE_NUDGE),
			new Probe(JointNames.Region.LEG_RIGHT, model -> model.rightLeg.x += PROBE_NUDGE),
			new Probe(JointNames.Region.LEG_LEFT, model -> model.leftLeg.x += PROBE_NUDGE),
		};

		JointNames.Region[] regions = new JointNames.Region[atRest.vertexCount()];
		boolean anyMoved = false;

		for (Probe probe : probes) {
			RawMesh moved = captureLayer(vanillaLayer, entity, stack, slot, armorModel, parent, false, probe.displace());

			if (moved.vertexCount() != atRest.vertexCount()) {
				return null;
			}

			for (int v = 0; v < regions.length; v++) {
				if (regions[v] != null) {
					continue;
				}

				float dx = moved.px(v) - atRest.px(v);
				float dy = moved.py(v) - atRest.py(v);
				float dz = moved.pz(v) - atRest.pz(v);

				if (dx * dx + dy * dy + dz * dz > PROBE_MOVED * PROBE_MOVED) {
					regions[v] = probe.region();
					anyMoved = true;
				}
			}
		}

		return anyMoved ? regions : null;
	}

	private static RawMesh regroupedByRegion(RawMesh captured, JointNames.Region[] regions) {
		return captured.regrouped((groupName, a, b, c, d) -> {
			JointNames.Region region = regions[a];

			if (region == null || regions[b] != region || regions[c] != region) {
				region = majorityRegion(regions, a, b, c, d);
			}

			String segment = segmentFor(region);

			return segment == null ? groupName : "/" + segment + "/" + groupName;
		});
	}

	@Nullable
	private static JointNames.Region majorityRegion(JointNames.Region[] regions, int a, int b, int c, int d) {
		Map<JointNames.Region, Integer> tally = Maps.newLinkedHashMap();

		for (int vertex : new int[] { a, b, c, d }) {
			if (vertex >= 0 && vertex < regions.length && regions[vertex] != null) {
				tally.merge(regions[vertex], 1, Integer::sum);
			}
		}

		JointNames.Region best = null;
		int bestCount = 0;

		for (Map.Entry<JointNames.Region, Integer> entry : tally.entrySet()) {
			if (entry.getValue() > bestCount) {
				best = entry.getKey();
				bestCount = entry.getValue();
			}
		}

		return best;
	}

	@Nullable
	private static String segmentFor(@Nullable JointNames.Region region) {
		if (region == null) {
			return null;
		}

		return switch (region) {
			case HEAD_REGION -> "head";
			case TORSO_REGION -> "body";
			case ARM_RIGHT -> "right_arm";
			case ARM_LEFT -> "left_arm";
			case LEG_RIGHT -> "right_leg";
			case LEG_LEFT -> "left_leg";
			default -> null;
		};
	}

	static void muteTree(HumanoidModel<?> model) {
		for (net.minecraft.client.model.geom.ModelPart root : new net.minecraft.client.model.geom.ModelPart[] {
				model.head, model.hat, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg }) {
			muteBranch(root);
		}
	}

	private static void muteBranch(@Nullable net.minecraft.client.model.geom.ModelPart part) {
		if (part == null) {
			return;
		}

		part.skipDraw = true;

		for (net.minecraft.client.model.geom.ModelPart child : part.children.values()) {
			muteBranch(child);
		}
	}

	static boolean sameGeometry(RawMesh first, RawMesh second) {
		if (first.vertexCount() != second.vertexCount()) {
			return false;
		}

		for (int v = 0; v < first.vertexCount(); v++) {
			if (Math.abs(first.px(v) - second.px(v)) > 1.0E-4F
					|| Math.abs(first.py(v) - second.py(v)) > 1.0E-4F
					|| Math.abs(first.pz(v) - second.pz(v)) > 1.0E-4F) {
				return false;
			}
		}

		return true;
	}

	/// Leaves out the parts a model has but never draws, which are the ones that can be muted without a difference.
	private static RawMesh withoutUndrawnParts(RawMesh partTree, List<LiveSource> liveSources, int drawnVertices, RenderLayer<?, ?> vanillaLayer,
			LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> model, @Nullable HumanoidModel<?> parent) {
		List<net.minecraft.client.model.geom.ModelPart> undrawn = Lists.newArrayList();

		for (net.minecraft.client.model.geom.ModelPart part : new net.minecraft.client.model.geom.ModelPart[] {
				model.head, model.hat, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg }) {
			if (part == null || !part.visible || !VanillaPartCapture.hasGeometry(part)) {
				continue;
			}

			ModelSnapshot before = ModelSnapshot.of(model);

			try {
				muteBranch(part);

				if (captureLayer(vanillaLayer, entity, stack, slot, model, parent, false).vertexCount() == drawnVertices) {
					undrawn.add(part);
				}
			} finally {
				if (before != null) {
					before.restore();
				}
			}
		}

		if (undrawn.isEmpty()) {
			return partTree;
		}

		undrawn.forEach(part -> part.visible = false);

		try {
			List<LiveSource> drawnSources = Lists.newArrayList();
			RawMesh drawn = MeshCapture.captureHumanoid(model, drawnSources, parent);

			if (drawn == null) {
				return partTree;
			}

			liveSources.clear();
			liveSources.addAll(drawnSources);

			return drawn;
		} finally {
			undrawn.forEach(part -> part.visible = true);
		}
	}

	static boolean drawsTheTree(RawMesh captured, RawMesh withoutTree) {
		if (captured.vertexCount() == 0) {
			return true;
		}

		return withoutTree.vertexCount() * 10 < captured.vertexCount();
	}

	private static final class SlotIsolation {
		@Nullable
		private final List<ItemStack> slots;
		private final ItemStack[] saved = new ItemStack[4];
		
		private SlotIsolation(@Nullable List<ItemStack> slots) {
			this.slots = slots;
		}
		
		static SlotIsolation begin(LivingEntity entity, ItemStack keep, EquipmentSlot slot) {
			Iterable<ItemStack> armor = entity.getArmorSlots();
			
			if (!(armor instanceof List<?>)) {
				return new SlotIsolation(null);
			}
			
			@SuppressWarnings("unchecked")
			List<ItemStack> list = (List<ItemStack>) armor;
			
			if (list.size() < 4) {
				return new SlotIsolation(null);
			}
			
			SlotIsolation isolation = new SlotIsolation(list);
			
			for (int i = 0; i < 4; i++) {
				isolation.saved[i] = list.get(i);
				list.set(i, ItemStack.EMPTY);
			}
			
			if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
				list.set(slot.getIndex(), keep);
			}
			
			return isolation;
		}
		
		void end() {
			if (this.slots == null) {
				return;
			}
			
			for (int i = 0; i < 4; i++) {
				this.slots.set(i, this.saved[i]);
			}
		}
	}
}
