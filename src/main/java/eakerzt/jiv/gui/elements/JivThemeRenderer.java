package eakerzt.jiv.gui.elements;

import eakerzt.jiv.api.gui.drawable.IDrawable;
import eakerzt.jiv.common.util.ImmutableRect2i;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import xyz.eaker.etuilib.neoforge.GuiGraphicsCanvas;
import xyz.eaker.etuilib.render.IUICanvas;
import xyz.eaker.etuilib.render.ThemeSlot;

/**
 * Thin bridge for adapting JIV drawables and legacy widgets onto {@code et-uilib}'s active {@code UITheme}.
 */
public final class JivThemeRenderer {
	private static final int CORNER_SIZE = 4;
	private static final int WHITE = 0xFFFFFFFF;

	private JivThemeRenderer() {
	}

	public static xyz.eaker.etuilib.render.IDrawable asDrawable(IDrawable jivDrawable) {
		return (canvas, rect) -> {
			if (jivDrawable == null || !(canvas instanceof GuiGraphicsCanvas gg)) {
				return;
			}
			int x = rect.x() + (rect.width() - jivDrawable.getWidth()) / 2;
			int y = rect.y() + (rect.height() - jivDrawable.getHeight()) / 2;
			jivDrawable.draw(gg.raw(), x, y);
		};
	}

	public static IUICanvas canvas(GuiGraphicsExtractor guiGraphics) {
		return new GuiGraphicsCanvas(guiGraphics, Minecraft.getInstance().font);
	}

	public static void drawPanel(GuiGraphicsExtractor guiGraphics, ImmutableRect2i area) {
		if (area.isEmpty()) {
			return;
		}
		canvas(guiGraphics).drawStandardPanel(area.getX(), area.getY(), area.getWidth(), area.getHeight());
	}

	public static void drawIconButton(
		GuiGraphicsExtractor guiGraphics,
		boolean enabled,
		boolean focused,
		boolean pressed,
		int x,
		int y,
		int width,
		int height
	) {
		if (width <= 0 || height <= 0) {
			return;
		}
		String slotKey;
		if (pressed) {
			slotKey = focused ? ThemeSlot.ICON_BUTTON_SELECTED_HOVER : ThemeSlot.ICON_BUTTON_SELECTED;
		} else if (!enabled) {
			slotKey = ThemeSlot.ICON_BUTTON_DISABLED;
		} else if (focused) {
			slotKey = ThemeSlot.ICON_BUTTON_HOVER;
		} else {
			slotKey = ThemeSlot.ICON_BUTTON;
		}
		IUICanvas canvas = canvas(guiGraphics);
		if (!canvas.drawThemed(slotKey, x, y, width, height, WHITE)) {
			canvas.drawStandardPanel(x, y, width, height);
		}
	}

	/**
	 * Draws a standard top-edge tab using {@code et-uilib}'s 3-layer z-order convention.
	 * Call with {@code selected == false} BEFORE the main panel, and with {@code selected == true}
	 * AFTER the main panel so the active tab covers the panel's 4px top border seamlessly.
	 */
	public static void drawTopTab(
		GuiGraphicsExtractor guiGraphics,
		boolean selected,
		int x,
		int y,
		int width,
		int height,
		ImmutableRect2i panelArea
	) {
		if (width <= 0 || height <= 0) {
			return;
		}
		IUICanvas canvas = canvas(guiGraphics);
		if (selected) {
			int drawHeight = height;
			if (!panelArea.isEmpty()) {
				drawHeight = Math.max(height, (panelArea.getY() + CORNER_SIZE) - y);
			}
			if (!canvas.drawThemed(ThemeSlot.TAB_ACTIVE, x, y, width, drawHeight, WHITE)) {
				canvas.drawStandardPanel(x, y, width, drawHeight);
			}
			if (!panelArea.isEmpty()) {
				int panelLeft = panelArea.getX();
				int panelTop = panelArea.getY();
				int panelRight = panelLeft + panelArea.getWidth();
				if (x > panelLeft) {
					canvas.drawInnerCorner(ThemeSlot.INNER_CORNER_TL, x, panelTop, WHITE);
				}
				if (x + width < panelRight) {
					canvas.drawInnerCorner(ThemeSlot.INNER_CORNER_TR, x + width - CORNER_SIZE, panelTop, WHITE);
				}
			}
		} else {
			if (!canvas.drawThemed(ThemeSlot.TAB_INACTIVE, x, y, width, height, WHITE)) {
				canvas.drawStandardPanel(x, y, width, height);
			}
		}
	}

	/**
	 * Draws a seamless left-edge ear attached to {@code panelArea} using {@link ThemeSlot#LEFT_EAR}
	 * and automatic {@link ThemeSlot#INNER_CORNER_TL}/{@link ThemeSlot#INNER_CORNER_BL} seam patches.
	 */
	public static void drawLeftEar(
		GuiGraphicsExtractor guiGraphics,
		int x,
		int y,
		int width,
		int height,
		ImmutableRect2i panelArea
	) {
		if (width <= 0 || height <= 0) {
			return;
		}
		IUICanvas canvas = canvas(guiGraphics);
		if (!canvas.drawThemed(ThemeSlot.LEFT_EAR, x, y, width, height, WHITE)) {
			canvas.drawStandardPanel(x, y, width, height);
		}
		if (!panelArea.isEmpty()) {
			int seamX = panelArea.getX();
			int panelTop = panelArea.getY();
			int panelBottom = panelTop + panelArea.getHeight();
			if (y > panelTop) {
				canvas.drawInnerCorner(ThemeSlot.INNER_CORNER_TL, seamX, y, WHITE);
			}
			if (y + height < panelBottom) {
				canvas.drawInnerCorner(ThemeSlot.INNER_CORNER_BL, seamX, y + height - CORNER_SIZE, WHITE);
			}
		}
	}

	public static void drawSlotRecess(GuiGraphicsExtractor guiGraphics, int x, int y, int width, int height) {
		if (width <= 0 || height <= 0) {
			return;
		}
		IUICanvas canvas = canvas(guiGraphics);
		if (!canvas.drawThemed(ThemeSlot.SLOT, x, y, width, height, WHITE)) {
			canvas.drawBevelPanel(x, y, width, height, 0xFF8B8B8B, 0xFF373737, 0xFFFFFFFF, 0xFF373737);
		}
	}
}
