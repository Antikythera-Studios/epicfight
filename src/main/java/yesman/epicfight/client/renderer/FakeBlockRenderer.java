package yesman.epicfight.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelDataManager;

public interface FakeBlockRenderer {
	public void render(Camera camera, PoseStack poseStack, MultiBufferSource buffers, Level level, BlockPos bp, float r, float g, float b, float a);
	
	/// Returns the model data of a block placed in the world, resolved the same way as chunk rendering
	static ModelData getModelData(Level level, BlockPos bp, BlockState bs, BakedModel model) {
		ModelDataManager modelDataManager = level.getModelDataManager();
		ModelData modelData = modelDataManager == null ? null : modelDataManager.getAt(bp);
		return model.getModelData(level, bp, bs, modelData == null ? ModelData.EMPTY : modelData);
	}
}
