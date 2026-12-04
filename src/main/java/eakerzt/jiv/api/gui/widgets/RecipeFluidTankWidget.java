package eakerzt.jiv.api.gui.widgets;

import eakerzt.jiv.api.gui.drawable.TilingDirection;
import eakerzt.jiv.api.gui.ingredient.IRecipeSlotDrawable;

/**
 * Capacity-aware fluid tank widget obtained from {@code IRecipeUIContext#fluidTank}.
 *
 * <p>Renders the displayed fluid scaled vertically by {@code amount / capacity} from the bottom up,
 * and automatically keeps the fluid renderer dimensions synchronized with the widget's inner rect
 * when resized via {@link #size(int, int)}.
 */
public abstract class RecipeFluidTankWidget extends RecipeSlotWidget {
	protected RecipeFluidTankWidget(IRecipeSlotDrawable slot, int defaultWidth, int defaultHeight) {
		super(slot, defaultWidth, defaultHeight);
	}

	/**
	 * Sets the maximum tank capacity used to compute the fill ratio and capacity tooltip.
	 * Must be {@code > 0}. Defaults to {@code 1000} (1 bucket).
	 */
	public abstract RecipeFluidTankWidget capacity(long capacity);

	/**
	 * Controls whether the tooltip includes the tank capacity (e.g. {@code 500 / 1,000 mB})
	 * or only the fluid amount. Defaults to {@code true}.
	 */
	public abstract RecipeFluidTankWidget showCapacity(boolean showCapacity);

	/**
	 * Enables or disables the compact fluid amount label at the bottom-right corner of the tank.
	 * Defaults to {@code false}.
	 */
	public abstract RecipeFluidTankWidget showFluidAmount(boolean show);

	/**
	 * Controls which corner the tiled fluid texture aligns to. Defaults to {@link TilingDirection#UP_RIGHT}.
	 */
	public abstract RecipeFluidTankWidget tilingDirection(TilingDirection tilingDirection);

	@Override
	public RecipeFluidTankWidget size(int w, int h) {
		super.size(w, h);
		return this;
	}
}
