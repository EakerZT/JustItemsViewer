package eakerzt.jiv.api.gui.widgets;

import eakerzt.jiv.api.gui.ingredient.IRecipeSlotDrawable;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
import xyz.eaker.etuilib.core.Constraints;
import xyz.eaker.etuilib.core.Rect;
import xyz.eaker.etuilib.core.Size;
import xyz.eaker.etuilib.neoforge.GuiGraphicsCanvas;
import xyz.eaker.etuilib.render.IUICanvas;
import xyz.eaker.etuilib.widget.AbstractSlotWidget;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Extendable {@code et-uilib} base widget wrapping a JIV {@link IRecipeSlotDrawable}.
 *
 * <p>Third-party mods may subclass this widget to build custom recipe slot visuals (for example
 * custom energy, gas, or themed frames) while automatically participating in JIV recipe card
 * coordinate synchronization, R/U lookups, hover highlights, and interactive tooltips.
 */
public class RecipeSlotWidget extends AbstractSlotWidget {
	protected final IRecipeSlotDrawable slot;
	protected final int defaultWidth;
	protected final int defaultHeight;
	private @Nullable Supplier<Rect> recipeOriginSupplier;

	public RecipeSlotWidget(IRecipeSlotDrawable slot) {
		this(slot, 18, 18);
	}

	protected RecipeSlotWidget(IRecipeSlotDrawable slot, int defaultWidth, int defaultHeight) {
		this.slot = Objects.requireNonNull(slot, "slot");
		this.defaultWidth = Math.max(2, defaultWidth);
		this.defaultHeight = Math.max(2, defaultHeight);
		super.size(this.defaultWidth, this.defaultHeight);
	}

	public final IRecipeSlotDrawable slot() {
		return slot;
	}

	@ApiStatus.Internal
	public final void bindRecipeOrigin(@Nullable Supplier<Rect> originSupplier) {
		this.recipeOriginSupplier = originSupplier;
	}

	protected final Rect recipeOrigin() {
		Rect origin = recipeOriginSupplier != null ? recipeOriginSupplier.get() : Rect.ZERO;
		return origin != null ? origin : Rect.ZERO;
	}

	/**
	 * Synchronizes the underlying {@link IRecipeSlotDrawable} position relative to the owning
	 * recipe card origin. Subclasses overriding {@link #onLayout(int, int)} should call
	 * {@code super.onLayout(globalX, globalY)} to preserve hit-testing and tooltip alignment.
	 */
	protected void syncSlotBounds(Rect inner) {
		Rect origin = recipeOrigin();
		slot.setPosition(inner.x() - origin.x(), inner.y() - origin.y());
	}

	@Override
	public RecipeSlotWidget size(int w, int h) {
		super.size(w, h);
		return this;
	}

	@Override
	protected Size onMeasure(Constraints constraints) {
		return new Size(defaultWidth, defaultHeight);
	}

	@Override
	protected void onLayout(int globalX, int globalY) {
		super.onLayout(globalX, globalY);
		syncSlotBounds(innerRect());
	}

	@Override
	protected void onRenderContent(IUICanvas canvas, Rect inner) {
		if (canvas instanceof GuiGraphicsCanvas gg) {
			slot.draw(gg.raw(), false);
		}
	}

	@Override
	public @Nullable Object hoveredResource() {
		return slot.getDisplayedIngredient().orElse(null);
	}
}
