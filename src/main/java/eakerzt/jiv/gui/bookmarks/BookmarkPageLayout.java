package eakerzt.jiv.gui.bookmarks;

import java.util.List;
import java.util.Arrays;

/** Unblocked row capacities in one page, repeated at each page boundary. */
final class BookmarkPageLayout {
    private final int[] rowEnds;
    private final int pageSize;

    BookmarkPageLayout(List<Integer> capacities) {
        rowEnds = new int[capacities.size()];
        int size = 0;
        for (int i = 0; i < capacities.size(); i++) {
            if (capacities.get(i) < 2) throw new IllegalArgumentException("A bookmark row needs two usable slots");
            rowEnds[i] = size += capacities.get(i);
        }
        if (size == 0) throw new IllegalArgumentException("No usable bookmark rows");
        pageSize = size;
    }

    boolean isRowStart(int index) {
        int offset = index % pageSize;
        return offset == 0 || Arrays.binarySearch(rowEnds, offset) >= 0;
    }

    int paddingToNextRow(int index) {
        if (isRowStart(index)) return 0;
        int offset = index % pageSize;
        int row = -Arrays.binarySearch(rowEnds, offset) - 1;
        return rowEnds[row] - offset;
    }
}
