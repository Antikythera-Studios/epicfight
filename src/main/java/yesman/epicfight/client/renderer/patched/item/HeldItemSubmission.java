package yesman.epicfight.client.renderer.patched.item;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.BiPredicate;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class HeldItemSubmission {
    private static final Event<BiPredicate<LivingEntity, ItemStack>> MAIN_HAND_VISIBILITY =
        EventFactory.createArrayBacked(BiPredicate.class, callbacks -> (wearer, stack) -> {
            for (var callback : callbacks) {
                if (!callback.test(wearer, stack)) return false;
            }
            return true;
        });

    private HeldItemSubmission() {}

    /** Lets an equipment layer take over rendering an item, for example when it is sheathed. */
    public static void registerMainHandVisibility(BiPredicate<LivingEntity, ItemStack> callback) {
        MAIN_HAND_VISIBILITY.register(callback);
    }

    public static boolean visibleInHand(LivingEntity wearer, InteractionHand hand, ItemStack stack) {
        return hand != InteractionHand.MAIN_HAND || MAIN_HAND_VISIBILITY.invoker().test(wearer, stack);
    }

    public static void submit(LivingEntity wearer, ItemStack stack, ItemDisplayContext display,
                              PoseStack pose, SubmitNodeCollector collector, int packedLight) {
        if (!stack.isEmpty()) {
            ItemStackRenderState state = new ItemStackRenderState();
            Minecraft.getInstance().getItemModelResolver().updateForLiving(state, stack, display, wearer);
            state.submit(pose, collector, packedLight, OverlayTexture.NO_OVERLAY, 0);
        }
    }
}
