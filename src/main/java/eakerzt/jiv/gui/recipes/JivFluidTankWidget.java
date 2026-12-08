package eakerzt.jiv.gui.recipes;

import com.google.common.base.Preconditions;
import eakerzt.jiv.api.gui.drawable.TilingDirection;
import eakerzt.jiv.api.gui.ingredient.IRecipeSlotDrawable;
import eakerzt.jiv.api.gui.widgets.RecipeFluidTankWidget;
import eakerzt.jiv.library.gui.ingredients.RecipeSlot;
import xyz.eaker.etlib.ui.core.Rect;
import xyz.eaker.etlib.ui.render.IUICanvas;

import java.util.Objects;

/**
 * Capacity-aware fluid tank widget: scales rendered fluid height by {@code amount / capacity}
 * from the bottom up and synchronizes renderer dimensions with the widget's inner rect.
 */
public final class JivFluidTankWidget extends RecipeFluidTankWidget {
	private static final long DEFAULT_CAPACITY = 1000L;

	private long capacity = DEFAULT_CAPACITY;
	private boolean showCapacity = true;
	private boolean showFluidAmount = false;
	private TilingDirection tilingDirection = TilingDirection.UP_RIGHT;
	private int configuredInnerW = -1;
	private int configuredInnerH = -1;
	private boolean configDirty = true;

	public JivFluidTankWidget(IRecipeSlotDrawable slot) {
		super(slot, JivRecipeSlotWidget.resolveDefaultWidth(slot), JivRecipeSlotWidget.resolveDefaultHeight(slot));
		applyFluidConfig(Math.max(1, this.defaultWidth - 2), Math.max(1, this.defaultHeight - 2));
	}

	@Override
	public RecipeFluidTankWidget capacity(long capacity) {
		Preconditions.checkArgument(capacity > 0, "capacity must be > 0");
		this.capacity = capacity;
		this.configDirty = true;
		applyFluidConfig(currentInnerWidth(), currentInnerHeight());
		return this;
	}

	@Override
	public RecipeFluidTankWidget showCapacity(boolean showCapacity) {
		this.showCapacity = showCapacity;
		this.configDirty = true;
		applyFluidConfig(currentInnerWidth(), currentInnerHeight());
		return this;
	}

	@Override
	public RecipeFluidTankWidget showFluidAmount(boolean show) {
		this.showFluidAmount = show;
		if (slot instanceof RecipeSlot recipeSlot) {
			recipeSlot.setShowFluidAmount(show);
		}
		return this;
	}

	@Override
	public RecipeFluidTankWidget tilingDirection(TilingDirection tilingDirection) {
		this.tilingDirection = Objects.requireNonNull(tilingDirection, "tilingDirection");
		this.configDirty = true;
		applyFluidConfig(currentInnerWidth(), currentInnerHeight());
		return this;
	}

	@Override
	public RecipeFluidTankWidget size(int w, int h) {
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
			recipeSlot.configureFluidTank(capacity, showCapacity, innerW, innerH, tilingDirection);
		}
	}
}
