package yesman.epicfight.client.renderer.patched.layer;

import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public class PatchedBeeStingerLayer<E extends LivingEntity, T extends LivingEntityPatch<E>, M extends PlayerModel>
        extends PatchedStuckInBodyLayer<E, T, M> {
    public PatchedBeeStingerLayer() {
        super(avatar -> avatar.stingerCount);
    }
}
