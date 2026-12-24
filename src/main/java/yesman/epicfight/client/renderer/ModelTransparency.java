package yesman.epicfight.client.renderer;

import java.util.function.DoubleSupplier;

/// Lets a camera mod fade the animated models being drawn, like it does with vanilla models.
public final class ModelTransparency {
	private static DoubleSupplier maxAlpha = () -> 1.0D;
	
	private ModelTransparency() {}
	
	/// @param supplier the highest alpha of the entity being drawn right now, 1.0 when it isn't fading
	public static void setMaxAlpha(DoubleSupplier supplier) {
		maxAlpha = supplier;
	}
	
	public static float limit(float alpha) {
		return (float)Math.min(alpha, maxAlpha.getAsDouble());
	}
	
	public static boolean isFading() {
		return maxAlpha.getAsDouble() < 1.0D;
	}
}
