package eakerzt.jiv.gui.recipes;

import eakerzt.jiv.api.recipe.category.IRecipeCategory;
import eakerzt.jiv.common.gui.JivTooltip;
import eakerzt.jiv.common.input.IUserInputHandler;
import eakerzt.jiv.common.util.ImmutableRect2i;
import eakerzt.jiv.gui.elements.JivThemeRenderer;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public abstract class RecipeGuiTab implements IUserInputHandler {
	public static final int TAB_HEIGHT = 24;
	public static final int TAB_WIDTH = 24;

	protected final ImmutableRect2i area;

	public RecipeGuiTab(int x, int y) {
		this.area = new ImmutableRect2i(x, y, TAB_WIDTH, TAB_HEIGHT);
	}

	public boolean isMouseOver(double mouseX, double mouseY) {
		return area.contains(mouseX, mouseY);
	}

	public abstract boolean isSelected(IRecipeCategory<?> selectedCategory);

	public void draw(boolean selected, GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY) {
		draw(selected, guiGraphics, mouseX, mouseY, ImmutableRect2i.EMPTY);
	}

	public void draw(boolean selected, GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, ImmutableRect2i panelArea) {
		JivThemeRenderer.drawTopTab(
			guiGraphics,
			selected,
			area.x(),
			area.y(),
			area.width(),
			area.height(),
			panelArea
		);
	}

	public abstract JivTooltip getTooltip();
}
