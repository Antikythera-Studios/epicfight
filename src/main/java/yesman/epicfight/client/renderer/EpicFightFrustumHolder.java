package yesman.epicfight.client.renderer;

import net.minecraft.client.renderer.culling.Frustum;

/// Stores the latest level frustum for lock-on targeting between frames.
public final class EpicFightFrustumHolder {
    private static volatile Frustum currentFrustum;

    public static void set(Frustum frustum) {
        currentFrustum = frustum == null ? null : new Frustum(frustum);
    }

    public static Frustum get() {
        return currentFrustum;
    }

    private EpicFightFrustumHolder() {}
}
