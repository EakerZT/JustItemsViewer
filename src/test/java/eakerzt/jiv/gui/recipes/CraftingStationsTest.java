package eakerzt.jiv.gui.recipes;

import eakerzt.jiv.common.util.ImmutableRect2i;
import eakerzt.jiv.api.gui.builder.IIngredientAcceptor;
import eakerzt.jiv.api.gui.ingredient.IRecipeSlotDrawable;
import eakerzt.jiv.api.helpers.IGuiHelper;
import xyz.eaker.etlib.ui.core.Rect;
import xyz.eaker.etlib.ui.core.UIElement;
import xyz.eaker.etlib.ui.core.UIRoot;
import xyz.eaker.etlib.api.ui.ETUI;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CraftingStationsTest {
	@Test
	public void zeroCatalystsReturnsEmptyLayout() {
		// Setup: the selected recipe category has no catalysts.
		ImmutableRect2i recipeArea = recipeArea(100);
		ImmutableRect2i optionButtonsArea = optionButtonsArea(0);

		// Operation: calculate the catalyst tab layout.
		CraftingStations.Layout layout = CraftingStations.calculateLayout(0, recipeArea, optionButtonsArea);

		// Assertions: no area is reserved for an empty catalyst list.
		assertEquals(0, layout.width());
		assertEquals(0, layout.height());
		assertEquals(0, layout.maxIngredientsPerColumn());
	}

	@Test
	public void singleCatalystUsesOneSlotColumn() {
		// Setup: a normal recipe area has enough room for one catalyst.
		ImmutableRect2i recipeArea = recipeArea(100);
		ImmutableRect2i optionButtonsArea = optionButtonsArea(0);

		// Operation: calculate the catalyst tab layout.
		CraftingStations.Layout layout = CraftingStations.calculateLayout(1, recipeArea, optionButtonsArea);

		// Assertions: the tab has one visible slot and overlaps the left side of the recipe area.
		assertEquals(1, layout.maxIngredientsPerColumn());
		assertEquals(recipeArea.y(), layout.top());
		assertTrue(layout.left() < recipeArea.x());
		assertPositiveLayout(layout);
	}

	@Test
	public void catalystsFitInOneColumnWhenHeightAllows() {
		// Setup: the recipe area has enough vertical room for every catalyst.
		ImmutableRect2i recipeArea = recipeArea(220);
		ImmutableRect2i optionButtonsArea = optionButtonsArea(0);
		CraftingStations.Layout singleColumnLayout = CraftingStations.calculateLayout(1, recipeArea, optionButtonsArea);

		// Operation: calculate a layout for several catalysts.
		CraftingStations.Layout layout = CraftingStations.calculateLayout(10, recipeArea, optionButtonsArea);

		// Assertions: all catalysts fit in one column, so width does not grow.
		assertEquals(10, layout.maxIngredientsPerColumn());
		assertEquals(singleColumnLayout.width(), layout.width());
		assertTrue(layout.height() > singleColumnLayout.height());
	}

	@Test
	public void manyCatalystsUseMultipleColumnsWhenHeightIsLimited() {
		// Setup: the recipe area can only fit five catalysts in the first layout pass.
		ImmutableRect2i recipeArea = recipeArea(100);
		ImmutableRect2i optionButtonsArea = optionButtonsArea(0);
		CraftingStations.Layout singleColumnLayout = CraftingStations.calculateLayout(1, recipeArea, optionButtonsArea);

		// Operation: calculate a layout for enough catalysts to require multiple columns.
		CraftingStations.Layout layout = CraftingStations.calculateLayout(11, recipeArea, optionButtonsArea);

		// Assertions: catalysts are spread across columns instead of overflowing one column.
		assertEquals(4, layout.maxIngredientsPerColumn());
		assertTrue(layout.width() > singleColumnLayout.width());
		assertPositiveLayout(layout);
	}

	@Test
	public void shortRecipeAreaUsesAtLeastOneCatalystPerColumn() {
		// Setup: the recipe area is too short to fit the catalyst tab's normal border and one slot.
		ImmutableRect2i recipeArea = recipeArea(10);
		ImmutableRect2i optionButtonsArea = optionButtonsArea(0);

		// Operation: calculate a layout for multiple catalysts.
		CraftingStations.Layout layout = CraftingStations.calculateLayout(3, recipeArea, optionButtonsArea);

		// Assertions: layout still reserves one catalyst per column instead of dividing by zero.
		assertEquals(1, layout.maxIngredientsPerColumn());
		assertPositiveLayout(layout);
	}

	@Test
	public void optionButtonsCanUseAllAvailableHeight() {
		// Setup: option buttons leave no remaining vertical room for catalyst slots.
		ImmutableRect2i recipeArea = recipeArea(80);
		ImmutableRect2i optionButtonsArea = optionButtonsArea(100);

		// Operation: calculate a layout for multiple catalysts.
		CraftingStations.Layout layout = CraftingStations.calculateLayout(3, recipeArea, optionButtonsArea);

		// Assertions: negative remaining height is handled the same as a very short recipe area.
		assertEquals(1, layout.maxIngredientsPerColumn());
		assertPositiveLayout(layout);
	}

	@Test
	public void largeCatalystCountKeepsPositiveLayout() {
		// Setup: a very large catalyst list is shown in a very short recipe area.
		ImmutableRect2i recipeArea = recipeArea(10);
		ImmutableRect2i optionButtonsArea = optionButtonsArea(0);

		// Operation: calculate the catalyst tab layout.
		CraftingStations.Layout layout = CraftingStations.calculateLayout(1_000, recipeArea, optionButtonsArea);

		// Assertions: the layout remains valid and uses one catalyst per column.
		assertEquals(1, layout.maxIngredientsPerColumn());
		assertPositiveLayout(layout);
	}

	@Test
	public void dslEarPlacesMultipleColumnsAndReleasesItsAreaWhenEmpty() {
		List<Rect> positions = new ArrayList<>();
		IGuiHelper helper = (IGuiHelper) Proxy.newProxyInstance(IGuiHelper.class.getClassLoader(),
			new Class<?>[]{IGuiHelper.class}, (proxy, method, args) -> {
				if (!method.getName().equals("createRecipeSlotDrawable")) {
					throw new UnsupportedOperationException(method.getName());
				}
				int index = positions.size();
				positions.add(Rect.ZERO);
				return Proxy.newProxyInstance(IRecipeSlotDrawable.class.getClassLoader(),
					new Class<?>[]{IRecipeSlotDrawable.class}, (slot, slotMethod, slotArgs) -> switch (slotMethod.getName()) {
						case "setPosition" -> {
							positions.set(index, new Rect((int) slotArgs[0], (int) slotArgs[1], 16, 16));
							yield null;
						}
						case "isMouseOver" -> positions.get(index).contains((double) slotArgs[0], (double) slotArgs[1]);
						default -> throw new UnsupportedOperationException(slotMethod.getName());
					});
			});
		CraftingStationsEar ear = new CraftingStationsEar(helper);
		List<Consumer<IIngredientAcceptor<?>>> stations = IntStream.range(0, 11)
			.<Consumer<IIngredientAcceptor<?>>>mapToObj(index -> acceptor -> {}).toList();
		ear.updateStations(stations, 100);
		var window = ETUI.window(frame -> frame.body(new UIElement().size(198, 200)).addLeftEar(ear, 0));
		UIRoot root = new UIRoot(window);
		try {
			root.resize(640, 480);
			root.layoutIfNeeded();
			Rect bounds = ear.globalRect();
			assertEquals(59, bounds.width());
			assertEquals(76, bounds.height());
			assertEquals(window.mainPanelRect().y(), bounds.y());
			for (int i = 0; i < stations.size(); i++) {
				assertEquals(new Rect(bounds.x() + 6 + i / 4 * 16, bounds.y() + 6 + i % 4 * 16, 16, 16), positions.get(i));
			}
			Rect firstSlot = positions.getFirst();
			assertTrue(ear.getSlotUnderMouse(firstSlot.x() + 1, firstSlot.y() + 1).isPresent());

			ear.updateStations(List.of(), 100);
			root.layoutIfNeeded();
			assertEquals(0, window.leftEarsMaxWidth());
			assertTrue(ear.getSlotUnderMouse(firstSlot.x() + 1, firstSlot.y() + 1).isEmpty());
		} finally {
			root.dispose();
		}
	}

	private static ImmutableRect2i recipeArea(int height) {
		return new ImmutableRect2i(100, 20, 80, height);
	}

	private static ImmutableRect2i optionButtonsArea(int height) {
		return new ImmutableRect2i(0, 0, 20, height);
	}

	private static void assertPositiveLayout(CraftingStations.Layout layout) {
		assertTrue(layout.width() > 0, () -> layout + " should have positive width");
		assertTrue(layout.height() > 0, () -> layout + " should have positive height");
	}
}
