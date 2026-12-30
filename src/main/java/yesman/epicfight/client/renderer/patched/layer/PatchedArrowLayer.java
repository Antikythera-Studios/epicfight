package yesman.epicfight.client.renderer.patched.layer;

import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public class PatchedArrowLayer<E extends LivingEntity, T extends LivingEntityPatch<E>, M extends PlayerModel>
        extends PatchedStuckInBodyLayer<E, T, M> {
    public PatchedArrowLayer(EntityRendererProvider.Context context) {
        super(avatar -> avatar.arrowCount);
    }
}
