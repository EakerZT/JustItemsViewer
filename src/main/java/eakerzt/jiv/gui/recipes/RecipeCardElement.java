package eakerzt.jiv.gui.recipes;

import eakerzt.jiv.api.gui.IRecipeLayoutDrawable;
import eakerzt.jiv.api.gui.drawable.IScalableDrawable;
import eakerzt.jiv.api.gui.widgets.RecipeSlotWidget;
import eakerzt.jiv.common.Internal;
import xyz.eaker.etuilib.core.Constraints;
import xyz.eaker.etuilib.core.Rect;
import xyz.eaker.etuilib.core.Size;
import xyz.eaker.etuilib.core.UIElement;
import xyz.eaker.etuilib.neoforge.GuiGraphicsCanvas;
import xyz.eaker.etuilib.render.IUICanvas;

/**
 * Unified {@code et-uilib} card container for a single recipe built via {@code IRecipeCategory#buildRecipeUI}.
 *
 * <p>Draws the recipe border frame around the category's {@link UIElement}, binds all nested
 * {@link JivRecipeSlotWidget} instances to the card's inner origin, and keeps the underlying
 * {@link IRecipeLayoutDrawable} position synchronized on every layout pass.
 */
public final class RecipeCardElement extends UIElement {
	private final IRecipeLayoutDrawable<?> recipeLayout;
	private final UIElement content;
	private final int borderPadding;

	public RecipeCardElement(IRecipeLayoutDrawable<?> recipeLayout, UIElement content, int borderPadding) {
		this.recipeLayout = recipeLayout;
		this.content = content;
		this.borderPadding = Math.max(0, borderPadding);
		padding(this.borderPadding);
		hitTestable(false);
		addChild(content);
		bindSlotsRecursive(content);
	}

	private void bindSlotsRecursive(UIElement node) {
		if (node instanceof RecipeSlotWidget slotWidget) {
			slotWidget.bindRecipeOrigin(this::contentOrigin);
		}
		for (UIElement child : node.children()) {
			bindSlotsRecursive(child);
		}
	}

	private Rect contentOrigin() {
		return content.globalRect();
	}

	public IRecipeLayoutDrawable<?> recipeLayout() {
		return recipeLayout;
	}

	public UIElement content() {
		return content;
	}

	@Override
	protected Size onMeasure(Constraints constraints) {
		Constraints inner = constraints.deflate(padding);
		Size s = content.measure(inner);
		return new Size(s.width() + padding.horizontal(), s.height() + padding.vertical());
	}

	@Override
	protected void onLayout(int globalX, int globalY) {
		super.onLayout(globalX, globalY);
		Rect origin = content.globalRect();
		recipeLayout.setPosition(origin.x(), origin.y());
	}

	@Override
	protected void onRender(IUICanvas canvas) {
		if (canvas instanceof GuiGraphicsCanvas gg) {
			IScalableDrawable bg = Internal.getTextures().getRecipeBackground();
			bg.draw(gg.raw(), globalRect.x(), globalRect.y(), globalRect.width(), globalRect.height());
		}
	}
}
