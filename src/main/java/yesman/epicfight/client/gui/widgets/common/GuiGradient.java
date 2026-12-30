package yesman.epicfight.client.gui.widgets.common;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Rotates the native gradient so it runs from left to right. */
public final class GuiGradient {
    private GuiGradient() {}

    public static void horizontal(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom,
                                  int leftColor, int rightColor) {
        if (left >= right || top >= bottom) return;
        var pose = graphics.pose();
        pose.pushMatrix();
        try {
            pose.translate(left, bottom);
            pose.rotate((float) (-Math.PI / 2));
            graphics.fillGradient(0, 0, bottom - top, right - left, leftColor, rightColor);
        } finally {
            pose.popMatrix();
        }
    }

    public static void diamond(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, int color) {
        if (left >= right || top >= bottom) return;
        float unit = (float) (0.5 / Math.sqrt(2));
        var pose = graphics.pose();
        pose.pushMatrix();
        try {
            pose.translate((left + right) * 0.5F, (top + bottom) * 0.5F);
            pose.scale((right - left) * unit, (bottom - top) * unit);
            pose.rotate((float) (Math.PI / 4));
            graphics.fill(-1, -1, 1, 1, color);
        } finally {
            pose.popMatrix();
        }
    }
}
