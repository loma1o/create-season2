package friends.nature;

/** All coordinates are in scaled GUI pixels. Keep the left accessory tab and JEI's bottom bar clear. */
record InventoryLayout(Box frame, int commands, int columns, int step, boolean bookOnly) {
    static final int MARGIN = 6, PAD = 4, GAP = 4;

    record Box(int x, int y, int w, int h) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    static InventoryLayout fit(int screenWidth, int screenHeight, int inventoryLeft, int inventoryTop,
                               boolean book, int commands, int entries) {
        // RecipeBookComponent places its leftmost tab 30 px beyond the 147 px page.
        // On narrow screens vanilla draws the book instead of the entire inventory.
        int edge = book ? (screenWidth - 147) / 2 - 86 - 30 - 4 : inventoryLeft - 24;
        int space = edge - MARGIN;
        if (space < 28) {
            return new InventoryLayout(new Box(inventoryLeft + 104, inventoryTop + 61, 20, 18),
                    0, 0, 18, true);
        }
        int columns = space >= 94 ? 0 : space >= 52 ? 2 : 1;
        int width = columns == 0 ? Math.min(space, 118) : PAD * 2 + columns * 22 - 2;
        int commandRows = rows(commands, columns == 0 ? Math.max(1, commands) : columns);
        int lines = commandRows + rows(entries, Math.max(columns, 1));
        int fixed = PAD * 2 + (commands > 0 ? GAP : 0);
        int step = Math.clamp((screenHeight - MARGIN - 26 - fixed) / Math.max(1, lines), 18, 22);
        return new InventoryLayout(new Box(MARGIN, MARGIN, width, fixed + lines * step - 1),
                commands, columns, step, false);
    }

    private static int rows(int count, int columns) {
        return (count + columns - 1) / columns;
    }

    boolean labels() { return !bookOnly && columns == 0; }

    int separatorY() {
        return frame.y + PAD + rows(commands, labels() ? Math.max(commands, 1) : columns) * step + 1;
    }

    Box cell(int index) {
        if (bookOnly) return frame;
        boolean top = index < commands;
        int count = labels() ? (top ? commands : 1) : columns;
        int slot = top ? index : index - commands;
        int y = top || commands == 0 ? frame.y + PAD : separatorY() + GAP - 1;
        int col = slot % count;
        int inside = frame.w - PAD * 2;
        int x0 = col * inside / count;
        int x1 = (col + 1) * inside / count;
        return new Box(frame.x + PAD + x0, y + slot / count * step,
                x1 - x0 - (col + 1 == count ? 0 : 1), step - 1);
    }
}
