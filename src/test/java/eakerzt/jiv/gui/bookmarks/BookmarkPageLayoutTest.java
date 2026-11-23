package eakerzt.jiv.gui.bookmarks;

import eakerzt.jiv.common.util.ImmutableRect2i;
import eakerzt.jiv.gui.overlay.ingredients.IngredientGridLayout;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class BookmarkPageLayoutTest {
    private final ImmutableRect2i grid = new ImmutableRect2i(0, 0, 90, 72);
    private final Set<ImmutableRect2i> exclusions = Set.of(new ImmutableRect2i(74, 20, 16, 32));

    @Test void everyRecipeStartsAtTheFirstUsableSlotDespiteDifferentRowCapacities() {
        var slots = IngredientGridLayout.calculateSlots(grid, exclusions, null, 0, 2);
        var rows = IngredientGridLayout.rowCapacities(slots);
        assertEquals(List.of(5, 4, 4, 5), rows);
        var layout = new BookmarkPageLayout(rows);
        List<String> cells = new ArrayList<>();
        List<Integer> outputs = new ArrayList<>();
        for (int recipe = 0; recipe < 12; recipe++) {
            int padding = layout.paddingToNextRow(cells.size());
            for (int i = 0; i < padding; i++) cells.add("gap");
            outputs.add(cells.size());cells.add("output");cells.add("input");
        }
        var available = slots.stream().filter(s -> !s.blocked()).toList();
        assertTrue(cells.size() > available.size(), "Exercise later pages as well");
        for (int output : outputs) assertEquals(0, available.get(output % available.size()).area().x());
    }

    @Test void continuationReservesTheFirstUsableSlotIncludingOnTheNextPage() {
        var layout = new BookmarkPageLayout(List.of(2, 3));
        List<String> cells = new ArrayList<>();cells.add("output");
        for (int input = 0; input < 9; input++) {
            if (layout.isRowStart(cells.size())) cells.add("gap");
            cells.add("input");
        }
        assertEquals("gap", cells.get(2)); // next row
        assertEquals("gap", cells.get(5)); // next page
        assertEquals("input", cells.get(6)); // second usable slot of that page
        assertEquals("gap", cells.get(7));
        assertEquals("gap", cells.get(10));
    }

    @Test void paddingUsesTheCurrentPhysicalRowRatherThanTheNominalColumnCount() {
        var layout = new BookmarkPageLayout(List.of(5, 4, 4, 5));
        assertEquals(3, layout.paddingToNextRow(6));
        assertEquals(0, layout.paddingToNextRow(9));
        assertEquals(0, layout.paddingToNextRow(18));
        assertEquals(3, layout.paddingToNextRow(24));
    }

    @Test void rowsWithOnlyOneUsableSlotAreSkippedButOtherRowsRemainAvailable() {
        var slots = IngredientGridLayout.calculateSlots(grid, Set.of(new ImmutableRect2i(20, 20, 70, 14)), null, 0, 2);
        assertEquals(List.of(5, 5, 5), IngredientGridLayout.rowCapacities(slots));
        assertTrue(slots.stream().filter(s -> s.area().y() == 18).allMatch(IngredientGridLayout.SlotLayout::blocked));
    }

    @Test void noUsableTwoSlotRowMeansNoBookmarkCapacityAndRemovingTheTabRestoresIt() {
        var blocked = IngredientGridLayout.calculateSlots(grid, Set.of(new ImmutableRect2i(20, 0, 70, 72)), null, 0, 2);
        assertTrue(IngredientGridLayout.rowCapacities(blocked).isEmpty());
        assertTrue(blocked.stream().allMatch(IngredientGridLayout.SlotLayout::blocked));
        var clear = IngredientGridLayout.calculateSlots(grid, Set.of(), null, 0, 2);
        assertEquals(List.of(5, 5, 5, 5), IngredientGridLayout.rowCapacities(clear));
    }

    @Test void firstSlotReservationFollowsUsableCellsWhenTheLeftEdgeIsOccluded() {
        var slots = IngredientGridLayout.calculateSlots(grid, Set.of(new ImmutableRect2i(0, 20, 16, 14)), null, 0, 2);
        var layout = new BookmarkPageLayout(IngredientGridLayout.rowCapacities(slots));
        assertTrue(layout.isRowStart(5));
        var available = slots.stream().filter(s -> !s.blocked()).toList();
        assertEquals(18, available.get(5).area().x());
        assertEquals(36, available.get(6).area().x());
    }

    @Test void rejectsRowsThatCannotSupportContinuationIndentation() {
        assertThrows(IllegalArgumentException.class, () -> new BookmarkPageLayout(List.of()));
        assertThrows(IllegalArgumentException.class, () -> new BookmarkPageLayout(List.of(1)));
    }
}
