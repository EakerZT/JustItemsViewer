package eakerzt.jiv.gui.events;

import eakerzt.jiv.api.gui.handlers.IGuiClickableArea;
import eakerzt.jiv.api.gui.handlers.IGuiProperties;
import eakerzt.jiv.api.runtime.IScreenHelper;
import eakerzt.jiv.common.config.DebugConfig;
import eakerzt.jiv.common.gui.JivGuiColors;
import eakerzt.jiv.common.gui.JivGuiColors.GuiColor;
import eakerzt.jiv.common.gui.JivTooltip;
import eakerzt.jiv.common.util.ImmutableRect2i;
import eakerzt.jiv.common.util.RectDebugger;
import eakerzt.jiv.common.input.IGuiInputLayer;
import eakerzt.jiv.gui.overlay.IngredientListOverlay;
import eakerzt.jiv.gui.overlay.ItemZoomOverlay;
import eakerzt.jiv.gui.overlay.bookmarks.BookmarkOverlay;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;

import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class GuiEventHandler {
	private final IngredientListOverlay ingredientListOverlay;
	private final IScreenHelper screenHelper;
	private final BookmarkOverlay bookmarkOverlay;
	private final ItemZoomOverlay itemZoom;
	private final List<IGuiInputLayer> inputLayers;

	public GuiEventHandler(
		IScreenHelper screenHelper,
		BookmarkOverlay bookmarkOverlay,
		IngredientListOverlay ingredientListOverlay,
		ItemZoomOverlay itemZoom,
		IGuiInputLayer... inputLayers
	) {
		this.screenHelper = screenHelper;
		this.bookmarkOverlay = bookmarkOverlay;
		this.ingredientListOverlay = ingredientListOverlay;
		this.itemZoom = itemZoom;
		this.inputLayers = List.of(inputLayers);
	}

	public void onGuiInit(Screen screen) {
		Set<ImmutableRect2i> guiExclusionAreas = screenHelper.getGuiExclusionAreas(screen)
			.map(ImmutableRect2i::new)
			.collect(Collectors.toUnmodifiableSet());
		ingredientListOverlay.getScreenPropertiesUpdater()
			.updateScreen(screen)
			.updateExclusionAreas(guiExclusionAreas)
			.update();
		bookmarkOverlay.getScreenPropertiesUpdater()
			.updateScreen(screen)
			.updateExclusionAreas(guiExclusionAreas)
			.update();
	}

	public void onGuiOpen(Screen screen) {
		ingredientListOverlay.getScreenPropertiesUpdater()
			.updateScreen(screen)
			.update();
		bookmarkOverlay.getScreenPropertiesUpdater()
			.updateScreen(screen)
			.update();
	}

	public void onClientTick() {
		ingredientListOverlay.tick();
		bookmarkOverlay.tick();
	}

	/**
	 * Updates input layers before the screen can schedule its deferred tooltip.
	 */
	public void updateForScreenRender(Screen screen, int mouseX, int mouseY) {
		IGuiProperties guiProperties = screenHelper.getGuiProperties(screen).orElse(null);
		updateOverlayProperties(screen, guiProperties);
		this.inputLayers.forEach(inputLayer -> inputLayer.update(mouseX, mouseY));
	}

	/**
	 * Draws the JIV overlay backgrounds for container screens, before the screen contents are drawn.
	 * Non-container screens may draw translucent backgrounds as part of their contents, so their JIV backgrounds
	 * are drawn later with the overlay foregrounds.
	 */
	public void drawForScreenBackground(Screen screen, GuiGraphicsExtractor guiGraphics) {
		IGuiProperties guiProperties = screenHelper.getGuiProperties(screen).orElse(null);
		updateOverlayProperties(screen, guiProperties);
		if (screen instanceof AbstractContainerScreen<?>) {
			drawOverlayBackgrounds(guiGraphics);
		}
	}

	/**
	 * Draws the JIV overlay foregrounds, after the screen contents and before deferred tooltips are extracted.
	 */
	public void drawForScreenForeground(Screen screen, GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY) {
		IGuiProperties guiProperties = screenHelper.getGuiProperties(screen).orElse(null);
		boolean drawScreenForeground = screen instanceof AbstractContainerScreen<?>;
		if (!drawScreenForeground) {
			drawOverlayBackgrounds(guiGraphics);
		}
		drawOverlayForegrounds(guiGraphics, mouseX, mouseY, drawScreenForeground);
		drawPostForeground(screen, guiProperties, guiGraphics, mouseX, mouseY);
	}

	private void updateOverlayProperties(Screen screen, @Nullable IGuiProperties guiProperties) {
		Set<ImmutableRect2i> guiExclusionAreas = screenHelper.getGuiExclusionAreas(screen)
			.map(ImmutableRect2i::new)
			.collect(Collectors.toUnmodifiableSet());
		ingredientListOverlay.getScreenPropertiesUpdater()
			.updateGuiProperties(guiProperties)
			.updateExclusionAreas(guiExclusionAreas)
			.update();
		bookmarkOverlay.getScreenPropertiesUpdater()
			.updateGuiProperties(guiProperties)
			.updateExclusionAreas(guiExclusionAreas)
			.update();
	}

	private void drawOverlayBackgrounds(GuiGraphicsExtractor guiGraphics) {
		ingredientListOverlay.drawBackground(guiGraphics);
		bookmarkOverlay.drawBackground(guiGraphics);
	}

	private void drawOverlayForegrounds(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, boolean drawScreenForeground) {
		Minecraft minecraft = Minecraft.getInstance();

		DeltaTracker deltaTracker = minecraft.getDeltaTracker();
		float partialTicks = deltaTracker.getGameTimeDeltaPartialTick(false);

		if (drawScreenForeground) {
			bookmarkOverlay.drawOnForeground(guiGraphics, mouseX, mouseY);
			ingredientListOverlay.drawOnForeground(guiGraphics, mouseX, mouseY);
		}
		ingredientListOverlay.drawForeground(minecraft, guiGraphics, mouseX, mouseY, partialTicks);
		bookmarkOverlay.drawForeground(minecraft, guiGraphics, mouseX, mouseY, partialTicks);
	}

	private void drawPostForeground(Screen screen, @Nullable IGuiProperties guiProperties, GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY) {
		Minecraft minecraft = Minecraft.getInstance();
		boolean mouseOverInputLayer = this.inputLayers.stream()
			.anyMatch(inputLayer -> inputLayer.isMouseOver(mouseX, mouseY));

		if (!mouseOverInputLayer && guiProperties != null && screen instanceof AbstractContainerScreen<?> guiContainer) {
			int guiLeft = guiProperties.guiLeft();
			int guiTop = guiProperties.guiTop();
			this.screenHelper.getGuiClickableArea(guiContainer, mouseX - guiLeft, mouseY - guiTop)
				.filter(IGuiClickableArea::isTooltipEnabled)
				.findFirst()
				.ifPresent(area -> {
					JivTooltip tooltip = new JivTooltip();
					area.getTooltip(tooltip);
					if (tooltip.isEmpty()) {
						tooltip.add(Component.translatable("jiv.tooltip.show.recipes"));
					}
					tooltip.draw(guiGraphics, mouseX, mouseY);
				});
		}

		if (!mouseOverInputLayer) {
			if (guiProperties != null) {
				itemZoom.draw(screen, guiProperties, guiGraphics, mouseX, mouseY);
			}
			ingredientListOverlay.drawTooltips(minecraft, guiGraphics, mouseX, mouseY);
			bookmarkOverlay.drawTooltips(minecraft, guiGraphics, mouseX, mouseY);
		}

		for (int i = this.inputLayers.size() - 1; i >= 0; i--) {
			this.inputLayers.get(i).draw(guiGraphics, mouseX, mouseY);
		}

		if (DebugConfig.isDebugGuisEnabled()) {
			drawDebugInfoForScreen(screen, guiProperties, guiGraphics);
		}
	}

	public boolean renderCompactPotionIndicators() {
		return ingredientListOverlay.isListDisplayed();
	}

	private void drawDebugInfoForScreen(Screen screen, @Nullable IGuiProperties guiProperties, GuiGraphicsExtractor guiGraphics) {
		RectDebugger.INSTANCE.draw(guiGraphics);

		if (guiProperties != null) {
			Set<Rect2i> guiExclusionAreas = screenHelper.getGuiExclusionAreas(screen)
				.collect(Collectors.toUnmodifiableSet());

			// draw the gui exclusion areas
			for (Rect2i area : guiExclusionAreas) {
				guiGraphics.fill(
					area.getX(),
					area.getY(),
					area.getX() + area.getWidth(),
					area.getY() + area.getHeight(),
					JivGuiColors.getColor(GuiColor.DEBUG_GUI_EXCLUSION_AREA)
				);
			}

			// draw the gui area
			guiGraphics.fill(
				guiProperties.guiLeft(),
				guiProperties.guiTop(),
				guiProperties.guiLeft() + guiProperties.guiXSize(),
				guiProperties.guiTop() + guiProperties.guiYSize(),
				JivGuiColors.getColor(GuiColor.DEBUG_GUI_AREA)
			);
		}

	}
}
