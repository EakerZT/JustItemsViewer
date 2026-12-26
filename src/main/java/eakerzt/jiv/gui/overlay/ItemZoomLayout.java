package eakerzt.jiv.gui.overlay;

import eakerzt.jiv.api.gui.handlers.IGuiProperties;
import eakerzt.jiv.common.config.ItemZoomConfig;
import org.jspecify.annotations.Nullable;

/**
 * GTNH NotEnoughItems 2.8.171-GTNH, ItemZoom.resize / getPointSize / getZoomAmount.
 * The slot multiplier is integral in framebuffer pixels, not in scaled GUI coordinates.
 */
record ItemZoomLayout(int centerX, int centerY, int sideWidth, int pixelSize, int guiScale) {
	private static final int SLOT_SIZE = 16;
	private static final int MIN_SCALE = 2;

	static @Nullable ItemZoomLayout calculate(
		IGuiProperties gui, int mouseX, ItemZoomConfig.Side preference, int leftCount, int rightCount,
		int zoom, int guiScale
	) {
		int sideWidth = (gui.screenWidth() - gui.guiXSize()) / 2;
		if (sideWidth < SLOT_SIZE * 2) {
			return null;
		}

		boolean preferLeft = switch (preference) {
			case AUTO -> leftCount <= rightCount;
			case LEFT -> true;
			case RIGHT -> false;
		};
		boolean leftFree = mouseX > sideWidth;
		boolean rightFree = mouseX < gui.screenWidth() - sideWidth;
		boolean left = leftFree && (!rightFree || preferLeft);
		int centerX = (left ? 0 : gui.screenWidth() - sideWidth) + sideWidth / 2;
		int scale = slotScale(zoom, pointSize(gui, guiScale));
		return new ItemZoomLayout(centerX, gui.screenHeight() / 2, sideWidth, SLOT_SIZE * scale, guiScale);
	}

	private static float pointSize(IGuiProperties gui, int guiScale) {
		int width = gui.screenWidth() - (gui.guiXSize() + gui.screenWidth()) / 2;
		return (float) width * guiScale / ItemZoomConfig.MAX_ZOOM;
	}

	private static int slotScale(int zoom, float pointSize) {
		int minZoom = Math.round(SLOT_SIZE * MIN_SCALE / pointSize);
		return Math.round(Math.max(minZoom, zoom) * pointSize / SLOT_SIZE);
	}

	static int stepZoom(IGuiProperties gui, int guiScale, int zoom, int step) {
		float pointSize = pointSize(gui, guiScale);
		if (pointSize <= 0) return zoom;
		int scale = Math.max(MIN_SCALE, slotScale(zoom, pointSize) + step);
		return Math.clamp(Math.round(scale * SLOT_SIZE / pointSize), 0, ItemZoomConfig.MAX_ZOOM);
	}

	float size() {
		return (float) pixelSize / guiScale;
	}

	// NeoForge requires integer GUI bounds. Round outwards to avoid clipping at GUI scales like 3.
	int radius() {
		return Math.ceilDiv(pixelSize, 2 * guiScale);
	}

	int x() {
		return centerX - radius();
	}

	int y() {
		return centerY - radius();
	}
}
