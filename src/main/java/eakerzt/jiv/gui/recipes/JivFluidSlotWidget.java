package eakerzt.jiv.gui.recipes;

import eakerzt.jiv.api.gui.drawable.TilingDirection;
import eakerzt.jiv.api.gui.ingredient.IRecipeSlotDrawable;
import eakerzt.jiv.api.gui.widgets.RecipeFluidSlotWidget;
import eakerzt.jiv.library.gui.ingredients.RecipeSlot;
import xyz.eaker.etlib.ui.core.Rect;
import xyz.eaker.etlib.ui.render.IUICanvas;
import xyz.eaker.etlib.ui.render.ThemeSlot;

import java.util.Objects;

/**
 * Capacity-free fluid slot widget: always renders the fluid filling the entire inner slot area
 * regardless of fluid amount, with compact amount text enabled by default.
 */
public final class JivFluidSlotWidget extends RecipeFluidSlotWidget {
	private boolean showFluidAmount = true;
	private TilingDirection tilingDirection = TilingDirection.UP_RIGHT;
	private int configuredInnerW = -1;
	private int configuredInnerH = -1;
	private boolean configDirty = true;

	public JivFluidSlotWidget(IRecipeSlotDrawable slot) {
		super(slot, JivRecipeSlotWidget.resolveDefaultWidth(slot), JivRecipeSlotWidget.resolveDefaultHeight(slot));
		backgroundThemeSlot(ThemeSlot.FLUID_SLOT);
		applyFluidConfig(Math.max(1, this.defaultWidth - 2), Math.max(1, this.defaultHeight - 2));
	}

	@Override
	public RecipeFluidSlotWidget showFluidAmount(boolean show) {
		this.showFluidAmount = show;
		if (slot instanceof RecipeSlot recipeSlot) {
			recipeSlot.setShowFluidAmount(show);
		}
		return this;
	}

	@Override
	public RecipeFluidSlotWidget tilingDirection(TilingDirection tilingDirection) {
		this.tilingDirection = Objects.requireNonNull(tilingDirection, "tilingDirection");
		this.configDirty = true;
		applyFluidConfig(currentInnerWidth(), currentInnerHeight());
		return this;
	}

	@Override
	public RecipeFluidSlotWidget size(int w, int h) {
		super.size(w, h);
		this.configDirty = true;
		applyFluidConfig(Math.max(1, w - 2), Math.max(1, h - 2));
		return this;
	}

	@Override
	protected void syncSlotBounds(Rect inner) {
		if (inner.width() > 0 && inner.height() > 0) {
			applyFluidConfig(inner.width(), inner.height());
		}
		super.syncSlotBounds(inner);
		JivRecipeSlotWidget.syncRecipeSlotSize(slot, inner);
	}

	@Override
	protected void onRenderContent(IUICanvas canvas, Rect inner) {
		JivRecipeSlotWidget.renderSlotContent(slot, canvas, inner);
	}

	private int currentInnerWidth() {
		return configuredInnerW > 0 ? configuredInnerW : Math.max(1, defaultWidth - 2);
	}

	private int currentInnerHeight() {
		return configuredInnerH > 0 ? configuredInnerH : Math.max(1, defaultHeight - 2);
	}

	private void applyFluidConfig(int innerW, int innerH) {
		if (!configDirty && innerW == configuredInnerW && innerH == configuredInnerH) {
			return;
		}
		this.configuredInnerW = innerW;
		this.configuredInnerH = innerH;
		this.configDirty = false;
		if (slot instanceof RecipeSlot recipeSlot) {
			recipeSlot.setShowFluidAmount(showFluidAmount);
			recipeSlot.configureFluidSlot(innerW, innerH, tilingDirection);
		}
	}
}
