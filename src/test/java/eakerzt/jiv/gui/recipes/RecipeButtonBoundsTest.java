package eakerzt.jiv.gui.recipes;

import eakerzt.jiv.api.gui.IRecipeLayoutDrawable;
import net.minecraft.client.renderer.Rect2i;
import org.junit.jupiter.api.Test;
import java.lang.reflect.Proxy;
import static org.junit.jupiter.api.Assertions.*;

class RecipeButtonBoundsTest {
	private static IRecipeLayoutDrawable<?> layout(boolean left) {
		return (IRecipeLayoutDrawable<?>) Proxy.newProxyInstance(IRecipeLayoutDrawable.class.getClassLoader(),
			new Class<?>[]{IRecipeLayoutDrawable.class}, (proxy, method, args) -> switch (method.getName()) {
				case "getRect" -> new Rect2i(100, 200, 176, 100);
				case "getRectWithBorder" -> new Rect2i(96, 196, 184, 108);
				case "getSideButtonArea" -> {
					int index = (int) args[0], count = (int) args[1];
					yield left ? new Rect2i(5 - (count - index - 1) * 15, 80, 13, 13)
						: new Rect2i(182, 90 - index * 15, 13, 13);
				}
				default -> throw new UnsupportedOperationException(method.getName());
			});
	}

	@Test void leftOverflowIsReservedInScreenWidthAndOrigin() {
		var bounds = RecipeLayoutWithButtons.getRelativeBounds(layout(true), 3);
		assertEquals(-25, bounds.getX());
		assertEquals(205, bounds.getWidth()); // -25 .. 180, including recipe border
		assertEquals(-4, bounds.getY());
	}

	@Test void hidingButtonsReleasesOnlyTheExtraLeftMargin() {
		assertEquals(190, RecipeLayoutWithButtons.getRelativeBounds(layout(true), 2).getWidth());
		assertEquals(184, RecipeLayoutWithButtons.getRelativeBounds(layout(true), 1).getWidth());
		assertEquals(184, RecipeLayoutWithButtons.getRelativeBounds(layout(true), 0).getWidth());
	}

	@Test void legacyRightSideWidthStaysTheSame() {
		var bounds = RecipeLayoutWithButtons.getRelativeBounds(layout(false), 2);
		assertEquals(-4, bounds.getX());
		assertEquals(199, bounds.getWidth()); // legacy 4 px border + button's right edge at 195
	}
}
