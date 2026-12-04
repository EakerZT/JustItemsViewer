package eakerzt.jiv.gui.elements;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ButtonSprites {
	public ButtonSprites() {
	}

	public void render(GuiGraphicsExtractor guiGraphics, boolean enabled, boolean focused, boolean pressed, int x, int y, int width, int height) {
		JivThemeRenderer.drawIconButton(guiGraphics, enabled, focused, pressed, x, y, width, height);
	}
}
