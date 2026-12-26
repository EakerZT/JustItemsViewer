package eakerzt.jiv.gui.recipes;

import eakerzt.jiv.api.gui.builder.IIngredientAcceptor;
import eakerzt.jiv.api.gui.builder.IRecipeDataBuilder;
import eakerzt.jiv.api.gui.builder.IRecipeLayoutBuilder;
import eakerzt.jiv.api.gui.builder.IRecipeSlotBuilder;
import eakerzt.jiv.api.gui.builder.IRecipeUIContext;
import eakerzt.jiv.api.gui.builder.ITooltipBuilder;
import eakerzt.jiv.api.gui.buttons.RecipeButtonDirection;
import eakerzt.jiv.api.gui.drawable.IDrawable;
import eakerzt.jiv.api.gui.drawable.TilingDirection;
import eakerzt.jiv.api.gui.ingredient.IRecipeSlotDrawable;
import eakerzt.jiv.api.gui.ingredient.IRecipeSlotRichTooltipCallback;
import eakerzt.jiv.api.gui.placement.HorizontalAlignment;
import eakerzt.jiv.api.gui.placement.VerticalAlignment;
import eakerzt.jiv.api.gui.widgets.IRecipeScreenExtension;
import eakerzt.jiv.api.gui.widgets.RecipeFluidSlotWidget;
import eakerzt.jiv.api.gui.widgets.RecipeFluidTankWidget;
import eakerzt.jiv.api.gui.widgets.RecipeSlotWidget;
import eakerzt.jiv.api.ingredients.IIngredientRenderer;
import eakerzt.jiv.api.ingredients.IIngredientType;
import eakerzt.jiv.api.ingredients.ITypedIngredient;
import eakerzt.jiv.api.recipe.IFocusGroup;
import eakerzt.jiv.api.recipe.RecipeIngredientRole;
import eakerzt.jiv.api.recipe.category.AbstractRecipeCategory;
import eakerzt.jiv.api.recipe.types.IRecipeType;
import eakerzt.jiv.common.util.ImmutablePoint2i;
import eakerzt.jiv.library.focus.FocusGroup;
import eakerzt.jiv.library.gui.ingredients.CycleTicker;
import eakerzt.jiv.library.gui.recipes.RecipeLayout;
import eakerzt.jiv.library.gui.recipes.layout.builder.RecipeDataBuilderAdapter;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import xyz.eaker.etlib.ui.core.Align;
import xyz.eaker.etlib.ui.core.Rect;
import xyz.eaker.etlib.ui.core.UIElement;
import xyz.eaker.etlib.ui.core.UIRoot;
import xyz.eaker.etlib.ui.widget.AbstractSlotWidget;
import xyz.eaker.etlib.api.ui.ETUI;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecipeDataAndUIContextTest {

	@Test
	void dataBuilderMapsRolesNamesAndMetadata() {
		RecordingLayoutBuilder layoutBuilder = new RecordingLayoutBuilder();
		IRecipeDataBuilder dataBuilder = new RecipeDataBuilderAdapter(layoutBuilder);

		dataBuilder
			.addInput("in", s -> s.nonConsumed())
			.addOutput("out", s -> s.chance(0.25))
			.addCatalyst("cat", s -> {})
			.addDecoration("dec", s -> {});

		assertEquals(4, layoutBuilder.slots.size());
		assertEquals(RecipeIngredientRole.INPUT, layoutBuilder.slots.get(0).role);
		assertEquals("in", layoutBuilder.slots.get(0).slotName);
		assertTrue(layoutBuilder.slots.get(0).nonConsumed);

		assertEquals(RecipeIngredientRole.OUTPUT, layoutBuilder.slots.get(1).role);
		assertEquals("out", layoutBuilder.slots.get(1).slotName);
		assertEquals(0.25, layoutBuilder.slots.get(1).chance, 1e-9);

		assertEquals(RecipeIngredientRole.CRAFTING_STATION, layoutBuilder.slots.get(2).role);
		assertEquals("cat", layoutBuilder.slots.get(2).slotName);

		assertEquals(RecipeIngredientRole.RENDER_ONLY, layoutBuilder.slots.get(3).role);
		assertEquals("dec", layoutBuilder.slots.get(3).slotName);
	}

	@Test
	void dataBuilderIndexMethodsUseInvisibleIngredientsWithoutCreatingSlots() {
		RecordingLayoutBuilder layoutBuilder = new RecordingLayoutBuilder();
		IRecipeDataBuilder dataBuilder = new RecipeDataBuilderAdapter(layoutBuilder);

		dataBuilder
			.indexInput(s -> {})
			.indexOutput(s -> {})
			.indexCatalyst(s -> {});

		assertEquals(0, layoutBuilder.slots.size());
		assertEquals(
			List.of(RecipeIngredientRole.INPUT, RecipeIngredientRole.OUTPUT, RecipeIngredientRole.CRAFTING_STATION),
			layoutBuilder.invisibleRoles
		);
	}

	@Test
	void uiContextCreatesNamedItemFluidSlotAndFluidTankWidgets() {
		StubRecipeSlotDrawable itemSlot = new StubRecipeSlotDrawable(RecipeIngredientRole.INPUT, "item_in");
		StubRecipeSlotDrawable fluidSlot = new StubRecipeSlotDrawable(RecipeIngredientRole.INPUT, "fluid_in");
		StubRecipeSlotDrawable tankSlot = new StubRecipeSlotDrawable(RecipeIngredientRole.OUTPUT, "fluid_tank");

		IRecipeUIContext ctx = new RecipeUIContext(List.of(itemSlot, fluidSlot, tankSlot), false);

		AbstractSlotWidget itemWidget = ctx.itemSlot("item_in");
		RecipeFluidSlotWidget fluidWidget = ctx.fluidSlot("fluid_in")
			.showFluidAmount(true)
			.tilingDirection(TilingDirection.DOWN_RIGHT);
		RecipeFluidTankWidget tankWidget = ctx.fluidTank("fluid_tank", 4000L)
			.showCapacity(true)
			.showFluidAmount(true)
			.size(20, 54);

		assertInstanceOf(JivRecipeSlotWidget.class, itemWidget);
		assertInstanceOf(JivFluidSlotWidget.class, fluidWidget);
		assertInstanceOf(JivFluidTankWidget.class, tankWidget);
		assertTrue(ctx.findSlot("missing").isEmpty());
		assertTrue(ctx.findFluidSlot("missing").isEmpty());
		assertTrue(ctx.findFluidTank("missing").isEmpty());
		assertThrows(IllegalArgumentException.class, () -> ctx.itemSlot("missing"));
		assertThrows(IllegalArgumentException.class, () -> ctx.fluidSlot("missing"));
		assertThrows(IllegalArgumentException.class, () -> ctx.fluidTank("missing"));
		assertThrows(IllegalArgumentException.class, () -> ctx.fluidTank("fluid_tank", 0L));

		UIRoot root = new UIRoot(ETUI.row(r -> r.gap(4).alignCross(Align.START), itemWidget, fluidWidget, tankWidget));
		root.resize(200, 100);
		root.layoutIfNeeded();

		assertEquals(new Rect(0, 0, 18, 18), itemWidget.globalRect());
		assertEquals(new Rect(22, 0, 18, 18), fluidWidget.globalRect());
		assertEquals(new Rect(44, 0, 20, 54), tankWidget.globalRect());
		assertEquals(new Rect(45, 1, 18, 52), tankWidget.innerRect());

		assertEquals(1, itemSlot.posX);
		assertEquals(1, itemSlot.posY);
		assertEquals(23, fluidSlot.posX);
		assertEquals(1, fluidSlot.posY);
		assertEquals(45, tankSlot.posX);
		assertEquals(1, tankSlot.posY);
	}

	@Test
	void fluidSlotHostSynchronizesRelativeToCardOrigin() {
		StubRecipeSlotDrawable fluidSlot = new StubRecipeSlotDrawable(RecipeIngredientRole.INPUT, "f");
		JivFluidSlotWidget widget = new JivFluidSlotWidget(fluidSlot);
		widget.bindRecipeOrigin(() -> new Rect(10, 20, 100, 100));

		UIRoot root = new UIRoot(ETUI.column(widget).padding(10));
		root.resize(100, 100);
		root.layoutIfNeeded();

		// globalRect = (10, 10, 18, 18), innerRect = (11, 11, 16, 16), relative to origin (10, 20) -> (1, -9)
		assertEquals(1, fluidSlot.posX);
		assertEquals(-9, fluidSlot.posY);
		assertFalse(widget.showBackground(false).isSlotEmpty() && fluidSlot.getDisplayedIngredient().isPresent());
	}

	@Test
	void thirdPartySubclassOfRecipeSlotWidgetSyncsOriginAndSize() {
		StubRecipeSlotDrawable customSlot = new StubRecipeSlotDrawable(RecipeIngredientRole.INPUT, "energy");
		RecipeSlotWidget customWidget = new RecipeSlotWidget(customSlot) {
			{
				size(24, 32);
			}
		};
		customWidget.bindRecipeOrigin(() -> new Rect(5, 5, 100, 100));

		UIRoot root = new UIRoot(ETUI.column(customWidget).padding(10));
		root.resize(100, 100);
		root.layoutIfNeeded();

		assertEquals(new Rect(10, 10, 24, 32), customWidget.globalRect());
		assertEquals(customSlot, customWidget.slot());
		assertEquals(6, customSlot.posX);
		assertEquals(6, customSlot.posY);
	}

	@Test
	void recipeSlotLookupFollowsScrollViewport() {
		var first = new StubRecipeSlotDrawable(RecipeIngredientRole.RENDER_ONLY, "first");
		var second = new StubRecipeSlotDrawable(RecipeIngredientRole.RENDER_ONLY, "second");
		var viewport = ETUI.scrollView(view -> view.size(18, 18),
			ETUI.column(JivRecipeUI.slot(first), JivRecipeUI.slot(second)));
		UIElement content = ETUI.column(viewport).padding(6).size(30, 40);
		var category = new AbstractRecipeCategory<>(
			IRecipeType.create("jiv", "slot_lookup_test", String.class), Component.empty(), null, 30, 40
		) {
			@Override
			public UIElement buildRecipeUI(IRecipeUIContext ctx, String recipe, IFocusGroup focuses) {
				return content;
			}
		};
		var layout = new RecipeLayout<>(category, List.of(), "test",
			(graphics, x, y, width, height) -> {}, 2, null, new ImmutablePoint2i(0, 0),
			RecipeButtonDirection.UP, List.of(), CycleTicker.createWithRandomOffset(), FocusGroup.EMPTY);
		UIRoot root = new UIRoot(ETUI.column(new RecipeCardElement(layout, layout.getDeclarativeUI(), 2)).padding(10));
		root.resize(80, 80);
		root.layoutIfNeeded();

		Rect bounds = viewport.globalRect();
		int x = bounds.x() + 8;
		assertSame(first, layout.getSlotUnderMouse(x, bounds.y() + 12).orElseThrow().slot());
		assertTrue(layout.getSlotUnderMouse(x, bounds.bottom() + 2).isEmpty());

		viewport.scrollBy(9);
		assertSame(first, layout.getSlotUnderMouse(x, bounds.y() + 2).orElseThrow().slot());
		assertSame(second, layout.getSlotUnderMouse(x, bounds.y() + 12).orElseThrow().slot());
		assertTrue(layout.getSlotUnderMouse(x, bounds.y() - 2).isEmpty());
		assertTrue(layout.getSlotUnderMouse(x, bounds.bottom() + 2).isEmpty());
	}

	@Test
	void uiContextForwardsRecipeButtonPositionAndDirection() {
		int[] pos = new int[2];
		RecipeButtonDirection[] dir = new RecipeButtonDirection[1];
		IRecipeUIContext ctx = new RecipeUIContext(
			List.of(),
			false,
			(x, y) -> {
				pos[0] = x;
				pos[1] = y;
			},
			d -> dir[0] = d
		);

		ctx.recipeButtons(120, 48, RecipeButtonDirection.LEFT);
		assertEquals(120, pos[0]);
		assertEquals(48, pos[1]);
		assertEquals(RecipeButtonDirection.LEFT, dir[0]);
	}

	@Test
	void uiContextForwardsScreenExtensions() {
		List<IRecipeScreenExtension> registered = new ArrayList<>();
		IRecipeUIContext ctx = new RecipeUIContext(List.of(), false, (x, y) -> {}, d -> {}, registered::add);
		IRecipeScreenExtension ext = new IRecipeScreenExtension() {};

		ctx.addScreenExtension(ext);
		assertEquals(List.of(ext), registered);
	}

	private static final class RecordingLayoutBuilder implements IRecipeLayoutBuilder {
		final List<RecordingSlotBuilder> slots = new ArrayList<>();
		final List<RecipeIngredientRole> invisibleRoles = new ArrayList<>();

		@Override
		public IRecipeSlotBuilder addSlot(RecipeIngredientRole role) {
			RecordingSlotBuilder slot = new RecordingSlotBuilder(role);
			slots.add(slot);
			return slot;
		}

		@Override
		public IIngredientAcceptor<?> addInvisibleIngredients(RecipeIngredientRole recipeIngredientRole) {
			invisibleRoles.add(recipeIngredientRole);
			return new RecordingSlotBuilder(recipeIngredientRole);
		}

		@Override
		public void moveRecipeTransferButton(int posX, int posY) {
		}

		@Override
		public void setRecipeButtonDirection(RecipeButtonDirection direction) {
		}

		@Override
		public void setShapeless() {
		}

		@Override
		public void setShapeless(int posX, int posY) {
		}

		@Override
		public void createFocusLink(IIngredientAcceptor<?>... slots) {
		}

		@Override
		public void createFocusLink(Collection<? extends IIngredientAcceptor<?>> slots) {
		}
	}

	private static final class RecordingSlotBuilder implements IRecipeSlotBuilder {
		final RecipeIngredientRole role;
		@Nullable String slotName;
		boolean nonConsumed;
		double chance = 1.0;

		private RecordingSlotBuilder(RecipeIngredientRole role) {
			this.role = role;
		}

		@Override
		public IRecipeSlotBuilder addRichTooltipCallback(IRecipeSlotRichTooltipCallback tooltipCallback) {
			return this;
		}

		@Override
		public IRecipeSlotBuilder setSlotName(String slotName) {
			this.slotName = slotName;
			return this;
		}

		@Override
		public IRecipeSlotBuilder setStandardSlotBackground() {
			return this;
		}

		@Override
		public IRecipeSlotBuilder setOutputSlotBackground() {
			return this;
		}

		@Override
		public IRecipeSlotBuilder setBackground(IDrawable background, int xOffset, int yOffset) {
			return this;
		}

		@Override
		public IRecipeSlotBuilder setOverlay(IDrawable overlay, int xOffset, int yOffset) {
			return this;
		}

		@Override
		public IRecipeSlotBuilder setFluidRenderer(long capacity, boolean showCapacity, int width, int height) {
			return this;
		}

		@Override
		public IRecipeSlotBuilder setShowFluidAmount(boolean showFluidAmount) {
			return this;
		}

		@Override
		public IRecipeSlotBuilder setNonConsumed(boolean nonConsumed) {
			this.nonConsumed = nonConsumed;
			return this;
		}

		@Override
		public IRecipeSlotBuilder setChance(double chance) {
			this.chance = chance;
			return this;
		}

		@Override
		public IRecipeSlotBuilder setShowChance(boolean showChance) {
			return this;
		}

		@Override
		public IRecipeSlotBuilder setFluidRenderer(long capacity, boolean showCapacity, int width, int height, TilingDirection tilingDirection) {
			return this;
		}

		@Override
		public <T> IRecipeSlotBuilder setCustomRenderer(IIngredientType<T> ingredientType, IIngredientRenderer<T> ingredientRenderer) {
			return this;
		}

		@Override
		public int getWidth() {
			return 16;
		}

		@Override
		public int getHeight() {
			return 16;
		}

		@Override
		public IRecipeSlotBuilder setPosition(int xPos, int yPos) {
			return this;
		}

		@Override
		public IRecipeSlotBuilder setPosition(int areaX, int areaY, int areaWidth, int areaHeight, HorizontalAlignment horizontalAlignment, VerticalAlignment verticalAlignment) {
			return this;
		}

		@Override
		public ContextMap getContextMap() {
			return ContextMap.EMPTY;
		}

		@Override
		public IRecipeSlotBuilder add(SlotDisplay slotDisplay) {
			return this;
		}

		@Override
		public <I> IRecipeSlotBuilder add(IIngredientType<I> ingredientType, SlotDisplay slotDisplay) {
			return this;
		}

		@Override
		public IRecipeSlotBuilder add(ItemStack itemStack) {
			return this;
		}

		@Override
		public IRecipeSlotBuilder add(ItemLike itemLike) {
			return this;
		}

		@Override
		public IRecipeSlotBuilder add(ItemStackTemplate itemStackTemplate) {
			return this;
		}

		@Override
		public IRecipeSlotBuilder add(Fluid fluid) {
			return this;
		}

		@Override
		public IRecipeSlotBuilder add(Fluid fluid, long amount) {
			return this;
		}

		@Override
		public IRecipeSlotBuilder add(Fluid fluid, long amount, DataComponentPatch component) {
			return this;
		}

		@Override
		public IRecipeSlotBuilder add(Ingredient ingredient) {
			return this;
		}

		@Override
		public <I> IRecipeSlotBuilder add(IIngredientType<I> ingredientType, Ingredient ingredient) {
			return this;
		}

		@Override
		public <I> IRecipeSlotBuilder add(ITypedIngredient<I> typedIngredient) {
			return this;
		}

		@Override
		public <I> IRecipeSlotBuilder add(IIngredientType<I> ingredientType, I ingredient) {
			return this;
		}

		@Override
		public <I> IRecipeSlotBuilder addIngredients(IIngredientType<I> ingredientType, List<@Nullable I> ingredients) {
			return this;
		}

		@Override
		public IRecipeSlotBuilder addIngredientsUnsafe(List<?> ingredients) {
			return this;
		}

		@Override
		public IRecipeSlotBuilder addTypedIngredients(List<ITypedIngredient<?>> ingredients) {
			return this;
		}

		@Override
		public IRecipeSlotBuilder addOptionalTypedIngredients(List<Optional<ITypedIngredient<?>>> ingredients) {
			return this;
		}

		@Override
		public IRecipeSlotBuilder addItemStacks(List<ItemStack> itemStacks) {
			return this;
		}
	}

	private static final class StubRecipeSlotDrawable implements IRecipeSlotDrawable {
		private final RecipeIngredientRole role;
		private final String slotName;
		int posX;
		int posY;

		private StubRecipeSlotDrawable(RecipeIngredientRole role, String slotName) {
			this.role = role;
			this.slotName = slotName;
		}

		@Override
		public void draw(GuiGraphicsExtractor guiGraphics, boolean hovered) {
		}

		@Override
		public void drawTooltip(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY) {
		}

		@Override
		public void addTooltip(ITooltipBuilder tooltip) {
		}

		@Override
		public boolean isMouseOver(double mouseX, double mouseY) {
			return new Rect(posX, posY, 16, 16).contains(mouseX, mouseY);
		}

		@Override
		public void setPosition(int x, int y) {
			this.posX = x;
			this.posY = y;
		}

		@Override
		public IIngredientAcceptor<?> createDisplayOverrides() {
			throw new UnsupportedOperationException();
		}

		@Override
		public void clearDisplayOverrides() {
		}

		@Override
		public Rect2i getAreaIncludingBackground() {
			return new Rect2i(posX, posY, 16, 16);
		}

		@Override
		public Stream<ITypedIngredient<?>> getAllIngredients() {
			return Stream.empty();
		}

		@Override
		public List<@Nullable ITypedIngredient<?>> getAllIngredientsList() {
			return List.of();
		}

		@Override
		public boolean isEmpty() {
			return true;
		}

		@Override
		public Optional<ITypedIngredient<?>> getDisplayedIngredient() {
			return Optional.empty();
		}

		@Override
		public Stream<ITypedIngredient<?>> getDisplayedIngredients() {
			return Stream.empty();
		}

		@Override
		public Optional<String> getSlotName() {
			return Optional.of(slotName);
		}

		@Override
		public RecipeIngredientRole getRole() {
			return role;
		}

		@Override
		public void drawHighlight(GuiGraphicsExtractor guiGraphics, int color) {
		}

		@Override
		public Optional<TagKey<?>> getTagKey() {
			return Optional.empty();
		}
	}
}
