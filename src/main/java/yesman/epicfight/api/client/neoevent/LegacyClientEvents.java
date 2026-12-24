package yesman.epicfight.api.client.neoevent;

import net.neoforged.fml.ModLoader;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.ApiStatus;
import yesman.epicfight.EpicFight;
import yesman.epicfight.api.client.event.EpicFightClientEventHooks;
import yesman.epicfight.api.client.event.EpicFightClientHooks;
import yesman.epicfight.api.client.event.types.*;
import yesman.epicfight.api.neoevent.playerpatch.PlayerPatchEvent;
import yesman.epicfight.api.neoevent.playerpatch.TargetIndicatorCheckEvent;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;

/// Client side counterpart of [LegacyEvents].
@ApiStatus.Internal
@SuppressWarnings("deprecation")
public final class LegacyClientEvents {
	public static void register() {
		registerCameraEvents();
		registerEntityEvents();
		registerRegistryEvents();
		registerRenderEvents();
	}
	
	private static void registerCameraEvents() {
		EpicFightClientEventHooks.Camera.BUILD_TRANSFORM_PRE.registerEvent(event -> {
			BuildCameraTransform.Pre legacy = new BuildCameraTransform.Pre(event.getCameraApi(), event.getCamera(), event.getPartialTick());
			legacy.setVanillaCameraSetupCanceled(event.isVanillaCameraSetupCanceled());
			EpicFightClientHooks.Camera.BUILD_TRANSFORM_PRE.post(legacy);
			event.setVanillaCameraSetupCanceled(legacy.isVanillaCameraSetupCanceled());
			
			if (legacy.isCanceled()) {
				event.cancel();
			}
		});
		
		EpicFightClientEventHooks.Camera.BUILD_TRANSFORM_POST.registerEvent(event -> EpicFightClientHooks.Camera.BUILD_TRANSFORM_POST.post(new BuildCameraTransform.Post(event.getCameraApi(), event.getCamera(), event.getPartialTick())));
		EpicFightClientEventHooks.Camera.ITEM_USED_WHEN_DECOUPLED.registerEvent(event -> EpicFightClientHooks.Camera.ITEM_USED_WHEN_DECOUPLED.post(new ItemUsedInDecoupledCamera(event.getCameraApi(), event.getPlayer(), event.getPlayerPatch(), event.getItemStack(), event.getInteractionHand())));
		
		EpicFightClientEventHooks.Camera.COUPLE_CAMERA.registerEvent(event -> {
			CoupleTPSCamera legacy = EpicFightClientHooks.Camera.COUPLE_CAMERA.post(new CoupleTPSCamera(event.getCameraApi(), event.isMoving(), event.isPressingVanillaAttackKeybind(), event.isUsingCouplingItem(), event.isZooming(), event.isHoldingSkill(), event.manualCoupling()));
			
			if (legacy.isModified()) {
				event.setShouldCouple(legacy.shouldCoupleCamera());
			}
		});
		
		EpicFightClientEventHooks.Camera.LOCK_ON_START.registerEvent(event -> {
			if (EpicFightClientHooks.Camera.LOCK_ON_START.post(new LockOnEvent.Start(event.getCameraApi(), event.getLockOnTarget())).isCanceled()) {
				event.cancel();
			}
		});
		
		EpicFightClientEventHooks.Camera.LOCK_ON_TICK.registerEvent(event -> {
			LockOnEvent.Tick legacy = new LockOnEvent.Tick(event.getCameraApi(), event.getLockOnTarget(), event.getOriginalXRot(), event.getOriginalYRot());
			legacy.setXRot(event.getModifiedXRot());
			legacy.setYRot(event.getModifiedYRot());
			EpicFightClientHooks.Camera.LOCK_ON_TICK.post(legacy);
			event.setXRot(legacy.getModifiedXRot());
			event.setYRot(legacy.getModifiedYRot());
		});
		
		EpicFightClientEventHooks.Camera.LOCK_ON_RELEASED.registerEvent(event -> {
			if (EpicFightClientHooks.Camera.LOCK_ON_RELEASED.post(new LockOnEvent.Release(event.getCameraApi(), event.getLockOnTarget())).isCanceled()) {
				event.cancel();
			}
		});
		
		EpicFightClientEventHooks.Camera.ACTIVATE_TPS_CAMERA.registerEvent(event -> {
			if (EpicFightClientHooks.Camera.ACTIVATE_TPS_CAMERA.post(new ActivateTPSCamera(event.getCameraApi())).isCanceled()) {
				event.cancel();
			}
		});
	}
	
	private static void registerEntityEvents() {
		EpicFightClientEventHooks.Entity.MODIFY_PLAYER_LIVING_MOTION_BASE.registerEvent(event -> event.setMotion(PlayerPatchEvent.postAndFireSkillListeners(new UpdatePlayerMotionEvent.BaseLayer(event.getPlayerPatch(), event.getMotion(), event.inaction())).getMotion()));
		EpicFightClientEventHooks.Entity.MODIFY_PLAYER_LIVING_MOTION_COMPOSITE.registerEvent(event -> event.setMotion(PlayerPatchEvent.postAndFireSkillListeners(new UpdatePlayerMotionEvent.CompositeLayer(event.getPlayerPatch(), event.getMotion())).getMotion()));
		
		EpicFightClientEventHooks.Entity.HANDLE_ENTITY_PAIRING_PACKET.registerEvent(event -> {
			if (NeoForge.EVENT_BUS.post(new ProcessEntityPairingPacketEvent(event.getEntityPatch(), event.getPacket())).isCanceled()) {
				event.cancel();
			}
		});
		
		EpicFightClientEventHooks.Control.MAPPED_MOVEMENT_INPUT_UPDATE.registerEvent(event -> {
			LocalPlayerPatch playerpatch = (LocalPlayerPatch)event.getEntityPatch();
			playerpatch.getPlayerSkills().fireSkillEvents(EpicFight.MODID, new MappedMovementInputUpdateEvent(playerpatch, event.getInputState()));
		});
		
		EpicFightClientEventHooks.HUD.TARGET_INDICATOR_TICK.registerEvent(event -> {
			TargetIndicatorCheckEvent legacy = new TargetIndicatorCheckEvent((LocalPlayerPatch)event.getEntityPatch(), event.getTarget());
			legacy.setType(TargetIndicatorCheckEvent.Type.valueOf(event.getIndicatorType().name()));
			PlayerPatchEvent.postAndFireSkillListeners(legacy);
			event.setType(yesman.epicfight.api.client.event.types.hud.TickTargetIndicatorEvent.Type.valueOf(legacy.getIndicatorType().name()));
		});
	}
	
	private static void registerRegistryEvents() {
		EpicFightClientEventHooks.Registry.ATTRIBUTE_ICON.registerEvent(event -> ModLoader.postEvent(new AttributeIconRegisterEvent(event)));
		EpicFightClientEventHooks.Registry.WEAPON_CATEGORY_ICON.registerEvent(event -> ModLoader.postEvent(new WeaponCategoryIconRegisterEvent(event)));
		EpicFightClientEventHooks.Registry.PATCHED_ITEM.registerEvent(event -> ModLoader.postEvent(new PatchedRenderersEvent.RegisterItemRenderer(event)));
		EpicFightClientEventHooks.Registry.ADD_PATCHED_ENTITY.registerEvent(event -> ModLoader.postEvent(new PatchedRenderersEvent.Add(event)));
		EpicFightClientEventHooks.Registry.MODIFY_PATCHED_ENTITY.registerEvent(event -> ModLoader.postEvent(new PatchedRenderersEvent.Modify(event)));
	}
	
	private static void registerRenderEvents() {
		EpicFightClientEventHooks.Render.ANIMATED_ARMOR_TEXTURE.registerEvent(event -> {
			AnimatedArmorTextureEvent legacy = NeoForge.EVENT_BUS.post(new AnimatedArmorTextureEvent(event.getLivingEntity(), event.getItemStack(), event.getEquipmentSlot(), event.getOriginalModel()));
			
			if (legacy.getResultLocation() != null) {
				event.setResultLocation(legacy.getResultLocation());
			}
		});
		
		EpicFightClientEventHooks.Render.PREPARE_MODEL_TO_RENDER.registerEvent(event -> {
			if (NeoForge.EVENT_BUS.post(new PrepareModelEvent(event.getRenderer(), event.getMesh(), event.getEntityPatch(), event.getBuffer(), event.getPoseStack(), event.getPackedLight(), event.getPartialTicks())).isCanceled()) {
				event.cancel();
			}
		});
		
		EpicFightClientEventHooks.Render.RENDER_ENDER_DRAGON.registerEvent(event -> {
			if (NeoForge.EVENT_BUS.post(new RenderEnderDragonEvent(event.getEntity(), event.getRenderer(), event.getPartialRenderTick(), event.getPoseStack(), event.getBuffers(), event.getLight())).isCanceled()) {
				event.cancel();
			}
		});
		
		EpicFightClientEventHooks.Render.VALIDATE_PLAYER_MODEL_TO_RENDER.registerEvent(event -> {
			RenderEpicFightPlayerEvent legacy = new RenderEpicFightPlayerEvent(event.getPlayerPatch(), event.getShouldRenderOriginal());
			legacy.setShouldRender(event.getShouldRender());
			event.setShouldRender(NeoForge.EVENT_BUS.post(legacy).shouldRender());
		});
	}
	
	private LegacyClientEvents() {}
}
