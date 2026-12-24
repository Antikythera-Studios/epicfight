package yesman.epicfight.api.client.neoevent;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.neoforged.bus.api.Event;
import yesman.epicfight.api.client.event.types.registry.RegisterAttributeIconEvent;
import net.neoforged.fml.event.IModBusEvent;
import yesman.epicfight.client.gui.screen.SkillBookScreen.TextureInfo;

/// Kept so addons made for older versions still work, new ones use [EpicFightClientEventHooks.Registry#ATTRIBUTE_ICON].
@Deprecated
public class AttributeIconRegisterEvent extends Event implements IModBusEvent {
	private final RegisterAttributeIconEvent event;
	
	public AttributeIconRegisterEvent(RegisterAttributeIconEvent event) {
		this.event = event;
	}
	
	public void registerAttribute(Holder<Attribute> attirubte, TextureInfo textureInfo) {
		this.event.registerAttribute(attirubte, textureInfo);
	}
}
