package yesman.epicfight.events;

import java.io.File;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.ArrowLooseEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;
import yesman.epicfight.main.EpicFightMod;
import yesman.epicfight.network.EpicFightNetworkManager;
import yesman.epicfight.network.common.AnimatorControlPacket;
import yesman.epicfight.network.server.SPAbsorption;
import yesman.epicfight.network.server.SPAnimatorControl;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.EntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.entity.eventlistener.ItemUseEndEvent;
import yesman.epicfight.world.entity.eventlistener.PlayerEventListener.EventType;
import yesman.epicfight.world.entity.eventlistener.RightClickItemEvent;
import yesman.epicfight.world.gamerule.EpicFightGameRules;

@Mod.EventBusSubscriber(modid = EpicFightMod.MODID)
public class PlayerEvents {
	@SubscribeEvent
	public static void arrowLoose(ArrowLooseEvent event) {
		onLooseArrow(event.getEntity());
	}
	
	/// Plays the shot animation for the player and everyone who sees them.
	public static void onLooseArrow(Player player) {
		EpicFightCapabilities.getUnparameterizedEntityPatch(player, PlayerPatch.class).ifPresent(playerpatch -> {
			if (playerpatch.isLogicalClient()) {
				playerpatch.getAnimator().playShootingAnimation();
			} else {
				EpicFightNetworkManager.sendToAllPlayerTrackingThisEntity(new SPAnimatorControl(AnimatorControlPacket.Action.SHOT, -1, player.getId(), 0.0F, false), player);
			}
		});
	}
	
	@SubscribeEvent
	public static void startTrackingEvent(PlayerEvent.StartTracking event) {
		// Sync absorption attribute
		if (event.getTarget() instanceof LivingEntity livingEntity) {
			if (livingEntity.getAbsorptionAmount() > 0.0F) {
				EpicFightNetworkManager.sendToPlayer(new SPAbsorption(event.getTarget().getId(), livingEntity.getAbsorptionAmount()), (ServerPlayer)event.getEntity());
			}
		}
		
		EpicFightCapabilities.getUnparameterizedEntityPatch(event.getTarget(), EntityPatch.class).ifPresent(entitypatch -> {
			entitypatch.onStartTracking((ServerPlayer)event.getEntity());
		});
	}
	
	@SubscribeEvent
	public static void stopTrackingEvent(PlayerEvent.StopTracking event) {
		EpicFightCapabilities.getUnparameterizedEntityPatch(event.getTarget(), EntityPatch.class).ifPresent(entitypatch -> {
			entitypatch.onStopTracking((ServerPlayer)event.getEntity());
		});
	}
	
	@SubscribeEvent
	public static void playerLoadEvent(PlayerEvent.LoadFromFile event) {
		EpicFightCapabilities.getUnparameterizedEntityPatch(event.getEntity(), ServerPlayerPatch.class).ifPresent(playerpatch -> {
			File file = new File(event.getPlayerDirectory(), event.getPlayerUUID() + ".dat");
			
			if (!file.exists()) {
				int initialMode = Math.min(EpicFightGameRules.INITIAL_PLAYER_MODE.getRuleValue(event.getEntity().level()), PlayerPatch.PlayerMode.values().length - 1);
				playerpatch.toMode(PlayerPatch.PlayerMode.values()[initialMode], true);
			}
		});
	}
	
	@SubscribeEvent
	public static void cloneEvent(PlayerEvent.Clone event) {
		event.getOriginal().reviveCaps();
		
		EpicFightCapabilities.getUnparameterizedEntityPatch(event.getOriginal(), ServerPlayerPatch.class).ifPresent(oldCap -> {
			EpicFightCapabilities.getPlayerPatchAsOptional(event.getEntity()).ifPresent(newCap -> {
				if ((!event.isWasDeath() || EpicFightGameRules.KEEP_SKILLS.getRuleValue(event.getOriginal().level()))) {
					newCap.copySkillsFrom(oldCap, event.isWasDeath());
				}
				
				newCap.toMode(oldCap.getPlayerMode(), false);
			});
		});
		
		event.getOriginal().invalidateCaps();
	}
	
	@SubscribeEvent
	public static void changeDimensionEvent(PlayerEvent.PlayerChangedDimensionEvent event) {
		EpicFightCapabilities.getUnparameterizedEntityPatch(event.getEntity(), ServerPlayerPatch.class).ifPresent(playerpatch -> {
			playerpatch.getAnimator().resetLivingAnimations();
			playerpatch.modifyLivingMotionByCurrentItem(true);
			
			EpicFightNetworkManager.PayloadBundleBuilder packetBundleBuilder = EpicFightNetworkManager.PayloadBundleBuilder.create();
			
			playerpatch.getSkillCapability().listSkillContainers().filter(SkillContainer::hasSkill).forEach(skillContainer -> {
				skillContainer.getSkill().onTracked(skillContainer, packetBundleBuilder);
			});
			
			packetBundleBuilder.send((start, others) -> {
				EpicFightNetworkManager.sendToPlayer(start, playerpatch.getOriginal(), others);
			});
		});
	}
	
	@SubscribeEvent
	public static void rightClickItemServerEvent(RightClickItem event) {
		/**
		 * Client item use event is fired in {@link ClientEvents#rightClickItemClient}
		 */
		if (event.getSide() == LogicalSide.CLIENT) {
			return;
		}
		
		EpicFightCapabilities.getUnparameterizedEntityPatch(event.getEntity(), ServerPlayerPatch.class).ifPresent(playerpatch -> {
			ItemStack itemstack = playerpatch.getHoldingItemStack(InteractionHand.OFF_HAND);
			
			if (!playerpatch.getEntityState().canUseItem()) {
				event.setCanceled(true);
			} else if (itemstack.getUseAnimation() == UseAnim.NONE || !playerpatch.getHoldingItemCapability(InteractionHand.MAIN_HAND).canUseOffhand(playerpatch)) {
				boolean canceled = playerpatch.getEventListener().triggerEvents(EventType.SERVER_ITEM_USE_EVENT, new RightClickItemEvent<>(playerpatch));
				
				if (playerpatch.getEntityState().movementLocked()) {
					canceled = true;
				}
				
				event.setCanceled(canceled);
			}
		});
	}
	
	@SubscribeEvent
	public static void itemUseStartEvent(LivingEntityUseItemEvent.Start event) {
		EpicFightCapabilities.getPlayerPatchAsOptional(event.getEntity()).ifPresent(playerpatch -> {
			InteractionHand hand = playerpatch.getHoldingItemStack(InteractionHand.MAIN_HAND).equals(event.getItem()) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
			CapabilityItem itemCap = playerpatch.getHoldingItemCapability(hand);
			
			if (!playerpatch.getEntityState().canUseItem()) {
				event.setCanceled(true);
			} else if (event.getItem() == playerpatch.getHoldingItemStack(InteractionHand.OFF_HAND) && !playerpatch.getHoldingItemCapability(InteractionHand.MAIN_HAND).canUseOffhand(playerpatch)) {
				event.setCanceled(true);
			}
			
			if (itemCap.getUseAnimation(playerpatch) == UseAnim.BLOCK && event.getItem().getUseDuration() <= 0) {
				event.setDuration(Integer.MAX_VALUE);
			}
		});
	}
	
	@SubscribeEvent
	public static void itemUseStopEvent(LivingEntityUseItemEvent.Stop event) {
		EpicFightCapabilities.getUnparameterizedEntityPatch(event.getEntity(), ServerPlayerPatch.class).ifPresent(playerpatch -> {
			boolean canceled = playerpatch.getEventListener().triggerEvents(EventType.SERVER_ITEM_STOP_EVENT, new ItemUseEndEvent(playerpatch, event));
			event.setCanceled(canceled);
		});
	}
	
	// Fixed by Saithe6(github)
	public static boolean fakePlayerCheck(Player source) {
		return source instanceof FakePlayer;
	}
}
