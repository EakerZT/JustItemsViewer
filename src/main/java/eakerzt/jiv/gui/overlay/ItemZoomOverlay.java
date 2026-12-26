package eakerzt.jiv.gui.overlay;

import eakerzt.jiv.api.gui.handlers.IGuiProperties;
import eakerzt.jiv.api.ingredients.ITypedIngredient;
import eakerzt.jiv.api.runtime.IIngredientManager;
import eakerzt.jiv.common.config.ItemZoomConfig;
import eakerzt.jiv.common.input.IInternalKeyMappings;
import eakerzt.jiv.common.input.IUserInputHandler;
import eakerzt.jiv.common.input.UserInput;
import eakerzt.jiv.common.platform.IPlatformFluidHelperInternal;
import eakerzt.jiv.common.platform.Services;
import eakerzt.jiv.gui.input.CombinedRecipeFocusSource;
import eakerzt.jiv.gui.input.PinnedTooltipManager;
import eakerzt.jiv.gui.overlay.bookmarks.BookmarkOverlay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.function.BooleanSupplier;

/** GTNH NEI ItemZoom.draw, getStackMouseOver and onHotkeyPressed, adapted to JIV's typed ingredients. */
public final class ItemZoomOverlay implements IUserInputHandler {
	private final ItemZoomConfig config;
	private final IIngredientManager ingredients;
	private final CombinedRecipeFocusSource allSources;
	private final CombinedRecipeFocusSource listSources;
	private final IngredientListOverlay ingredientList;
	private final BookmarkOverlay bookmarks;
	private final IInternalKeyMappings keys;
	private final BooleanSupplier canShow;

	public ItemZoomOverlay(
		ItemZoomConfig config, IIngredientManager ingredients, CombinedRecipeFocusSource allSources,
		IngredientListOverlay ingredientList, BookmarkOverlay bookmarks, IInternalKeyMappings keys, BooleanSupplier canShow
	) {
		this.config = config;
		this.ingredients = ingredients;
		this.allSources = allSources;
		this.listSources = new CombinedRecipeFocusSource(ingredientList, bookmarks);
		this.ingredientList = ingredientList;
		this.bookmarks = bookmarks;
		this.keys = keys;
		this.canShow = canShow;
	}

	public void draw(Screen screen, IGuiProperties gui, GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		if ((!config.enabled().get() && !keys.getHoldItemZoom().isDown()) ||
			!canShow.getAsBoolean() || PinnedTooltipManager.shouldSuppressExternalTooltip() ||
			(screen instanceof AbstractContainerScreen<?> container && !container.getMenu().getCarried().isEmpty())) {
			return;
		}

		var ingredient = hoveredIngredient(mouseX, mouseY);
		if (ingredient == null) return;

		Minecraft minecraft = Minecraft.getInstance();
		ItemZoomLayout layout = ItemZoomLayout.calculate(gui, mouseX, config.preferredSide().get(),
			bookmarks.getElementCount(), ingredientList.getElementCount(), config.zoom().get(), minecraft.getWindow().getGuiScale());
		if (layout == null) return;

		graphics.nextStratum();
		drawIngredient(graphics, layout, ingredient, minecraft.font);
		drawLabels(graphics, layout, ingredient, minecraft.font);
	}

	private @Nullable ITypedIngredient<?> hoveredIngredient(double x, double y) {
		var source = config.jivOnly().get() ? listSources : allSources;
		var hovered = source.getIngredientUnderMouse(x, y).findFirst().orElse(null);
		if (hovered == null) return null;
		var ingredient = hovered.getTypedIngredient();
		return canPreview(ingredient, config.onlySolid().get()) ? ingredient : null;
	}

	@Override
	public Optional<IUserInputHandler> handleUserInput(Screen screen, IGuiProperties gui, UserInput input, IInternalKeyMappings keys) {
		if (input.is(keys.getToggleItemZoom())) {
			if (!input.isSimulate()) config.enabled().set(!config.enabled().get());
			return Optional.of(this);
		}

		int step = input.is(keys.getItemZoomIn()) ? 1 : input.is(keys.getItemZoomOut()) ? -1 : 0;
		if (step == 0 && !input.is(keys.getHoldItemZoom())) return Optional.empty();
		if (hoveredIngredient(input.getMouseX(), input.getMouseY()) == null) return Optional.empty();
		if (step != 0 && !input.isSimulate()) {
			int guiScale = Minecraft.getInstance().getWindow().getGuiScale();
			config.zoom().set(ItemZoomLayout.stepZoom(gui, guiScale, config.zoom().get(), step));
		}
		return Optional.of(this);
	}

	private static void drawIngredient(GuiGraphicsExtractor graphics, ItemZoomLayout layout, ITypedIngredient<?> ingredient, Font font) {
		// NEI renders a count-free copy. Count zero means empty on modern Minecraft.
		ItemStack stack = ingredient.getIngredient() instanceof ItemStack item ? item.copyWithCount(1) : null;
		if (stack != null) {
			ItemZoomRenderer.submit(graphics, layout, stack);
		}

		// Only the original sprite and slot decorations use the scaled 16-unit coordinate space.
		var pose = graphics.pose();
		pose.pushMatrix();
		try {
			pose.translate(layout.centerX() - layout.size() / 2, layout.centerY() - layout.size() / 2);
			pose.scale(layout.size() / 16);
			if (stack != null) {
				graphics.itemDecorations(font, stack, 0, 0, "");
			} else {
				drawFluid(graphics, ingredient, Services.PLATFORM.getFluidHelper());
			}
		} finally {
			pose.popMatrix();
		}
	}

	private void drawLabels(GuiGraphicsExtractor graphics, ItemZoomLayout layout, ITypedIngredient<?> ingredient, Font font) {
		int y = (int) (layout.centerY() + layout.size() / 2) + 10;
		if (config.showName().get()) {
			String name = displayName(ingredient);
			if (font.width(name) > layout.sideWidth()) {
				name = font.plainSubstrByWidth(name, layout.sideWidth() - font.width("...")) + "...";
			}
			graphics.centeredText(font, name, layout.centerX(), y, config.nameArgb());
			y += font.lineHeight;
		}
		var toggle = keys.getToggleItemZoom();
		if (config.enabled().get() && config.helpText().get() && !toggle.isUnbound()) {
			Component help = Component.translatable("jiv.itemZoom.toggle", toggle.getTranslatedKeyMessage());
			for (var line : font.split(help, layout.sideWidth())) {
				graphics.centeredText(font, line, layout.centerX(), y + 10, 0x66555555);
				y += font.lineHeight;
			}
		}
	}

	@SuppressWarnings("deprecation") // Match the legacy solid material flag, including transparent solid blocks.
	static boolean canPreview(ITypedIngredient<?> ingredient, boolean onlySolid) {
		if (ingredient.getIngredient() instanceof ItemStack stack) {
			return !stack.isEmpty() && (!onlySolid ||
				(stack.getItem() instanceof BlockItem block && block.getBlock().defaultBlockState().isSolid()));
		}
		return !onlySolid && ingredient.getType() == Services.PLATFORM.getFluidHelper().getFluidIngredientType();
	}

	private <T> String displayName(ITypedIngredient<T> ingredient) {
		return ingredients.getIngredientHelper(ingredient.getType()).getDisplayName(ingredient.getIngredient());
	}

	private static <T> void drawFluid(
		GuiGraphicsExtractor graphics, ITypedIngredient<?> ingredient, IPlatformFluidHelperInternal<T> helper
	) {
		// Sample the entire animated sprite, including high-resolution resource packs, regardless of tank fill.
		T fluid = ingredient.getCastIngredient(helper.getFluidIngredientType());
		if (fluid != null && !helper.isEmpty(fluid)) {
			helper.getStillFluidSprite(fluid).ifPresent(sprite ->
				graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, 0, 0, 16, 16, helper.getColorTint(fluid)));
		}
	}
}
