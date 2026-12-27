package eakerzt.jiv.gui.overlay;

import eakerzt.jiv.common.config.ItemZoomConfig.Side;
import eakerzt.jiv.common.gui.GuiProperties;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ItemZoomLayoutTest {
	private static final GuiProperties GUI = new GuiProperties(Screen.class, 232, 96, 176, 168, 640, 360);

	@Test
	void pointerOverridesPreferenceAtPanelEdges() {
		assertEquals(524, ItemZoomLayout.calculate(GUI, 232, Side.LEFT, 0, 20, 500, 2).centerX());
		assertEquals(116, ItemZoomLayout.calculate(GUI, 408, Side.RIGHT, 20, 0, 500, 2).centerX());
	}

	@Test
	void centerPrefersLessCrowdedSideUnlessExplicitlyConfigured() {
		assertEquals(116, ItemZoomLayout.calculate(GUI, 320, Side.AUTO, 3, 3, 500, 2).centerX());
		assertEquals(524, ItemZoomLayout.calculate(GUI, 320, Side.AUTO, 3, 2, 500, 2).centerX());
		assertEquals(116, ItemZoomLayout.calculate(GUI, 320, Side.LEFT, 3, 0, 500, 2).centerX());
		assertEquals(524, ItemZoomLayout.calculate(GUI, 320, Side.RIGHT, 0, 3, 500, 2).centerX());
	}

	@Test
	void matchesNeiPhysicalSlotMultiplesAndMinimumSize() {
		var narrow = new GuiProperties(Screen.class, 31, 0, 176, 168, 238, 180);
		assertNull(ItemZoomLayout.calculate(narrow, 100, Side.AUTO, 0, 1, 500, 2));
		assertEquals(32, ItemZoomLayout.calculate(GUI, 320, Side.AUTO, 0, 1, 0, 3).pixelSize());
		assertEquals(464, ItemZoomLayout.calculate(GUI, 320, Side.AUTO, 0, 1, 1000, 2).pixelSize());
	}

	@Test
	void modelAndRenderTargetUsePreviewResolution() {
		var layout = ItemZoomLayout.calculate(GUI, 320, Side.AUTO, 0, 1, 500, 2);
		var state = new ItemZoomRenderer.State(new ItemStackRenderState(), layout, null);
		// 232 GUI units * 2 pixels * 50% / 16 = 14.5 slots, rounded to 15.
		assertEquals(240, state.scale() * 2);
		assertEquals(240, (state.x1() - state.x0()) * 2);
		assertEquals(240, (state.y1() - state.y0()) * 2);
		assertEquals(116, (state.x0() + state.x1()) / 2);
		assertEquals(180, (state.y0() + state.y1()) / 2);
	}

	@Test
	void zoomKeysStepOnePhysicalSlotAndClamp() {
		int up = ItemZoomLayout.stepZoom(GUI, 2, 500, 1);
		int down = ItemZoomLayout.stepZoom(GUI, 2, 500, -1);
		assertEquals(256, ItemZoomLayout.calculate(GUI, 320, Side.AUTO, 0, 1, up, 2).pixelSize());
		assertEquals(224, ItemZoomLayout.calculate(GUI, 320, Side.AUTO, 0, 1, down, 2).pixelSize());
		assertEquals(1000, ItemZoomLayout.stepZoom(GUI, 2, 1000, 1));
	}
}
