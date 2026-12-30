package yesman.epicfight.client.gui.widgets.common;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2fc;

public final class ModelPreviewRenderer extends PictureInPictureRenderer<ModelPreviewRenderer.State> {
    private static final double HALF_FIELD_OF_VIEW = Math.toRadians(25);

    @Override
    public Class<State> getRenderStateClass() {
        return State.class;
    }

    @Override
    protected String getTextureLabel() {
        return "epicfight model preview";
    }

    @Override
    protected float getTranslateY(int height, int guiScale) {
        return height * 0.5F;
    }

    @Override
    protected void renderToTexture(State state, PoseStack pose, SubmitNodeCollector collector) {
        Minecraft.getInstance().gameRenderer.lighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
        pose.translate(state.panX(), 1 - state.panY(), 0);
        pose.scale(1, -1, 1);
        pose.rotate(Axis.XP.rotationDegrees(state.pitch()));
        pose.rotate(Axis.YP.rotationDegrees(state.yaw()));
        state.geometry().accept(pose, collector);
    }

    public record State(int x0, int y0, int x1, int y1, Matrix3x2fc pose,
                        @Nullable ScreenRectangle scissorArea, double zoom, float pitch, float yaw,
                        float panX, float panY, BiConsumer<PoseStack, SubmitNodeCollector> geometry)
        implements PictureInPictureRenderState {
        @Override
        public float scale() {
            return (float) ((this.y1 - this.y0) / (2 * Math.tan(HALF_FIELD_OF_VIEW) * Math.max(0.5, -this.zoom)));
        }

        @Override
        public @Nullable ScreenRectangle bounds() {
            return PictureInPictureRenderState.getBounds(this.x0, this.y0, this.x1, this.y1, this.pose, this.scissorArea);
        }
    }
}
