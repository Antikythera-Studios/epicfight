package yesman.epicfight.client.renderer.patched.layer;

import net.minecraft.client.model.monster.zombie.ZombieVillagerModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.VillagerProfessionLayer;
import net.minecraft.client.renderer.entity.state.ZombieVillagerRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.metadata.animation.VillagerMetadataSection.Hat;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import org.jetbrains.annotations.Nullable;
import yesman.epicfight.api.client.event.types.render.RenderLivingPreEvent;
import yesman.epicfight.api.client.model.Meshes;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.mesh.VillagerMesh;
import yesman.epicfight.mixin.client.VillagerProfessionLayerAccessor;
import yesman.epicfight.world.capabilities.entitypatch.MobPatch;

public class PatchedVillagerProfessionLayer extends ModelRenderLayer<ZombieVillager, MobPatch<ZombieVillager>,
        ZombieVillagerModel<?>, VillagerProfessionLayer<?, ?>, VillagerMesh> {
    public PatchedVillagerProfessionLayer() {
        super(Meshes.VILLAGER_ZOMBIE);
    }

    @Override
    protected boolean submitLayer(ZombieVillager entity, MobPatch<ZombieVillager> patch,
                                  @Nullable VillagerProfessionLayer<?, ?> original, RenderLivingPreEvent event,
                                  OpenMatrix4f[] poses) {
        if (original == null || !(event.getState() instanceof ZombieVillagerRenderState state) || state.villagerData == null) {
            return false;
        }
        if (state.isInvisible) return true;

        var model = this.mesh.get();
        model.initialize();
        var data = state.villagerData;
        var layer = (VillagerProfessionLayerAccessor) original;
        var typeHat = original.getHatData(layer.epicfight$getTypeHatCache(), "type", data.type());
        var professionHat = original.getHatData(layer.epicfight$getProfessionHatCache(), "profession", data.profession());
        boolean hasHeadEquipment = !state.headEquipment.isEmpty();
        boolean typeHasHat = typeHat == Hat.FULL || typeHat == Hat.PARTIAL && professionHat == Hat.FULL;
        model.head.setHidden(hasHeadEquipment || typeHasHat);
        model.hat.setHidden(hasHeadEquipment || typeHasHat);
        model.jacket.setHidden(!state.legsEquipment.isEmpty());

        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
        model.submit(event.getPoseStack(), event.getCollector(), RenderTypes.entityCutout(layer.epicfight$getTexture("type", data.type())),
            event.getPackedLight(), 1, 1, 1, 1, overlay, patch.getArmature(), poses);
        if (!data.profession().is(VillagerProfession.NONE)) {
            model.head.setHidden(hasHeadEquipment);
            model.hat.setHidden(hasHeadEquipment);
            model.submit(event.getPoseStack(), event.getCollector(),
                RenderTypes.entityCutout(layer.epicfight$getTexture("profession", data.profession())),
                event.getPackedLight(), 1, 1, 1, 1, overlay, patch.getArmature(), poses);
        }
        return true;
    }
}
