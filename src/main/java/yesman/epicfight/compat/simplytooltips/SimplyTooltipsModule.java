package yesman.epicfight.compat.simplytooltips;


import net.sweenus.simplytooltips.api.TooltipProviderRegistry;
import net.sweenus.simplytooltips.client.render.ItemThemeRegistry;
import yesman.epicfight.client.events.engine.RenderEngine;
import yesman.epicfight.compat.ICompatModule;

public class SimplyTooltipsModule implements ICompatModule {
    @Override
	public void onInitialize() {

    }

    @Override
	public void onInitializeServer() {

    }

    @Override
	public void onInitializeClient() {
		TooltipProviderRegistry.register(new EpicFightTooltipProvider(), 2);
		RenderEngine.getInstance().setExternalSkillTooltip(stack ->
			!stack.isEmpty() && ItemThemeRegistry.hasThemeForStack(stack));
    }

    @Override
	public void onInitializeClientServer() {

    }
}
