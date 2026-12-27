package friends.nature;

/** Work in scaled GUI pixels. Keep the accessory tab and JEI's bottom bar clear. */
record InventoryLayout(Box frame, int commands, int columns, int step) {
    private static final int MARGIN = 5, PAD = 2, GAP = 3;
    private static final int ICON_CELL = 16, LABEL_WIDTH = 88;

    record Box(int x, int y, int w, int h) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    static InventoryLayout fit(int screenWidth, int screenHeight, int inventoryLeft,
                               boolean book, int commands, int entries) {
        // RecipeBookComponent puts its tabs another 30 px to the left of the page.
        // Leave the native recipe toggle and the accessory tab entirely to the inventory.
        int edge = book ? (screenWidth - 147) / 2 - 86 - 30 - 4 : inventoryLeft - 24;
        int space = edge - MARGIN;
        if (space < PAD * 2 + ICON_CELL || commands + entries == 0) {
            return new InventoryLayout(new Box(0, 0, 0, 0), 0, 1, ICON_CELL);
        }
        boolean compact = screenWidth < 480 || screenHeight < 300;
        int columns = space >= LABEL_WIDTH ? 0 : Math.min(2, (space - PAD * 2) / ICON_CELL);
        int width = columns == 0 ? Math.min(space, compact ? LABEL_WIDTH : 92) : PAD * 2 + columns * ICON_CELL;
        int lines = rows(commands, columns == 0 ? Math.max(1, commands) : columns)
                + rows(entries, Math.max(columns, 1));
        int fixed = PAD * 2 + (commands > 0 && entries > 0 ? GAP : 0);
        int step = Math.clamp((screenHeight - MARGIN - 26 - fixed) / lines, 15, compact ? 15 : 16);
        return new InventoryLayout(new Box(MARGIN, MARGIN, width, fixed + lines * step), commands, columns, step);
    }

    private static int rows(int count, int columns) {
        return (count + columns - 1) / columns;
    }

    boolean hidden() { return frame.w == 0; }
    boolean labels() { return columns == 0; }

    int separatorY() {
        return frame.y + PAD + rows(commands, labels() ? Math.max(commands, 1) : columns) * step + GAP / 2;
    }

    Box cell(int index) {
        boolean top = index < commands;
        int count = labels() ? (top ? commands : 1) : columns;
        int slot = top ? index : index - commands;
        int y = top || commands == 0 ? frame.y + PAD : separatorY() + GAP - GAP / 2;
        int col = slot % count;
        int inside = frame.w - PAD * 2;
        int x0 = col * inside / count;
        int x1 = (col + 1) * inside / count;
        return new Box(frame.x + PAD + x0, y + slot / count * step, x1 - x0, step);
    }
}
