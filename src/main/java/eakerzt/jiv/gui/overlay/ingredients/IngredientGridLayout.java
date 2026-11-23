package eakerzt.jiv.gui.overlay.ingredients;

import eakerzt.jiv.common.config.IIngredientGridConfig;
import eakerzt.jiv.common.util.ImmutablePoint2i;
import eakerzt.jiv.common.util.ImmutableRect2i;
import eakerzt.jiv.common.util.ImmutableSize2i;
import eakerzt.jiv.common.util.MathUtil;
import eakerzt.jiv.gui.ingredients.GuiIngredientProperties;
import eakerzt.jiv.gui.util.AlignmentUtil;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class IngredientGridLayout {
	public static final int INGREDIENT_PADDING = 1;
	public static final int INGREDIENT_WIDTH = GuiIngredientProperties.getWidth(INGREDIENT_PADDING);
	public static final int INGREDIENT_HEIGHT = GuiIngredientProperties.getHeight(INGREDIENT_PADDING);

	private IngredientGridLayout() {

	}

	public static ImmutableSize2i calculateSize(IIngredientGridConfig config, ImmutableRect2i availableArea) {
		final int columns = Math.min(availableArea.getWidth() / INGREDIENT_WIDTH, config.maxColumns().get());
		final int rows = Math.min(availableArea.getHeight() / INGREDIENT_HEIGHT, config.getRowLimit());
		if (rows < config.getMinRows() || columns < config.getMinColumns()) {
			return ImmutableSize2i.EMPTY;
		}
		return new ImmutableSize2i(
			columns * INGREDIENT_WIDTH,
			rows * INGREDIENT_HEIGHT
		);
	}

	public static ImmutableRect2i calculateBounds(IIngredientGridConfig config, ImmutableRect2i availableArea) {
		ImmutableSize2i size = calculateSize(config, availableArea);
		return AlignmentUtil.align(size, availableArea, config.horizontalAlignment().get(), config.verticalAlignment().get());
	}

	public static int calculateAvailableSlotCount(
		ImmutableRect2i area,
		Set<ImmutableRect2i> exclusionAreas
	) {
		int blocked = 0;
		List<SlotLayout> slotLayouts = calculateSlots(area, exclusionAreas, null, 0);
		for (SlotLayout slotLayout : slotLayouts) {
			if (slotLayout.blocked()) {
				blocked++;
			}
		}
		return slotLayouts.size() - blocked;
	}

	public static List<SlotLayout> calculateSlots(
		ImmutableRect2i area,
		Set<ImmutableRect2i> exclusionAreas,
		@Nullable ImmutablePoint2i mouseExclusionPoint,
		int smoothScrollRowPixelOffset
	) {
		return calculateSlots(area, exclusionAreas, mouseExclusionPoint, smoothScrollRowPixelOffset, 0);
	}

	public static List<SlotLayout> calculateSlots(ImmutableRect2i area, Set<ImmutableRect2i> exclusionAreas,
			@Nullable ImmutablePoint2i mouseExclusionPoint, int smoothScrollRowPixelOffset, int minimumRowSlots) {
		List<SlotLayout> slotLayouts = new ArrayList<>();
		int rowPixelOffset = Math.clamp(smoothScrollRowPixelOffset, 0, INGREDIENT_HEIGHT - 1);
		for (int y = area.getY() - rowPixelOffset; y < area.getY() + area.getHeight(); y += INGREDIENT_HEIGHT) {
			for (int x = area.getX(); x < area.getX() + area.getWidth(); x += INGREDIENT_WIDTH) {
				ImmutableRect2i slotArea = new ImmutableRect2i(x, y, INGREDIENT_WIDTH, INGREDIENT_HEIGHT);
				slotLayouts.add(new SlotLayout(
					slotArea,
					isSlotBlocked(slotArea, exclusionAreas, mouseExclusionPoint)
				));
			}
		}
		if (minimumRowSlots > 0) {
			for (int start = 0; start < slotLayouts.size();) {
				int end = start, available = 0, y = slotLayouts.get(start).area().y();
				while (end < slotLayouts.size() && slotLayouts.get(end).area().y() == y) {
					if (!slotLayouts.get(end).blocked()) available++;
					end++;
				}
				if (available < minimumRowSlots) for (int i = start; i < end; i++)
					slotLayouts.set(i, new SlotLayout(slotLayouts.get(i).area(), true));
				start = end;
			}
		}
		return slotLayouts;
	}

	/** Capacities of rendered rows, in the same order that the renderer consumes elements. */
	public static List<Integer> rowCapacities(List<SlotLayout> slots) {
		List<Integer> rows = new ArrayList<>();
		for (int start = 0; start < slots.size();) {
			int end = start, available = 0, y = slots.get(start).area().y();
			while (end < slots.size() && slots.get(end).area().y() == y) {
				if (!slots.get(end).blocked()) available++;
				end++;
			}
			if (available > 0) rows.add(available);
			start = end;
		}
		return List.copyOf(rows);
	}

	private static boolean isSlotBlocked(
		ImmutableRect2i stackArea,
		Set<ImmutableRect2i> exclusionAreas,
		@Nullable ImmutablePoint2i mouseExclusionPoint
	) {
		return MathUtil.intersects(exclusionAreas, stackArea.expandBy(2)) ||
			(mouseExclusionPoint != null && stackArea.contains(mouseExclusionPoint));
	}

	public record SlotLayout(ImmutableRect2i area, boolean blocked) {

	}
}
