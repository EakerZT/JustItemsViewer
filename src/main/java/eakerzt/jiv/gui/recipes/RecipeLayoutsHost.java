package eakerzt.jiv.gui.recipes;

import eakerzt.jiv.api.gui.IRecipeLayoutDrawable;
import eakerzt.jiv.common.util.ImmutableRect2i;
import eakerzt.jiv.library.gui.recipes.RecipeLayout;
import net.minecraft.client.renderer.Rect2i;
import org.jspecify.annotations.Nullable;
import xyz.eaker.etuilib.core.Constraints;
import xyz.eaker.etuilib.core.Size;
import xyz.eaker.etuilib.core.UIElement;
import xyz.eaker.etuilib.neoforge.GuiGraphicsCanvas;
import xyz.eaker.etuilib.render.IUICanvas;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * {@link UIElement} host inside {@code RecipesGui}'s {@code WindowFrame} body
 * that mounts declarative {@link RecipeCardElement} trees and binds legacy {@link RecipeGuiLayouts}
 * to its computed {@link #globalRect}.
 */
public final class RecipeLayoutsHost extends UIElement {
	private int mouseX = -1;
	private int mouseY = -1;
	private final RecipeGuiLayouts layouts;
	private final List<RecipeCardElement> declarativeCards = new ArrayList<>();
	private int minWidth;
	private int targetHeight;
	private int recipesPerPage = 1;
	private @Nullable IRecipeLayoutDrawable<?> lastHoveredLayout;

	public RecipeLayoutsHost(RecipeGuiLayouts layouts, int minWidth, int targetHeight) {
		this.layouts = layouts;
		this.minWidth = minWidth;
		this.targetHeight = targetHeight;
		this.hitTestable(false);
	}

	public void syncDeclarativeCards() {
		for (RecipeCardElement card : declarativeCards) {
			removeChild(card);
		}
		declarativeCards.clear();
		for (IRecipeLayoutWithButtons<?> entry : layouts.getRecipeLayoutsWithButtons()) {
			if (entry.getRecipeLayout() instanceof RecipeLayout<?> rl) {
				UIElement ui = rl.getDeclarativeUI();
				if (ui != null) {
					RecipeCardElement card = new RecipeCardElement(rl, ui, rl.getBorderPadding());
					declarativeCards.add(card);
					addChild(card);
				}
			}
		}
		markLayoutDirty();
	}

	public void updateDimensions(int minWidth, int targetHeight, int recipesPerPage) {
		this.minWidth = Math.max(0, minWidth);
		this.targetHeight = Math.max(0, targetHeight);
		this.recipesPerPage = Math.max(1, recipesPerPage);
		markLayoutDirty();
	}

	@Override
	protected Size onMeasure(Constraints constraints) {
		int desiredW = Math.max(minWidth, layouts.getWidth());
		Constraints loose = Constraints.loose(desiredW, Math.max(0, targetHeight));
		for (RecipeCardElement card : declarativeCards) {
			card.measure(loose);
		}
		return new Size(desiredW, targetHeight);
	}

	@Override
	protected void onLayout(int globalX, int globalY) {
		ImmutableRect2i rect = new ImmutableRect2i(
			globalRect.x(),
			globalRect.y(),
			globalRect.width(),
			globalRect.height()
		);
		layouts.updateLayout(rect, recipesPerPage);
		for (RecipeCardElement card : declarativeCards) {
			Rect2i border = card.recipeLayout().getRectWithBorder();
			card.measure(Constraints.tight(border.getWidth(), border.getHeight()));
			card.layout(
				border.getX() - globalRect.x(),
				border.getY() - globalRect.y(),
				globalRect.x(),
				globalRect.y()
			);
		}
	}

	public void setMousePosition(int mouseX, int mouseY) {
		this.mouseX = mouseX;
		this.mouseY = mouseY;
	}

	@Override
	protected void renderChildren(IUICanvas canvas) {
		super.renderChildren(canvas);
		if (!(canvas instanceof GuiGraphicsCanvas gg)) {
			this.lastHoveredLayout = null;
			return;
		}
		this.lastHoveredLayout = layouts.draw(gg.raw(), mouseX, mouseY).orElse(null);
	}

	public Optional<IRecipeLayoutDrawable<?>> getLastHoveredLayout() {
		return Optional.ofNullable(lastHoveredLayout);
	}
}
