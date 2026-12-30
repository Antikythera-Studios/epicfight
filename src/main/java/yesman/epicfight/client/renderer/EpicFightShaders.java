package yesman.epicfight.client.renderer;
import yesman.epicfight.EpicFight;

import java.io.IOException;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;

import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.fabricmc.api.EnvType;





public class EpicFightShaders {
	public static ShaderInstance positionColorNormalShader;
	public static ShaderInstance grayscaleTextureShader;
	
	@Nullable
	public static ShaderInstance getPositionColorNormalShader() {
		return positionColorNormalShader;
	}
	
	@Nullable
	public static ShaderInstance getGrayscaleTextureShader() {
		return grayscaleTextureShader;
	}
	
	public static void epicfight$registerShaders(yesman.epicfight.platform.neoforged.client.event.RegisterShadersEvent event) throws IOException {
		event.registerShader(new ShaderInstance(event.getResourceProvider(), EpicFight.identifier("solid_model").toString(), DefaultVertexFormat.POSITION_COLOR_NORMAL), reloadedShader -> {
			positionColorNormalShader = reloadedShader;
		});
		
		event.registerShader(new ShaderInstance(event.getResourceProvider(), EpicFight.identifier("grayscale_texture").toString(), DefaultVertexFormat.POSITION_TEX), reloadedShader -> {
			grayscaleTextureShader = reloadedShader;
		});
	}
}
