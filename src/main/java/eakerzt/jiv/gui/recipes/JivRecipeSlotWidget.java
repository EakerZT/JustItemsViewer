package eakerzt.jiv.gui.recipes;

import eakerzt.jiv.api.gui.ingredient.IRecipeSlotDrawable;
import eakerzt.jiv.api.gui.widgets.RecipeSlotWidget;
import eakerzt.jiv.library.gui.ingredients.RecipeSlot;
import xyz.eaker.etuilib.core.Rect;
import xyz.eaker.etuilib.neoforge.GuiGraphicsCanvas;
import xyz.eaker.etuilib.render.IUICanvas;

/**
 * Default internal {@link RecipeSlotWidget} implementation backed by {@link RecipeSlot#drawContents}
 * so {@code AbstractSlotWidget} owns themed background and hover highlights without double-drawing.
 */
public final class JivRecipeSlotWidget extends RecipeSlotWidget {
	public JivRecipeSlotWidget(IRecipeSlotDrawable slot) {
		super(slot, resolveDefaultWidth(slot), resolveDefaultHeight(slot));
	}

	@Override
	protected void syncSlotBounds(Rect inner) {
		super.syncSlotBounds(inner);
		syncRecipeSlotSize(slot, inner);
	}

	@Override
	protected void onRenderContent(IUICanvas canvas, Rect inner) {
		renderSlotContent(slot, canvas, inner);
	}

	static int resolveDefaultWidth(IRecipeSlotDrawable slot) {
		return slot instanceof RecipeSlot recipeSlot ? recipeSlot.getWidth() + 2 : 18;
	}

	static int resolveDefaultHeight(IRecipeSlotDrawable slot) {
		return slot instanceof RecipeSlot recipeSlot ? recipeSlot.getHeight() + 2 : 18;
	}

	static void syncRecipeSlotSize(IRecipeSlotDrawable slot, Rect inner) {
		if (slot instanceof RecipeSlot recipeSlot && inner.width() > 0 && inner.height() > 0) {
			recipeSlot.setSize(inner.width(), inner.height());
		}
	}

	static void renderSlotContent(IRecipeSlotDrawable slot, IUICanvas canvas, Rect inner) {
		if (!(canvas instanceof GuiGraphicsCanvas gg)) {
			return;
		}
		if (slot instanceof RecipeSlot recipeSlot) {
			recipeSlot.drawContents(gg.raw(), inner.x(), inner.y());
		} else {
			slot.draw(gg.raw(), false);
		}
	}
}
