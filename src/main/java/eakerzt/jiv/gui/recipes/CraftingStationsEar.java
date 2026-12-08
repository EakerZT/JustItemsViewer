package eakerzt.jiv.gui.recipes;

import eakerzt.jiv.api.gui.builder.IIngredientAcceptor;
import eakerzt.jiv.api.gui.ingredient.IRecipeSlotDrawable;
import eakerzt.jiv.api.gui.inputs.RecipeSlotUnderMouse;
import eakerzt.jiv.api.helpers.IGuiHelper;
import eakerzt.jiv.api.recipe.RecipeIngredientRole;
import eakerzt.jiv.common.util.MathUtil;
import eakerzt.jiv.gui.input.ClickableIngredientInternal;
import eakerzt.jiv.gui.input.IClickableIngredientInternal;
import eakerzt.jiv.gui.input.IDraggableIngredientInternal;
import eakerzt.jiv.gui.input.IRecipeFocusSource;
import eakerzt.jiv.gui.overlay.elements.IElement;
import eakerzt.jiv.gui.overlay.elements.IngredientElement;
import org.jspecify.annotations.Nullable;
import xyz.eaker.etlib.ui.core.Constraints;
import xyz.eaker.etlib.ui.core.Size;
import xyz.eaker.etlib.ui.core.UIElement;
import xyz.eaker.etlib.api.ui.GuiGraphicsCanvas;
import xyz.eaker.etlib.ui.render.IUICanvas;
import xyz.eaker.etlib.ui.render.ThemeSlot;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * Seamless left-ear {@link UIElement} attached to {@code WindowFrame.addLeftEar(...)}
 * displaying the crafting stations (catalysts) for the currently selected recipe category.
 */
public final class CraftingStationsEar extends UIElement implements IRecipeFocusSource {
	private static final int INGREDIENT_SIZE = 16;
	private static final int SLOT_BORDER = 1;
	private static final int EAR_PAD_LEFT = 5;
	private static final int EAR_PAD_TOP = 5;
	private static final int EAR_PAD_RIGHT = 4;
	private static final int EAR_PAD_BOTTOM = 5;

	private int mouseX = -1;
	private int mouseY = -1;
	private final IGuiHelper guiHelper;
	private final List<IRecipeSlotDrawable> recipeSlots = new ArrayList<>();
	private int columns = 0;
	private int rows = 0;
	private @Nullable IRecipeSlotDrawable lastHoveredSlot;

	public CraftingStationsEar(IGuiHelper guiHelper) {
		this.guiHelper = guiHelper;
		this.occupiesScreenSpace(true);
		this.visible(false);
	}

	public void updateStations(List<Consumer<IIngredientAcceptor<?>>> stations, int availableHeight) {
		this.recipeSlots.clear();
		this.lastHoveredSlot = null;

		int count = stations.size();
		if (count <= 0) {
			this.columns = 0;
			this.rows = 0;
			this.visible(false);
			markLayoutDirty();
			return;
		}

		int verticalChrome = EAR_PAD_TOP + EAR_PAD_BOTTOM + (2 * SLOT_BORDER);
		int maxPerCol = Math.max(1, (availableHeight - verticalChrome) / INGREDIENT_SIZE);
		int colCount = MathUtil.divideCeil(count, maxPerCol);
		int rowsPerCol = MathUtil.divideCeil(count, colCount);

		this.columns = colCount;
		this.rows = rowsPerCol;
		for (Consumer<IIngredientAcceptor<?>> station : stations) {
			IRecipeSlotDrawable slot = guiHelper.createRecipeSlotDrawable(
				RecipeIngredientRole.CRAFTING_STATION,
				station,
				Set.of(),
				0
			);
			this.recipeSlots.add(slot);
		}
		this.visible(true);
		markLayoutDirty();
	}

	public boolean isEmpty() {
		return recipeSlots.isEmpty();
	}

	@Override
	protected Size onMeasure(Constraints constraints) {
		if (recipeSlots.isEmpty() || columns <= 0 || rows <= 0) {
			return Size.ZERO;
		}
		int w = EAR_PAD_LEFT + EAR_PAD_RIGHT + (2 * SLOT_BORDER) + (columns * INGREDIENT_SIZE);
		int h = EAR_PAD_TOP + EAR_PAD_BOTTOM + (2 * SLOT_BORDER) + (rows * INGREDIENT_SIZE);
		return new Size(w, h);
	}

	@Override
	protected void onLayout(int globalX, int globalY) {
		if (rows <= 0) {
			return;
		}
		int slotsOriginX = globalRect.x() + EAR_PAD_LEFT + SLOT_BORDER;
		int slotsOriginY = globalRect.y() + EAR_PAD_TOP + SLOT_BORDER;
		for (int i = 0; i < recipeSlots.size(); i++) {
			int col = i / rows;
			int row = i % rows;
			recipeSlots.get(i).setPosition(
				slotsOriginX + col * INGREDIENT_SIZE,
				slotsOriginY + row * INGREDIENT_SIZE
			);
		}
	}

	public void setMousePosition(int mouseX, int mouseY) {
		this.mouseX = mouseX;
		this.mouseY = mouseY;
	}

	@Override
	protected void onRender(IUICanvas canvas) {
		if (recipeSlots.isEmpty() || !(canvas instanceof GuiGraphicsCanvas gg)) {
			this.lastHoveredSlot = null;
			return;
		}
		int x = globalRect.x();
		int y = globalRect.y();
		int w = globalRect.width();
		int h = globalRect.height();

		if (!canvas.drawThemed(ThemeSlot.LEFT_EAR, x, y, w, h, 0xFFFFFFFF)) {
			canvas.drawStandardPanel(x, y, w, h);
		}

		int recessX = x + EAR_PAD_LEFT;
		int recessY = y + EAR_PAD_TOP;
		int recessW = columns * INGREDIENT_SIZE + (2 * SLOT_BORDER);
		int recessH = rows * INGREDIENT_SIZE + (2 * SLOT_BORDER);
		if (!canvas.drawThemed(ThemeSlot.SLOT, recessX, recessY, recessW, recessH, 0xFFFFFFFF)) {
			canvas.drawBevelPanel(recessX, recessY, recessW, recessH, 0xFF8B8B8B, 0xFF373737, 0xFFFFFFFF, 0xFF373737);
		}

		IRecipeSlotDrawable hovered = null;
		for (IRecipeSlotDrawable slot : recipeSlots) {
			boolean over = slot.isMouseOver(mouseX, mouseY);
			if (over) {
				hovered = slot;
			}
			slot.draw(gg.raw(), over);
		}
		this.lastHoveredSlot = hovered;
	}

	public Optional<IRecipeSlotDrawable> getLastHoveredSlot() {
		return Optional.ofNullable(lastHoveredSlot);
	}

	private Stream<IRecipeSlotDrawable> getHovered(double mouseX, double mouseY) {
		if (!isVisible()) {
			return Stream.empty();
		}
		return recipeSlots.stream().filter(slot -> slot.isMouseOver(mouseX, mouseY));
	}

	public Optional<RecipeSlotUnderMouse> getSlotUnderMouse(double mouseX, double mouseY) {
		return getHovered(mouseX, mouseY)
			.findFirst()
			.map(slot -> new RecipeSlotUnderMouse(slot, 0, 0));
	}

	@Override
	public Stream<IClickableIngredientInternal<?>> getIngredientUnderMouse(double mouseX, double mouseY) {
		return getHovered(mouseX, mouseY)
			.map(slot -> slot.getDisplayedIngredient().map(i -> {
				IElement<?> element = new IngredientElement<>(i);
				return new ClickableIngredientInternal<>(element, slot::isMouseOver, false, true);
			}))
			.flatMap(Optional::stream);
	}

	@Override
	public Stream<IDraggableIngredientInternal<?>> getDraggableIngredientUnderMouse(double mouseX, double mouseY) {
		return Stream.empty();
	}
}
