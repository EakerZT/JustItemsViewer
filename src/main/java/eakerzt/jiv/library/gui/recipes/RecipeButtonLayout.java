package eakerzt.jiv.library.gui.recipes;

import eakerzt.jiv.api.gui.buttons.RecipeButtonDirection;
import eakerzt.jiv.common.util.ImmutableRect2i;
import net.minecraft.client.renderer.Rect2i;

/** Geometry shared by measurement and placement; it does not depend on button state. */
final class RecipeButtonLayout {
	private final ImmutableRect2i anchor;
	private final RecipeButtonDirection direction;
	private final int rows;

	RecipeButtonLayout(ImmutableRect2i anchor, RecipeButtonDirection direction, int recipeHeight) {
		this.anchor = anchor;
		this.direction = direction;
		this.rows = Math.max(1, (recipeHeight + RecipeLayout.RECIPE_BUTTON_SPACING) /
			(anchor.getHeight() + RecipeLayout.RECIPE_BUTTON_SPACING));
	}

	Rect2i getArea(int spatialIndex) {
		if (spatialIndex < 0) {
			throw new IndexOutOfBoundsException("Negative button index: " + spatialIndex);
		}
		int stepX = anchor.getWidth() + RecipeLayout.RECIPE_BUTTON_SPACING;
		int stepY = anchor.getHeight() + RecipeLayout.RECIPE_BUTTON_SPACING;
		int x = anchor.getX();
		int y = anchor.getY();
		switch (direction) {
			case LEFT -> x -= spatialIndex * stepX;
			case RIGHT -> x += spatialIndex * stepX;
			case UP, DOWN -> {
				x += spatialIndex / rows * stepX;
				y += (direction == RecipeButtonDirection.UP ? -1 : 1) * (spatialIndex % rows) * stepY;
			}
		}
		return new Rect2i(x, y, anchor.getWidth(), anchor.getHeight());
	}

	Rect2i getArea(int visibleIndex, int visibleCount) {
		if (visibleIndex < 0 || visibleIndex >= visibleCount) {
			throw new IndexOutOfBoundsException("Button " + visibleIndex + " of " + visibleCount);
		}
		int spatialIndex = direction == RecipeButtonDirection.LEFT ? visibleCount - visibleIndex - 1 : visibleIndex;
		return getArea(spatialIndex);
	}
}
