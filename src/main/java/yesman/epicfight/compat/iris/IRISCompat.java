package yesman.epicfight.compat.iris;



import yesman.epicfight.client.renderer.shader.compute.loader.ComputeShaderProvider;
import yesman.epicfight.compat.ICompatModule;

public class IRISCompat implements ICompatModule {
	@Override
	public void onInitialize() {
	}
	
	@Override
	public void onInitializeServer() {
	}
	
	@Override
	public void onInitializeClient() {
		ComputeShaderProvider.initIris();
	}
	
	@Override
	public void onInitializeClientServer() {
	}
}
