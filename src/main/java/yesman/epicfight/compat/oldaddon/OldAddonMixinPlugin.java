package yesman.epicfight.compat.oldaddon;

import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.fml.loading.moddiscovery.ModFileInfo;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;
import org.spongepowered.asm.mixin.transformer.ext.Extensions;
import yesman.epicfight.compat.ModMixinPlugin;

import java.nio.file.Files;
import java.util.HashSet;
import java.util.Set;

/// Turns off the mixins of addons that stopped the game from starting.
public class OldAddonMixinPlugin extends ModMixinPlugin {
	/// Everything this addon did is part of Epic Fight now, its mixins no longer fit and its bindings would press every key twice.
	private static final String CONTROLIFY_ADDON = "epicfight_controlify";
	
	/// The class used by the mixins of the Weaver's Paradise addon, gone since Weaver's Paradise 1.7.0.
	private static final String WEAVERS_PARADISE_CLASS = "xox/labvorty/weaversparadise/items/armor/ModelReplacer.class";
	
	@Override
	public @NotNull String getModId() {
		return CONTROLIFY_ADDON;
	}
	
	@Override
	public void onLoad(String mixinPackage) {
		Set<String> removedConfigs = new HashSet<> ();
		
		if (LoadingModList.get().getModFileById(CONTROLIFY_ADDON) != null) {
			removedConfigs.add("epicfight_controlify.mixins.json");
		}
		
		ModFileInfo weaversParadise = LoadingModList.get().getModFileById("weaversparadise");
		
		if (weaversParadise != null && !Files.exists(weaversParadise.getFile().findResource(WEAVERS_PARADISE_CLASS))) {
			removedConfigs.add("weaversparadise_epicfight_compat.mixins.json");
		}
		
		if (!removedConfigs.isEmpty() || !FMLEnvironment.dist.isClient()) {
			MixinEnvironment environment = MixinEnvironment.getCurrentEnvironment();
			Extensions extensions = (Extensions)((IMixinTransformer)environment.getActiveTransformer()).getExtensions();
			extensions.add(new AddonMixinRemover(removedConfigs));
			extensions.select(environment);
		}
	}
}
