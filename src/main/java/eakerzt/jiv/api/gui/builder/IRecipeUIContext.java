package eakerzt.jiv.api.gui.builder;

import eakerzt.jiv.api.gui.buttons.RecipeButtonDirection;
import eakerzt.jiv.api.gui.drawable.IDrawable;
import eakerzt.jiv.api.gui.ingredient.IRecipeSlotDrawable;
import eakerzt.jiv.api.gui.widgets.IRecipeScreenExtension;
import eakerzt.jiv.api.gui.widgets.RecipeFluidSlotWidget;
import eakerzt.jiv.api.gui.widgets.RecipeFluidTankWidget;
import eakerzt.jiv.api.gui.widgets.RecipeSlotWidget;
import eakerzt.jiv.api.recipe.RecipeIngredientRole;
import net.minecraft.network.chat.FormattedText;
import org.jetbrains.annotations.ApiStatus;
import xyz.eaker.etuilib.core.UIElement;

import java.util.List;
import java.util.Optional;

/**
 * Context passed to {@code IRecipeCategory#buildRecipeUI} to look up declared recipe slots
 * and construct {@code et-uilib} recipe widgets without depending on internal JIV classes.
 */
@ApiStatus.NonExtendable
public interface IRecipeUIContext {
	List<IRecipeSlotDrawable> slots();

	List<IRecipeSlotDrawable> slots(RecipeIngredientRole role);

	Optional<IRecipeSlotDrawable> slotByName(String slotName);

	boolean isShapeless();

	// --- Slot widgets ---

	/** Standard themed recipe slot wrapping {@code slot}. */
	RecipeSlotWidget slot(IRecipeSlotDrawable slot);

	/** Standard themed recipe slot for the named slot. Throws {@link IllegalArgumentException} if missing. */
	default RecipeSlotWidget slot(String slotName) {
		return findSlot(slotName).orElseThrow(() -> new IllegalArgumentException("Unknown recipe slot: " + slotName));
	}

	/** Optional variant of {@link #slot(String)}. */
	default Optional<RecipeSlotWidget> findSlot(String slotName) {
		return slotByName(slotName).map(this::slot);
	}

	/** Semantic alias of {@link #slot(IRecipeSlotDrawable)} for item slots. */
	default RecipeSlotWidget itemSlot(IRecipeSlotDrawable slot) {
		return slot(slot);
	}

	/** Semantic alias of {@link #slot(String)} for item slots. */
	default RecipeSlotWidget itemSlot(String slotName) {
		return slot(slotName);
	}

	/** Optional variant of {@link #itemSlot(String)}. */
	default Optional<RecipeSlotWidget> findItemSlot(String slotName) {
		return findSlot(slotName);
	}

	/** Standard 26x26 large output slot wrapping a centered 18x18 slot. */
	UIElement outputSlot(IRecipeSlotDrawable slot);

	/** Standard 26x26 large output slot for the named slot. Throws {@link IllegalArgumentException} if missing. */
	default UIElement outputSlot(String slotName) {
		return findOutputSlot(slotName).orElseThrow(() -> new IllegalArgumentException("Unknown recipe slot: " + slotName));
	}

	/** Optional variant of {@link #outputSlot(String)}. */
	default Optional<UIElement> findOutputSlot(String slotName) {
		return slotByName(slotName).map(this::outputSlot);
	}

	/**
	 * Capacity-free fluid slot: always fills the entire inner area regardless of fluid amount,
	 * shows fluid amount without a capacity denominator in its tooltip, and displays a compact
	 * amount badge by default.
	 */
	RecipeFluidSlotWidget fluidSlot(IRecipeSlotDrawable slot);

	/** Capacity-free fluid slot for the named slot. Throws {@link IllegalArgumentException} if missing. */
	default RecipeFluidSlotWidget fluidSlot(String slotName) {
		return findFluidSlot(slotName).orElseThrow(() -> new IllegalArgumentException("Unknown recipe slot: " + slotName));
	}

	/** Optional variant of {@link #fluidSlot(String)}. */
	default Optional<RecipeFluidSlotWidget> findFluidSlot(String slotName) {
		return slotByName(slotName).map(this::fluidSlot);
	}

	/**
	 * Capacity-aware fluid tank: scales rendered fluid height by {@code amount / capacity} from
	 * the bottom up. Defaults to 1000 mB capacity and shows capacity in its tooltip.
	 */
	RecipeFluidTankWidget fluidTank(IRecipeSlotDrawable slot);

	/** Capacity-aware fluid tank for the named slot. Throws {@link IllegalArgumentException} if missing. */
	default RecipeFluidTankWidget fluidTank(String slotName) {
		return findFluidTank(slotName).orElseThrow(() -> new IllegalArgumentException("Unknown recipe slot: " + slotName));
	}

	/** Capacity-aware fluid tank for the named slot with an explicit {@code capacity}. */
	default RecipeFluidTankWidget fluidTank(String slotName, long capacity) {
		return fluidTank(slotName).capacity(capacity);
	}

	/** Optional variant of {@link #fluidTank(String)}. */
	default Optional<RecipeFluidTankWidget> findFluidTank(String slotName) {
		return slotByName(slotName).map(this::fluidTank);
	}

	// --- Common recipe decorations ---

	/** Static recipe arrow (22x16). */
	UIElement arrow();

	/** Animated recipe progress arrow filling left-to-right over {@code ticksPerCycle}. */
	UIElement animatedArrow(int ticksPerCycle);

	/** Animated furnace flame burning top-to-bottom over {@code ticksPerCycle}. */
	UIElement animatedFlame(int ticksPerCycle);

	/** Shapeless crafting icon with standard tooltip. */
	UIElement shapelessIcon();

	/** Static '+' icon (13x13). */
	UIElement plusIcon();

	/** Wraps a JIV {@link IDrawable} as a non-interactive {@link UIElement}. */
	UIElement drawable(IDrawable drawable);

	/** Scrollable wrapped rich-text box with automatic scrollbar. */
	UIElement scrollableText(List<? extends FormattedText> lines, int width, int height);

	/** Scrollable slot grid with automatic scrollbar. */
	UIElement scrollableSlotGrid(List<IRecipeSlotDrawable> slots, int columns, int visibleRows);

	/** Scrollable slot grid for all slots matching {@code role}. */
	default UIElement scrollableSlotGrid(RecipeIngredientRole role, int columns, int visibleRows) {
		return scrollableSlotGrid(slots(role), columns, visibleRows);
	}

	// --- Recipe side button group (transfer, bookmark, plugin buttons) ---

	/**
	 * Moves the anchor of the recipe side button group (transfer, bookmark, and plugin buttons)
	 * relative to the recipe content origin.
	 */
	IRecipeUIContext moveRecipeButtons(int posX, int posY);

	/**
	 * Sets the growth direction of the recipe side button group. Defaults to {@link RecipeButtonDirection#UP}.
	 */
	IRecipeUIContext recipeButtonDirection(RecipeButtonDirection direction);

	/**
	 * Convenience method to set both the anchor position and growth direction of the recipe side button group.
	 */
	default IRecipeUIContext recipeButtons(int posX, int posY, RecipeButtonDirection direction) {
		return moveRecipeButtons(posX, posY).recipeButtonDirection(direction);
	}

	/**
	 * Registers a recipe-screen extension (custom title, left/right side panels, exclusion areas,
	 * or direct pointer capture) without requiring legacy {@code createRecipeExtras}.
	 */
	IRecipeUIContext addScreenExtension(IRecipeScreenExtension extension);
}
