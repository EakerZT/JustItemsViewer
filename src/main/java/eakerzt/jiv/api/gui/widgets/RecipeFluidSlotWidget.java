package eakerzt.jiv.api.gui.widgets;

import eakerzt.jiv.api.gui.drawable.TilingDirection;
import eakerzt.jiv.api.gui.ingredient.IRecipeSlotDrawable;

/**
 * Capacity-free fluid recipe slot widget obtained from {@code IRecipeUIContext#fluidSlot}.
 *
 * <p>Always renders the displayed fluid filling the entire inner slot area regardless of fluid
 * amount, shows fluid amount in the tooltip without a capacity denominator, and displays a compact
 * amount badge by default.
 */
public abstract class RecipeFluidSlotWidget extends RecipeSlotWidget {
	protected RecipeFluidSlotWidget(IRecipeSlotDrawable slot, int defaultWidth, int defaultHeight) {
		super(slot, defaultWidth, defaultHeight);
	}

	/**
	 * Enables or disables the compact fluid amount label at the bottom-right corner of the slot.
	 * Defaults to {@code true}.
	 */
	public abstract RecipeFluidSlotWidget showFluidAmount(boolean show);

	/**
	 * Controls which corner the tiled fluid texture aligns to. Defaults to {@link TilingDirection#UP_RIGHT}.
	 */
	public abstract RecipeFluidSlotWidget tilingDirection(TilingDirection tilingDirection);

	@Override
	public RecipeFluidSlotWidget size(int w, int h) {
		super.size(w, h);
		return this;
	}
}
