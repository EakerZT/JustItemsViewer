package eakerzt.jiv.gui.recipes;

import eakerzt.jiv.api.gui.ingredient.IRecipeSlotDrawable;
import eakerzt.jiv.library.gui.ingredients.RecipeSlot;
import org.jspecify.annotations.Nullable;
import xyz.eaker.etuilib.core.Rect;
import xyz.eaker.etuilib.neoforge.GuiGraphicsCanvas;
import xyz.eaker.etuilib.render.IUICanvas;
import xyz.eaker.etuilib.widget.AbstractSlotWidget;

import java.util.function.Supplier;

/**
 * {@code et-uilib} slot widget wrapping a JIV {@link IRecipeSlotDrawable}.
 *
 * <p>{@link AbstractSlotWidget} owns the themed recessed background and MC dual-layer hover
 * highlight; {@link RecipeSlot#drawContents} renders the cycling ingredient, custom overlay,
 * fluid amount, non-consumed/chance decorations, and multi-candidate badge.
 *
 * <p>On layout, the wrapped {@link IRecipeSlotDrawable} position is synchronized relative to
 * its owning {@link RecipeCardElement} origin so hit-testing, R/U lookups, recipe transfer
 * highlights, and Shift-pinned interactive tooltips remain pixel-accurate.
 */
public final class JivRecipeSlotWidget extends AbstractSlotWidget {
	private final IRecipeSlotDrawable slot;
	private @Nullable Supplier<Rect> recipeOriginSupplier;

	public JivRecipeSlotWidget(IRecipeSlotDrawable slot) {
		this.slot = slot;
	}

	public IRecipeSlotDrawable slot() {
		return slot;
	}

	void bindRecipeOrigin(@Nullable Supplier<Rect> originSupplier) {
		this.recipeOriginSupplier = originSupplier;
	}

	@Override
	protected void onLayout(int globalX, int globalY) {
		super.onLayout(globalX, globalY);
		Rect inner = innerRect();
		Rect origin = recipeOriginSupplier != null ? recipeOriginSupplier.get() : Rect.ZERO;
		if (origin == null) {
			origin = Rect.ZERO;
		}
		slot.setPosition(inner.x() - origin.x(), inner.y() - origin.y());
	}

	@Override
	protected void onRenderContent(IUICanvas canvas, Rect inner) {
		if (!(canvas instanceof GuiGraphicsCanvas gg)) {
			return;
		}
		if (slot instanceof RecipeSlot recipeSlot) {
			recipeSlot.drawContents(gg.raw(), inner.x(), inner.y());
		} else {
			slot.draw(gg.raw(), false);
		}
	}

	@Override
	public @Nullable Object hoveredResource() {
		return slot.getDisplayedIngredient().orElse(null);
	}
}
