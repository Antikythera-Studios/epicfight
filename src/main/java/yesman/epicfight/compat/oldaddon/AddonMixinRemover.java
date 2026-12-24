package yesman.epicfight.compat.oldaddon;

import net.neoforged.fml.loading.FMLEnvironment;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.mixin.transformer.ext.IExtension;
import org.spongepowered.asm.mixin.transformer.ext.ITargetClassContext;

import java.lang.reflect.Field;
import java.util.Collection;
import java.util.Set;

/// Takes the mixins of some addons off each class before they are applied. On a dedicated server these are also
/// all mixins of addons into client classes of Epic Fight, as they crash the server when something loads such a class.
class AddonMixinRemover implements IExtension {
	private static final String CLIENT_PACKAGE = "yesman/epicfight/client/";
	
	private final Set<String> configs;
	private final boolean isServer = !FMLEnvironment.dist.isClient();
	
	AddonMixinRemover(Set<String> configs) {
		this.configs = configs;
	}
	
	@Override
	public boolean checkActive(MixinEnvironment environment) {
		return true;
	}
	
	@Override
	@SuppressWarnings("unchecked")
	public void preApply(ITargetClassContext context) {
		try {
			Field mixins = context.getClass().getDeclaredField("mixins");
			mixins.setAccessible(true);
			boolean isUnusedClass = this.isServer && context.getClassNode().name.startsWith(CLIENT_PACKAGE);
			
			((Collection<IMixinInfo>)mixins.get(context)).removeIf(mixin -> {
				String config = mixin.getConfig().getName();
				return this.configs.contains(config) || isUnusedClass && !config.startsWith("epicfight.") && !config.startsWith("epicfight-");
			});
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Failed to turn off addon mixins of " + context.getClassNode().name, e);
		}
	}
	
	@Override
	public void postApply(ITargetClassContext context) {
	}
	
	@Override
	public void export(MixinEnvironment environment, String name, boolean force, ClassNode classNode) {
	}
}
