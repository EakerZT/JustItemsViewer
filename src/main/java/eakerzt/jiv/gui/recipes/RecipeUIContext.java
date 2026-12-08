package eakerzt.jiv.gui.recipes;

import eakerzt.jiv.api.gui.builder.IRecipeUIContext;
import eakerzt.jiv.api.gui.buttons.RecipeButtonDirection;
import eakerzt.jiv.api.gui.drawable.IDrawable;
import eakerzt.jiv.api.gui.ingredient.IRecipeSlotDrawable;
import eakerzt.jiv.api.gui.widgets.IRecipeScreenExtension;
import eakerzt.jiv.api.gui.widgets.RecipeFluidSlotWidget;
import eakerzt.jiv.api.gui.widgets.RecipeFluidTankWidget;
import eakerzt.jiv.api.gui.widgets.RecipeSlotWidget;
import eakerzt.jiv.api.recipe.RecipeIngredientRole;
import net.minecraft.network.chat.FormattedText;
import xyz.eaker.etlib.ui.core.UIElement;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Standard implementation of {@link IRecipeUIContext} backed by a recipe layout's declared slots
 * and {@link JivRecipeUI} widget factories.
 */
public final class RecipeUIContext implements IRecipeUIContext {
	private final List<IRecipeSlotDrawable> slots;
	private final boolean shapeless;
	private final BiConsumer<Integer, Integer> onMoveButtons;
	private final Consumer<RecipeButtonDirection> onButtonDirection;
	private final Consumer<IRecipeScreenExtension> onAddScreenExtension;

	public RecipeUIContext(List<IRecipeSlotDrawable> slots, boolean shapeless) {
		this(slots, shapeless, (x, y) -> {}, dir -> {}, ext -> {});
	}

	public RecipeUIContext(
		List<IRecipeSlotDrawable> slots,
		boolean shapeless,
		BiConsumer<Integer, Integer> onMoveButtons,
		Consumer<RecipeButtonDirection> onButtonDirection
	) {
		this(slots, shapeless, onMoveButtons, onButtonDirection, ext -> {});
	}

	public RecipeUIContext(
		List<IRecipeSlotDrawable> slots,
		boolean shapeless,
		BiConsumer<Integer, Integer> onMoveButtons,
		Consumer<RecipeButtonDirection> onButtonDirection,
		Consumer<IRecipeScreenExtension> onAddScreenExtension
	) {
		this.slots = Collections.unmodifiableList(slots);
		this.shapeless = shapeless;
		this.onMoveButtons = Objects.requireNonNull(onMoveButtons, "onMoveButtons");
		this.onButtonDirection = Objects.requireNonNull(onButtonDirection, "onButtonDirection");
		this.onAddScreenExtension = Objects.requireNonNull(onAddScreenExtension, "onAddScreenExtension");
	}

	@Override
	public List<IRecipeSlotDrawable> slots() {
		return slots;
	}

	@Override
	public List<IRecipeSlotDrawable> slots(RecipeIngredientRole role) {
		return slots.stream().filter(s -> s.getRole() == role).toList();
	}

	@Override
	public Optional<IRecipeSlotDrawable> slotByName(String slotName) {
		Objects.requireNonNull(slotName, "slotName");
		return slots.stream().filter(s -> s.getSlotName().map(slotName::equals).orElse(false)).findFirst();
	}

	@Override
	public boolean isShapeless() {
		return shapeless;
	}

	@Override
	public RecipeSlotWidget slot(IRecipeSlotDrawable slot) {
		return JivRecipeUI.slot(Objects.requireNonNull(slot, "slot"));
	}

	@Override
	public UIElement outputSlot(IRecipeSlotDrawable slot) {
		return JivRecipeUI.outputSlot(Objects.requireNonNull(slot, "slot"));
	}

	@Override
	public RecipeFluidSlotWidget fluidSlot(IRecipeSlotDrawable slot) {
		return JivRecipeUI.fluidSlot(Objects.requireNonNull(slot, "slot"));
	}

	@Override
	public RecipeFluidTankWidget fluidTank(IRecipeSlotDrawable slot) {
		return JivRecipeUI.fluidTank(Objects.requireNonNull(slot, "slot"));
	}

	@Override
	public UIElement arrow() {
		return JivRecipeUI.arrow();
	}

	@Override
	public UIElement animatedArrow(int ticksPerCycle) {
		return JivRecipeUI.animatedArrow(ticksPerCycle);
	}

	@Override
	public UIElement animatedFlame(int ticksPerCycle) {
		return JivRecipeUI.animatedFlame(ticksPerCycle);
	}

	@Override
	public UIElement shapelessIcon() {
		return JivRecipeUI.shapelessIcon();
	}

	@Override
	public UIElement plusIcon() {
		return JivRecipeUI.plusIcon();
	}

	@Override
	public UIElement drawable(IDrawable drawable) {
		return JivRecipeUI.drawable(Objects.requireNonNull(drawable, "drawable"));
	}

	@Override
	public UIElement scrollableText(List<? extends FormattedText> lines, int width, int height) {
		return JivRecipeUI.scrollableText(lines, width, height);
	}

	@Override
	public UIElement scrollableSlotGrid(List<IRecipeSlotDrawable> slots, int columns, int visibleRows) {
		return JivRecipeUI.scrollableSlotGrid(slots, columns, visibleRows);
	}

	@Override
	public IRecipeUIContext moveRecipeButtons(int posX, int posY) {
		onMoveButtons.accept(posX, posY);
		return this;
	}

	@Override
	public IRecipeUIContext recipeButtonDirection(RecipeButtonDirection direction) {
		onButtonDirection.accept(Objects.requireNonNull(direction, "direction"));
		return this;
	}

	@Override
	public IRecipeUIContext addScreenExtension(IRecipeScreenExtension extension) {
		onAddScreenExtension.accept(Objects.requireNonNull(extension, "extension"));
		return this;
	}
}
