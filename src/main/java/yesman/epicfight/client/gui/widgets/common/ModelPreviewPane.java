package yesman.epicfight.client.gui.widgets.common;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2f;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.client.model.Mesh;
import yesman.epicfight.api.client.model.SoftBodyTranslatable;
import yesman.epicfight.api.client.physics.cloth.ClothSimulatable;
import yesman.epicfight.api.client.physics.cloth.ClothSimulator;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.api.utils.math.Vec4f;
import yesman.epicfight.client.renderer.EpicFightRenderTypes;
import yesman.epicfight.mixin.client.GuiGraphicsExtractorAccessor;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public final class ModelPreviewPane {
    private static final Identifier WHITE = Identifier.fromNamespaceAndPath("epicfight", "textures/common/white.png");

    private ModelPreviewPane() {}

    public static void extract(GuiGraphicsExtractor graphics, ScreenRectangle area, @Nullable Vec4f background,
                               double zoom, float pitch, float yaw, float panX, float panY,
                               BiConsumer<PoseStack, SubmitNodeCollector> geometry) {
        if (area.width() <= 0 || area.height() <= 0) return;
        int color = background == null ? 0xFF282828 : ARGB.colorFromFloat(background.w, background.x, background.y, background.z);
        if (ARGB.alpha(color) > 0) graphics.fill(area.left(), area.top(), area.right(), area.bottom(), color);

        var state = new ModelPreviewRenderer.State(area.left(), area.top(), area.right(), area.bottom(),
            new Matrix3x2f(graphics.pose()), graphics.scissorStack.peek(), zoom, pitch, yaw, panX, panY, geometry);
        if (state.bounds() != null) {
            ((GuiGraphicsExtractorAccessor) graphics).epicfight$getGuiRenderState().addPicturesInPictureState(state);
        }
    }

    public static RenderType modelLayer(@Nullable Identifier texture) {
        return RenderTypes.entityCutout(texture == null ? WHITE : texture, false);
    }

    public static void submitUnposed(PoseStack pose, SubmitNodeCollector collector, Mesh mesh, RenderType layer,
                                    float r, float g, float b) {
        collector.submitCustomGeometry(pose, EpicFightRenderTypes.getTriangulated(layer), (frame, output) -> {
            PoseStack local = new PoseStack();
            local.last().set(frame);
            mesh.draw(local, output, Mesh.DrawingFunction.NEW_ENTITY, LightCoordsUtil.FULL_BRIGHT,
                r, g, b, 1, OverlayTexture.NO_OVERLAY);
        });
    }

    public static void submitItem(PoseStack pose, SubmitNodeCollector collector, Item item) {
        Minecraft minecraft = Minecraft.getInstance();
        var model = new ItemStackRenderState();
        minecraft.getItemModelResolver().updateForTopItem(model, new ItemStack(item),
            ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, minecraft.level, null, 0);
        model.submit(pose, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
    }

    public static <P extends LivingEntityPatch<?> & ClothSimulatable> void submitCloak(PoseStack pose,
            SubmitNodeCollector collector, @Nullable SoftBodyTranslatable mesh, @Nullable Identifier texture,
            Vec3f tint, @Nullable ClothSimulator simulator, @Nullable P owner, @Nullable Pose animationPose, float frameTime) {
        if (mesh == null || texture == null) return;
        var textures = Minecraft.getInstance().getTextureManager();
        if (textures.getTexture(texture) == textures.getTexture(MissingTextureAtlasSprite.getLocation())) return;

        var cloak = mesh.getOriginalMesh();
        cloak.initialize();
        RenderType layer = modelLayer(texture);
        if (animationPose != null && simulator != null && owner != null) {
            var simulation = simulator.getRunningObject(ClothSimulator.MODELPREVIEWER_CLOAK);
            if (simulation.isPresent()) {
                var cloth = simulation.get();
                var armature = owner.getArmature();
                armature.setPose(animationPose);
                OpenMatrix4f[] transforms = armature.getPoseMatrices();
                cloth.tick(owner, frame -> {
                    Vec3 origin = owner.getAccuratePartialLocation(frame);
                    return OpenMatrix4f.createTranslation((float) origin.x, (float) origin.y, (float) origin.z)
                        .rotateDeg(180 - owner.getAccurateYRot(frame), Vec3f.Y_AXIS);
                }, frameTime, armature, transforms);
                var unrotated = pose.last().copy();
                pose.pushPose();
                pose.rotate(Axis.YP.rotationDegrees(owner.getYRot() - 180));
                cloth.submitPosed(pose, unrotated, collector, layer, LightCoordsUtil.FULL_BRIGHT,
                    tint.x, tint.y, tint.z, 1, OverlayTexture.NO_OVERLAY, armature, transforms);
                pose.popPose();
                return;
            }
        }
        submitUnposed(pose, collector, cloak, layer, tint.x, tint.y, tint.z);
    }
}
