package yesman.epicfight.client.gui.datapack.screen;
import net.minecraft.client.Minecraft;

import com.google.common.collect.Lists;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.asset.JsonAssetLoader;
import yesman.epicfight.api.asset.SelfAccessor;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.client.gui.datapack.widgets.FileDropZone;
import yesman.epicfight.client.gui.datapack.widgets.Grid;
import yesman.epicfight.client.gui.datapack.widgets.Grid.GridBuilder.RowEditButton;
import yesman.epicfight.client.gui.datapack.widgets.ModelPreviewer;
import yesman.epicfight.client.gui.datapack.widgets.ResizableComponent.HorizontalSizing;
import yesman.epicfight.client.gui.datapack.widgets.ResizableComponent.VerticalSizing;
import yesman.epicfight.client.gui.datapack.widgets.ResizableEditBox;
import yesman.epicfight.client.gui.datapack.widgets.Static;
import yesman.epicfight.client.gui.datapack.widgets.EditorTextures;
import yesman.epicfight.client.gui.datapack.widgets.EditorButton;

public class ImportModelScreen extends Screen {
	private final SelectModelScreen parentScreen;
	private final Grid meshGrid;
	private final Grid armatureGrid;
	private final ModelPreviewer modelPreviewer;
	private List<PackEntry<String, AssetAccessor<? extends SkinnedMesh>>> userMeshes;
	private List<PackEntry<String, AssetAccessor<? extends Armature>>> userArmatures;
	
	public ImportModelScreen(SelectModelScreen parentScreen) {
		super(Component.literal("register_model_screen"));
		
		this.parentScreen = parentScreen;
		this.minecraft = Minecraft.getInstance();
		this.font = Minecraft.getInstance().font;
		
		Stream<PackEntry<String, AssetAccessor<? extends SkinnedMesh>>> meshesStream = DatapackEditScreen.getCurrentScreen().getUserMeshes().entrySet().stream().map((entry) -> PackEntry.ofValue(entry.getKey().toString(), entry.getValue()));
		this.userMeshes = new ArrayList<>(meshesStream.toList());
		
		Stream<PackEntry<String, AssetAccessor<? extends Armature>>> armaturesStream = DatapackEditScreen.getCurrentScreen().getUserArmatures().entrySet().stream().map((entry) -> PackEntry.ofValue(entry.getKey().toString(), entry.getValue()));
		this.userArmatures = new ArrayList<>(armaturesStream.toList());
		this.modelPreviewer = new ModelPreviewer(0, 10, 30, 30, HorizontalSizing.LEFT_RIGHT, VerticalSizing.TOP_BOTTOM, null, null);
		
		ScreenRectangle screenRect = parentScreen.getRectangle();
		int split = screenRect.width() / 2 - 60;
		
		this.meshGrid = Grid.builder(this, Minecraft.getInstance())
								.xy1(8, screenRect.top() + 14)
								.xy2(split - 10, screenRect.height() - 21)
								.rowHeight(26)
								.rowEditable(RowEditButton.REMOVE)
								.rowpositionChanged((rowposition, values) -> {
									this.modelPreviewer.setMesh(this.userMeshes.get(rowposition).getValue());
								})
								.addColumn(Grid.editbox("mesh_name")
												.editWidgetCreated((editbox) -> editbox.setFilter(rl -> ResourceLocation.isValidNamespace(rl) && ResourceLocation.isValidPath(rl)))
												.valueChanged((event) -> this.userMeshes.get(event.rowposition).setPackKey(event.postValue))
												.editable(true)
												.width(180))
								.pressRemove((grid, button) -> {
									grid.removeRow((rowposition) -> this.userMeshes.remove(rowposition));
								})
								.build();
		
		this.armatureGrid = Grid.builder(this, Minecraft.getInstance())
								.xy1(8, screenRect.top() + 14)
								.xy2(split - 10, screenRect.height() - 21)
								.rowHeight(26)
								.rowEditable(RowEditButton.REMOVE)
								.addColumn(Grid.editbox("armature_name")
												.editWidgetCreated((editbox) -> editbox.setFilter(rl -> ResourceLocation.isValidNamespace(rl) && ResourceLocation.isValidPath(rl)))
												.valueChanged((event) -> this.userArmatures.get(event.rowposition).setPackKey(event.postValue))
												.editable(true)
												.width(180))
								.pressRemove((grid, button) -> {
									grid.removeRow((rowposition) -> this.userArmatures.remove(rowposition));
								})
								.build();
		
		for (PackEntry<String, AssetAccessor<? extends SkinnedMesh>> entry : this.userMeshes) {
			this.meshGrid.addRowWithDefaultValues("mesh_name", entry.getKey());
		}
		
		for (PackEntry<String, AssetAccessor<? extends Armature>> entry : this.userArmatures) {
			this.armatureGrid.addRowWithDefaultValues("armature_name", entry.getKey());
		}
	}
	
	@Override
	protected void init() {
		ScreenRectangle screenRect = this.getRectangle();
		int widthSplit = screenRect.width() / 2 - 20;
		int heightSplit = (screenRect.height() - FileDropZone.HEIGHT - 4) / 2;
		
		this.meshGrid.updateSizeAndPosition(widthSplit - 10, heightSplit - screenRect.top() - 40, screenRect.top() + 30);
		this.meshGrid.setX(10);
		this.meshGrid.resize(screenRect);
		
		this.armatureGrid.updateSizeAndPosition(widthSplit - 10, screenRect.bottom() - 42 - FileDropZone.HEIGHT - heightSplit, heightSplit + 8);
		this.armatureGrid.setX(10);
		this.armatureGrid.resize(screenRect);
		
		this.addRenderableWidget(new Static(this, 10, 100, 14, 15, null, null, Component.translatable("datapack_edit.import_model.meshes"), Component.literal("")));
		this.addRenderableWidget(this.meshGrid);
		this.addRenderableWidget(new Static(this, 10, 100, heightSplit - 8, 15, null, null, Component.translatable("datapack_edit.import_model.armatures"), Component.literal("")));
		this.addRenderableWidget(this.armatureGrid);
		this.addRenderableWidget(new FileDropZone(10, screenRect.bottom() - 30 - FileDropZone.HEIGHT, widthSplit - 10, "datapack_edit.import_model.drop_files"));
		
		this.modelPreviewer.setX1(widthSplit + 10);
		this.modelPreviewer.resize(screenRect);
		
		this.addRenderableWidget(this.modelPreviewer);
		
		this.addRenderableWidget(new EditorButton(Button.builder(CommonComponents.GUI_OK, (button) -> {
			Map<ResourceLocation, AssetAccessor<? extends SkinnedMesh>> userMeshes = DatapackEditScreen.getCurrentScreen().getUserMeshes();
			Map<ResourceLocation, AssetAccessor<? extends Armature>> userArmatures = DatapackEditScreen.getCurrentScreen().getUserArmatures();
			
			userMeshes.clear();
			userArmatures.clear();
			
			this.userMeshes.forEach((packEntry) -> userMeshes.put(ResourceLocation.parse(packEntry.getKey()), packEntry.getValue()));
			this.userArmatures.forEach((packEntry) -> userArmatures.put(ResourceLocation.parse(packEntry.getKey()), packEntry.getValue()));
			
			this.onClose();
		}).pos(this.width / 2 - 162, this.height - 26).size(160, 21)));
		
		this.addRenderableWidget(new EditorButton(Button.builder(CommonComponents.GUI_CANCEL, (button) -> {
			this.minecraft.setScreen(new MessageScreen<>("", "Do you want to quit without saving changes?", this,
				(button2) -> {
					this.onClose();
				}, (button2) -> {
					this.minecraft.setScreen(this);
				}, 180, 70));
		}).pos(this.width / 2 + 2, this.height - 26).size(160, 21)));
	}
	
	@Override
	public void onClose() {
		this.parentScreen.refreshModelList();
		this.minecraft.setScreen(this.parentScreen);
		this.modelPreviewer.onDestroy();
	}
	
	@Override
	public void onFilesDrop(List<Path> paths) {
		this.minecraft.setScreen(new MessageScreen<>("", Component.translatable("datapack_edit.enter_mod_id").getString(), this,
			(modid) -> {
				List<EditorException> problems = Lists.newArrayList();
				this.meshGrid.setValueChangeEnabled(false);
				this.armatureGrid.setValueChangeEnabled(false);
				
				for (Path path : paths) {
					File file = path.toFile();
					
					try (InputStream stream = new FileInputStream(file)) {
						String modelPath = modid + ":" + file.getName().replace(".json", "");
						ResourceLocation modelId = ResourceLocation.parse(modelPath);
						JsonAssetLoader jsonLoader = new JsonAssetLoader(stream, modelId);
						SkinnedMesh mesh = jsonLoader.loadSkinnedMesh(SkinnedMesh::new);
						Armature armature = jsonLoader.loadArmature(Armature::new);
						
						this.userMeshes.add(PackEntry.ofValue(modelPath, SelfAccessor.create(modelId, mesh)));
						this.userArmatures.add(PackEntry.ofValue(modelPath, SelfAccessor.create(modelId, armature)));
						this.meshGrid.addRowWithDefaultValues("mesh_name", modelPath);
						this.armatureGrid.addRowWithDefaultValues("armature_name", modelPath);
					} catch (Exception e) {
						problems.add(EditorException.from(e).at(file.getName()));
						e.printStackTrace();
					}
				}
				
				this.meshGrid.setValueChangeEnabled(true);
				this.armatureGrid.setValueChangeEnabled(true);
				this.minecraft.setScreen(problems.isEmpty() ? this : MessageScreen.error("datapack_edit.error.import_failed", EditorException.toComponent(problems, problems.size() < paths.size() ? "datapack_edit.error.drop_note" : null), this, (button) -> this.minecraft.setScreen(this)));
			}, (button) -> this.minecraft.setScreen(this), new ResizableEditBox(this.minecraft.font, 0, 0, 0, 16, Component.literal("datapack_edit.import_animation.input"), null, null), 220, 80).autoCalculateHeight()
		);
	}
	
	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
		if (this.modelPreviewer.mouseDragged(mouseX, mouseY, button, dx, dy)) {
			return true;
		}
		
		return super.mouseDragged(mouseX, mouseY, button, dx, dy);
	}
	
	@Override
	public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
		EditorTextures.background(guiGraphics, 0, 0, this.width, this.height);
		super.render(guiGraphics, mouseX, mouseY, partialTicks);
	}
	
	/// Left empty because [#render] draws the editor background
	@Override
	public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
	}
}
