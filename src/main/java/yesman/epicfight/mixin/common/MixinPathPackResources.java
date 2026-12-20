package yesman.epicfight.mixin.common;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import net.minecraft.server.packs.PathPackResources;
import yesman.epicfight.api.data.reloader.ItemCapabilityReloadListener;
import yesman.epicfight.api.utils.ParseUtil;

@Mixin(value = PathPackResources.class)
public abstract class MixinPathPackResources {
	@ModifyArg(at = @At(value = "INVOKE", target = "Lnet/minecraft/resources/ResourceLocation;tryBuild(Ljava/lang/String;Ljava/lang/String;)Lnet/minecraft/resources/ResourceLocation;", remap = true), method = {"lambda$listPath$5", "m_247327_"}, index = 1, require = 0, remap = false)
	private static String epicfight$acceptCapitalLetters(String path) {
		return path.startsWith(ItemCapabilityReloadListener.DIRECTORY + "/") ? ParseUtil.toValidLocation(path) : path;
	}
}
