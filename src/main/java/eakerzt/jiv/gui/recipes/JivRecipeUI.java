package eakerzt.jiv.gui.recipes;

import eakerzt.jiv.api.gui.drawable.IDrawable;
import eakerzt.jiv.api.gui.drawable.IDrawableAnimated;
import eakerzt.jiv.api.gui.drawable.IDrawableStatic;
import eakerzt.jiv.api.gui.ingredient.IRecipeSlotDrawable;
import eakerzt.jiv.api.gui.widgets.RecipeFluidSlotWidget;
import eakerzt.jiv.api.gui.widgets.RecipeFluidTankWidget;
import eakerzt.jiv.common.Internal;
import eakerzt.jiv.common.gui.elements.DrawableAnimated;
import eakerzt.jiv.common.gui.textures.Textures;
import eakerzt.jiv.gui.elements.JivThemeRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import xyz.eaker.etlib.ui.core.Align;
import xyz.eaker.etlib.ui.core.UIElement;
import xyz.eaker.etlib.ui.layout.ScrollView;
import xyz.eaker.etlib.api.ui.ETUI;

import java.util.List;

/**
 * Concise DSL building blocks for declarative JIV recipe UI trees built on {@code etlib}.
 */
public final class JivRecipeUI {
	private JivRecipeUI() {
	}

	/** Standard 18x18 themed recipe slot (or auto-sized to the wrapped slot's inner dimensions). */
	public static JivRecipeSlotWidget slot(IRecipeSlotDrawable slot) {
		return new JivRecipeSlotWidget(slot);
	}

	/** Capacity-free fluid slot that always fills the entire inner area. */
	public static RecipeFluidSlotWidget fluidSlot(IRecipeSlotDrawable slot) {
		return new JivFluidSlotWidget(slot);
	}

	/** Capacity-aware fluid tank that fills vertically according to {@code amount / capacity}. */
	public static RecipeFluidTankWidget fluidTank(IRecipeSlotDrawable slot) {
		return new JivFluidTankWidget(slot);
	}

	/** Wraps a JIV {@link IDrawable} as a non-interactive {@code etlib} element. */
	public static UIElement drawable(IDrawable drawable) {
		return ETUI.canvas(drawable.getWidth(), drawable.getHeight(), JivThemeRenderer.asDrawable(drawable))
			.hitTestable(false);
	}

	/**
	 * Standard 26x26 large output slot: a 26x26 background frame wrapping a centered 18x18
	 * background-less {@link JivRecipeSlotWidget} so hover highlights and badges stay aligned
	 * to the inner 16x16 item.
	 */
	public static UIElement outputSlot(IRecipeSlotDrawable slot) {
		JivRecipeSlotWidget inner = new JivRecipeSlotWidget(slot);
		inner.showBackground(false);
		return ETUI.stack(s -> s.align(Align.CENTER), inner)
			.size(26, 26)
			.background(JivThemeRenderer.asDrawable(Internal.getTextures().getOutputSlot()));
	}

	/** Static recipe arrow (22x16). */
	public static UIElement arrow() {
		IDrawable arrow = Internal.getTextures().getRecipeArrow();
		return ETUI.canvas(arrow.getWidth(), arrow.getHeight(), JivThemeRenderer.asDrawable(arrow))
			.hitTestable(false);
	}

	/** Animated recipe progress arrow filling left-to-right over {@code ticksPerCycle}. */
	public static UIElement animatedArrow(int ticksPerCycle) {
		Textures textures = Internal.getTextures();
		IDrawableStatic empty = textures.getRecipeArrow();
		IDrawableAnimated filled = new DrawableAnimated(
			textures.getRecipeArrowFilled(),
			Math.max(1, ticksPerCycle),
			IDrawableAnimated.StartDirection.LEFT,
			false
		);
		return ETUI.canvas(empty.getWidth(), empty.getHeight(), (canvas, rect) -> {
			JivThemeRenderer.asDrawable(empty).draw(canvas, rect);
			JivThemeRenderer.asDrawable(filled).draw(canvas, rect);
		}).hitTestable(false);
	}

	/** Animated furnace flame burning top-to-bottom over {@code ticksPerCycle}. */
	public static UIElement animatedFlame(int ticksPerCycle) {
		Textures textures = Internal.getTextures();
		IDrawableStatic empty = textures.getFlameEmptyIcon();
		IDrawableAnimated filled = new DrawableAnimated(
			textures.getFlameIcon(),
			Math.max(1, ticksPerCycle),
			IDrawableAnimated.StartDirection.TOP,
			true
		);
		return ETUI.canvas(empty.getWidth(), empty.getHeight(), (canvas, rect) -> {
			JivThemeRenderer.asDrawable(empty).draw(canvas, rect);
			JivThemeRenderer.asDrawable(filled).draw(canvas, rect);
		}).hitTestable(false);
	}

	/** Shapeless crafting icon with standard tooltip. */
	public static UIElement shapelessIcon() {
		IDrawable icon = Internal.getTextures().getShapelessIcon();
		return ETUI.canvas(icon.getWidth(), icon.getHeight(), JivThemeRenderer.asDrawable(icon))
			.hitTestable(true)
			.richTooltip(() -> List.of(Component.translatable("jiv.tooltip.shapeless.recipe")));
	}

	/** Static '+' icon (13x13, used by anvil / smithing / grindstone). */
	public static UIElement plusIcon() {
		IDrawable plus = Internal.getTextures().getRecipePlusSign();
		return ETUI.canvas(plus.getWidth(), plus.getHeight(), JivThemeRenderer.asDrawable(plus))
			.hitTestable(false);
	}

	/** Scrollable wrapped rich-text box with automatic scrollbar. */
	public static UIElement scrollableText(List<? extends FormattedText> lines, int width, int height) {
		int scrollBarW = 8;
		int contentW = Math.max(16, width - scrollBarW - 2);
		UIElement[] labels = lines.stream()
			.map(line -> ETUI.richLabel(line).wrap(true).width(contentW))
			.toArray(UIElement[]::new);
		ScrollView scrollView = ETUI.scrollView(
			sv -> sv.scrollStep(10).size(contentW, height),
			ETUI.column(c -> c.gap(2).width(contentW), labels)
		);
		return ETUI.row(r -> r.gap(2),
			scrollView,
			ETUI.scrollBar(scrollView).height(height).visibleWhen(scrollView::canScroll)
		).size(width, height);
	}

	/** Scrollable slot grid with automatic scrollbar. */
	public static UIElement scrollableSlotGrid(List<IRecipeSlotDrawable> slots, int columns, int visibleRows) {
		int cols = Math.max(1, columns);
		int rows = Math.max(1, visibleRows);
		int gridW = cols * 18;
		int viewH = rows * 18;
		UIElement[] widgets = slots.stream().map(JivRecipeUI::slot).toArray(UIElement[]::new);
		ScrollView scrollView = ETUI.scrollView(
			sv -> sv.scrollStep(18).size(gridW, viewH),
			ETUI.grid(g -> g.columns(cols).cellSize(18, 18), widgets)
		);
		return ETUI.row(r -> r.gap(2),
			scrollView,
			ETUI.scrollBar(scrollView).height(viewH).visibleWhen(scrollView::canScroll)
		);
	}
}
