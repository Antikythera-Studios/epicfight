package yesman.epicfight.compat.simplytooltips;

import net.neoforged.bus.api.IEventBus;
import net.sweenus.simplytooltips.api.TooltipProviderRegistry;
import yesman.epicfight.compat.ICompatModule;

public class SimplyTooltipsModule implements ICompatModule {
    @Override
    public void onModEventBus(IEventBus eventBus) {

    }

    @Override
    public void onGameEventBus(IEventBus eventBus) {

    }

    @Override
    public void onModEventBusClient(IEventBus eventBus) {
        TooltipProviderRegistry.register(new EpicFightTooltipProvider(), 2);
    }

    @Override
    public void onGameEventBusClient(IEventBus eventBus) {

    }
}
