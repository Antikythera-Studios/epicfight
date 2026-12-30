package yesman.epicfight.api.utils;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import yesman.epicfight.api.client.model.Mesh;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.api.client.physics.cloth.ClothSimulator;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.physics.SimulationTypes;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.QuaternionUtils;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.client.events.engine.RenderEngine;
import yesman.epicfight.client.renderer.EpicFightRenderTypes;
import yesman.epicfight.client.renderer.patched.entity.PatchedEntityRenderer;
import yesman.epicfight.client.renderer.patched.layer.WearableItemLayer;
import yesman.epicfight.client.world.capabilites.entitypatch.player.AbstractClientPlayerPatch;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public class EntitySnapshot<T extends LivingEntityPatch<?>> {
    private static final EquipmentSlot[] ARMOR_SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    public static EntitySnapshot<LivingEntityPatch<?>> captureLivingEntity(LivingEntityPatch<?> patch) {
        return RenderEngine.getInstance().hasRendererFor(patch.getOriginal()) ? new EntitySnapshot<>(patch) : null;
    }

    public static PlayerSnapshot capturePlayer(AbstractClientPlayerPatch<?> patch) {
        return RenderEngine.getInstance().hasRendererFor(patch.getOriginal()) ? new PlayerSnapshot(patch) : null;
    }

    protected final Armature armature;
    protected final OpenMatrix4f[] poseMatrices;
    protected final OpenMatrix4f modelMatrix;
    protected final Vec3 position;
    protected final float yRot;
    protected final float heightHalf;
    private final List<RenderableFigure> figures;
    private final List<ItemLayer> items;

    @SuppressWarnings({"rawtypes", "unchecked"})
    public EntitySnapshot(T patch) {
        var entity = patch.getOriginal();
        var minecraft = Minecraft.getInstance();
        var engine = RenderEngine.getInstance();
        PatchedEntityRenderer renderer = engine.getEntityRenderer(entity);
        this.armature = patch.getArmature();
        var pose = patch.getAnimator().getPose(1.0F);
        renderer.setJointTransforms(patch, this.armature, pose, 1.0F);
        this.poseMatrices = this.armature.getPoseAsTransformMatrix(pose, false);
        this.modelMatrix = new OpenMatrix4f(patch.getModelMatrix(1.0F));
        this.position = entity.position();
        this.yRot = Mth.wrapDegrees(patch.getYRot());
        this.heightHalf = entity.getBbHeight() * 0.5F;

        List<RenderableFigure> figures = new ArrayList<>();
        var provider = renderer.getMeshProvider(patch);
        if (provider != null && provider.get() instanceof SkinnedMesh body
                && minecraft.getEntityRenderDispatcher().getRenderer(entity) instanceof LivingEntityRenderer vanilla) {
            var texture = vanilla.getTextureLocation((LivingEntityRenderState) vanilla.createRenderState(entity, 1.0F));
            if (texture != null) {
                figures.add(new RenderableFigure(body, texture));
            }
        }
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            var stack = entity.getItemBySlot(slot);
            var mesh = WearableItemLayer.getCachedModel(stack.getItem());
            if (mesh != null) {
                var texture = WearableItemLayer.getArmorResource(entity, stack, slot, null);
                if (texture != null) {
                    figures.add(new RenderableFigure(mesh, texture));
                }
            }
        }
        this.figures = List.copyOf(figures);

        ItemCapture capture = new ItemCapture();
        for (InteractionHand hand : InteractionHand.values()) {
            var stack = patch.getAdvancedHoldingItemStack(hand);
            if (!stack.isEmpty() && engine.getItemRenderer(stack).appearedInAfterimage()) {
                var arm = hand == InteractionHand.MAIN_HAND ? entity.getMainArm() : entity.getMainArm().getOpposite();
                var context = arm == HumanoidArm.RIGHT ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                    : ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
                var handPose = new PoseStack();
                MathUtils.mulStack(handPose, engine.getItemRenderer(stack).getCorrectionMatrix(patch, hand, this.poseMatrices));
                var itemState = new ItemStackRenderState();
                minecraft.getItemModelResolver().updateForLiving(itemState, stack, context, entity);
                itemState.submit(handPose, capture, 0, OverlayTexture.NO_OVERLAY, 0);
            }
        }
        this.items = List.copyOf(capture.items);
    }

    public void submit(PoseStack pose, OrderedSubmitNodeCollector collector, boolean white, int light,
                       float red, float green, float blue, float alpha) {
        this.submitActors(pose, collector, EpicFightRenderTypes::entityAfterimageStencil,
            Mesh.DrawingFunction.POSITION_TEX_WHITE, light, 1, 1, 1, 1);
        this.submitItems(pose, collector, EpicFightRenderTypes::itemAfterimageStencil,
            Mesh.DrawingFunction.POSITION_TEX_WHITE, light, 1);

        Function<Identifier, RenderType> actorLayer = white ? unused -> EpicFightRenderTypes.entityAfterimageWhite()
            : EpicFightRenderTypes::entityAfterimageTranslucent;
        Function<Identifier, RenderType> itemLayer = white ? unused -> EpicFightRenderTypes.itemAfterimageWhite()
            : EpicFightRenderTypes::itemAfterimageTranslucent;
        var drawing = white ? Mesh.DrawingFunction.POSITION_TEX_COLOR_LIGHTMAP : Mesh.DrawingFunction.NEW_ENTITY;
        this.submitActors(pose, collector, actorLayer, drawing, light, red, green, blue, alpha);
        this.submitItems(pose, collector, itemLayer, drawing, light, alpha);
    }

    protected void submitActors(PoseStack pose, OrderedSubmitNodeCollector collector, Function<Identifier, RenderType> layers,
                                Mesh.DrawingFunction draw, int light, float red, float green, float blue, float alpha) {
        for (RenderableFigure figure : this.figures) {
            figure.mesh().initialize();
            figure.mesh().submit(pose, collector, layers.apply(figure.texture()), draw, light, red, green, blue, alpha,
                OverlayTexture.NO_OVERLAY, this.armature, this.poseMatrices);
        }
    }

    private void submitItems(PoseStack pose, OrderedSubmitNodeCollector collector, Function<Identifier, RenderType> layers,
                             Mesh.DrawingFunction draw, int packedLight, float alpha) {
        for (ItemLayer item : this.items) {
            pose.pushPose();
            pose.mulPose(item.transform());
            collector.submitCustomGeometry(pose, layers.apply(item.atlas()), (frame, output) -> {
                for (var quad : item.quads()) {
                    int index = quad.materialInfo().tintIndex();
                    int tint = index >= 0 && index < item.tints().length ? item.tints()[index] : -1;
                    draw.putBulkData(frame, quad, output, ARGB.redFloat(tint), ARGB.greenFloat(tint),
                        ARGB.blueFloat(tint), alpha, packedLight, OverlayTexture.NO_OVERLAY);
                }
            });
            pose.popPose();
        }
    }

    public OpenMatrix4f[] poseMatrices() { return this.poseMatrices; }
    public OpenMatrix4f getModelMatrix() { return this.modelMatrix; }
    public float getYRot() { return this.yRot; }
    public float getHeightHalf() { return this.heightHalf; }
    public Vec3 getPosition() { return this.position; }

    private record RenderableFigure(SkinnedMesh mesh, Identifier texture) {}
    private record ItemLayer(Matrix4f transform, Identifier atlas, List<BakedQuad> quads, int[] tints) {}

    private static final class ItemCapture extends SubmitNodeStorage {
        private final List<ItemLayer> items = new ArrayList<>();

        @Override
        public void submitItem(PoseStack pose, ItemDisplayContext context, int light, int overlay, int outlineColor,
                               int[] tints, ItemQuads quads, ItemStackRenderState.FoilType foil) {
            if (quads.isEmpty()) {
                return;
            }
            Map<Identifier, List<BakedQuad>> byAtlas = new LinkedHashMap<>();
            for (var quad : quads.all()) {
                byAtlas.computeIfAbsent(quad.materialInfo().sprite().atlasLocation(), ignored -> new ArrayList<>()).add(quad);
            }
            var transform = new Matrix4f(pose.last().pose());
            int[] colors = tints.clone();
            byAtlas.forEach((atlas, faces) -> this.items.add(new ItemLayer(transform, atlas, List.copyOf(faces), colors)));
        }
    }

    public static class PlayerSnapshot extends EntitySnapshot<AbstractClientPlayerPatch<?>> {
        private final Matrix4f capeLocalMatrix;
        private final OpenMatrix4f[] capePose;
        private final float playerScale;
        private final boolean chestArmor;
        private ClothSimulator.ClothObject cape;
        private Identifier capeTexture;

        @SuppressWarnings({"unchecked", "rawtypes"})
        public PlayerSnapshot(AbstractClientPlayerPatch<?> patch) {
            super(patch);
            var player = patch.getOriginal();
            PatchedEntityRenderer renderer = RenderEngine.getInstance().getEntityRenderer(player);
            var capeTransform = new PoseStack();
            renderer.mulPoseStack(capeTransform, this.armature, player, patch, 1.0F);
            this.capeLocalMatrix = new Matrix4f(capeTransform.last().pose()).invert();
            var currentPose = this.armature.getPoseMatrices();
            this.capePose = new OpenMatrix4f[currentPose.length];
            for (int index = 0; index < currentPose.length; index++) {
                this.capePose[index] = new OpenMatrix4f(currentPose[index]);
            }
            this.playerScale = patch.getScale();
            this.chestArmor = player.hasItemInSlot(EquipmentSlot.CHEST);

            var asset = player.getSkin().cape();
            if (asset != null && player.isModelPartShown(PlayerModelPart.CAPE)) {
                patch.getSimulator(SimulationTypes.CLOTH).flatMap(sim -> sim.getRunningObject(ClothSimulator.PLAYER_CLOAK))
                    .ifPresent(cloth -> {
                        var snapshot = cloth.captureMyself();
                        snapshot.tick(patch, partialTick -> {
                            Vec3 pos = player.getPosition(partialTick);
                            float yaw = Mth.rotLerp(partialTick, patch.getYRotO(), patch.getYRot());
                            return OpenMatrix4f.createTranslation((float)pos.x, (float)pos.y, (float)pos.z)
                                .rotateDeg(180.0F - yaw, Vec3f.Y_AXIS);
                        }, 1.0F, this.armature, this.capePose);
                        this.cape = snapshot;
                        this.capeTexture = asset.texturePath();
                    });
            }
        }

        @Override
        protected void submitActors(PoseStack pose, OrderedSubmitNodeCollector collector, Function<Identifier, RenderType> layers,
                                    Mesh.DrawingFunction draw, int light, float red, float green, float blue, float alpha) {
            super.submitActors(pose, collector, layers, draw, light, red, green, blue, alpha);
            if (this.cape == null) {
                return;
            }
            pose.pushPose();
            pose.scale(this.playerScale, this.playerScale, this.playerScale);
            if (this.chestArmor) {
                var chest = this.capePose[Armatures.BIPED.get().chest.getId()];
                pose.translate(chest.m30, chest.m31, chest.m32);
                pose.scale(1.17F, 1.17F, 1.17F);
                pose.translate(-chest.m30, -chest.m31, -chest.m32);
            }
            this.cape.scaleFromPose(pose, this.capePose);
            pose.mulPose(this.capeLocalMatrix);
            pose.translate(-this.capeLocalMatrix.m30() - this.position.x, -this.capeLocalMatrix.m31() - this.position.y,
                -this.capeLocalMatrix.m32() - this.position.z);
            pose.last().normal().rotate(QuaternionUtils.YP.rotationDegrees(this.yRot));
            var layer = EpicFightRenderTypes.getTriangulated(layers.apply(this.capeTexture));
            collector.submitCustomGeometry(pose, layer, (frame, output) -> {
                var framePose = new PoseStack();
                framePose.last().set(frame);
                this.cape.drawPosed(framePose, output, draw, light, red, green, blue, alpha, OverlayTexture.NO_OVERLAY,
                    this.armature, this.capePose);
            });
            pose.popPose();
        }
    }
}
