package eakerzt.jiv.library.gui.recipes;

import eakerzt.jiv.api.gui.buttons.RecipeButtonDirection;
import eakerzt.jiv.common.util.ImmutableRect2i;
import net.minecraft.client.renderer.Rect2i;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RecipeButtonLayoutTest {
	private static RecipeButtonLayout layout(RecipeButtonDirection direction) {
		return new RecipeButtonLayout(new ImmutableRect2i(155, 90, 13, 13), direction, 108);
	}

	@Test void legacyUpLayoutAndColumnWrappingRemainUnchanged() {
		var layout = layout(RecipeButtonDirection.UP);
		assertArea(layout.getArea(0, 8), 155, 90);
		assertArea(layout.getArea(1, 8), 155, 75);
		assertArea(layout.getArea(6, 8), 155, 0);
		assertArea(layout.getArea(7, 8), 170, 90);
	}

	@Test void leftGrowthKeepsTransferBeforeBookmarkAndBookmarkAnchoredWhenTransferHides() {
		var layout = layout(RecipeButtonDirection.LEFT);
		assertArea(layout.getArea(0, 2), 140, 90); // transfer
		assertArea(layout.getArea(1, 2), 155, 90); // bookmark
		assertArea(layout.getArea(0, 1), 155, 90); // only bookmark visible
		assertArea(layout.getArea(0, 2), 140, 90); // transfer returns
	}

	@Test void leftGrowthIncludesPluginButtonsInLogicalOrderWithoutWrapping() {
		var layout = layout(RecipeButtonDirection.LEFT);
		assertArea(layout.getArea(0, 3), 125, 90);
		assertArea(layout.getArea(1, 3), 140, 90);
		assertArea(layout.getArea(2, 3), 155, 90);
		assertArea(layout.getArea(0, 20), -130, 90);
	}

	@Test void rightAndDownHaveDistinctGrowthDirections() {
		assertArea(layout(RecipeButtonDirection.RIGHT).getArea(1, 2), 170, 90);
		assertArea(layout(RecipeButtonDirection.DOWN).getArea(1, 2), 155, 105);
		assertArea(layout(RecipeButtonDirection.DOWN).getArea(7, 8), 170, 90);
	}

	@Test void tinyRecipesStillHaveAValidColumnAndInvalidIndexesAreRejected() {
		var tiny = new RecipeButtonLayout(new ImmutableRect2i(0, 0, 13, 13), RecipeButtonDirection.UP, 1);
		assertArea(tiny.getArea(1, 2), 15, 0);
		assertThrows(IndexOutOfBoundsException.class, () -> tiny.getArea(-1));
		assertThrows(IndexOutOfBoundsException.class, () -> tiny.getArea(0, 0));
		assertThrows(IndexOutOfBoundsException.class, () -> tiny.getArea(2, 2));
	}

	private static void assertArea(Rect2i actual, int x, int y) {
		assertEquals(x, actual.getX()); assertEquals(y, actual.getY());
		assertEquals(13, actual.getWidth()); assertEquals(13, actual.getHeight());
	}
}
