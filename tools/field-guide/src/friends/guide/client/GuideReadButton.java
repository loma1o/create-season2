package friends.guide.client;

import friends.guide.client.mixin.GuideCategoryAccess;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import vazkii.patchouli.client.base.PersistentData;
import vazkii.patchouli.client.book.BookCategory;
import vazkii.patchouli.client.book.BookEntry;
import vazkii.patchouli.client.book.gui.GuiBook;
import vazkii.patchouli.client.book.gui.GuiBookEntry;
import vazkii.patchouli.client.book.gui.GuiBookLanding;
import vazkii.patchouli.client.book.gui.button.GuiButtonBook;
import vazkii.patchouli.client.book.gui.button.GuiButtonBookBookmark;
import vazkii.patchouli.client.book.gui.button.GuiButtonBookMarkRead;

/** Patchouli 93 side tabs. Only mounted in our guide, in Patchouli's scaled coordinates. */
public final class GuideReadButton extends GuiButtonBook {
    private final List<BookEntry> entries;
    private final boolean read;
    private final boolean requireShift;
    private final List<Component> details;

    public static void install(GuiBook gui) {
        boolean wholeBook = gui instanceof GuiBookLanding;
        boolean article = gui instanceof GuiBookEntry;
        List<BookEntry> entries;
        if (gui instanceof GuiBookEntry page) {
            entries = List.of(page.getEntry());
        } else if (gui instanceof GuideCategoryAccess view) {
            BookCategory selected = view.friendsGuide$getCategory();
            entries = gui.book.getContents().entries.values().stream()
                    .filter(entry -> belongsTo(entry, selected)).toList();
        } else if (wholeBook) {
            entries = List.copyOf(gui.book.getContents().entries.values());
        } else {
            return; // No action scoped to the history or search index.
        }

        // Patchouli rebuilds bookmark tabs after edits. Keep exactly one pair, using the
        // same category identity for both directions instead of its translated title.
        gui.removeDrawablesIf(tab -> tab instanceof GuideReadButton || tab instanceof GuiButtonBookMarkRead);
        int base = gui.bookTop + GuiBook.TOP_PADDING + GuiBook.PAGE_HEIGHT - 10;
        boolean occupied = gui.children().stream().anyMatch(tab ->
                tab instanceof GuiButtonBookBookmark mark && mark.getY() == base - 10);
        int minusY = occupied ? gui.bookTop + 5 : base - 12;
        if (!article) {
            gui.addRenderableWidget(new GuideReadButton(gui, base, entries, true, false,
                    wholeBook ? "Пометить всю книгу как прочитанную" : "Пометить главу как прочитанную"));
        }
        gui.addRenderableWidget(new GuideReadButton(gui, minusY, entries, false, wholeBook,
                wholeBook ? "Пометить всю книгу как непрочитанную"
                        : article ? "Пометить статью как непрочитанную" : "Пометить главу как непрочитанную"));
        // Patchouli marks an article read *after* screen init. Its single action always returns to the list.
        if (!article) updateAvailability(gui, entries);
    }

    private static boolean belongsTo(BookEntry entry, BookCategory selected) {
        for (var c = entry.getCategory(); c != null; c = c.getParentCategory()) {
            if (c == selected) return true;
        }
        return false;
    }

    private GuideReadButton(GuiBook gui, int y, List<BookEntry> entries, boolean read,
                            boolean requireShift, String label) {
        super(gui, gui.bookLeft + GuiBook.FULL_WIDTH, y, 308, 31, 13, 11,
                button -> ((GuideReadButton) button).apply(Screen.hasShiftDown()), Component.literal(label));
        this.entries = entries;
        this.read = read;
        this.requireShift = requireShift;
        details = requireShift
                ? List.of(getMessage(), Component.literal("Удерживай Shift при нажатии").withStyle(ChatFormatting.GOLD))
                : gui instanceof GuideCategoryAccess
                ? List.of(getMessage(), Component.literal("Вместе с подразделами").withStyle(ChatFormatting.GRAY))
                : List.of(getMessage());
    }

    private static void updateAvailability(GuiBook gui, List<BookEntry> entries) {
        var viewed = new HashSet<>(PersistentData.data.getBookData(gui.book).viewedEntries);
        for (var widget : gui.children()) {
            if (widget instanceof GuideReadButton tab) {
                tab.active = entries.stream().anyMatch(e -> !e.isLocked() && viewed.contains(e.getId()) != tab.read);
            }
        }
    }

    private void apply(boolean shift) {
        if (!active || requireShift && !shift) return;
        var viewed = PersistentData.data.getBookData(parent.book).viewedEntries;
        var updated = new HashSet<>(viewed);
        var changed = new ArrayList<BookEntry>();
        for (var entry : entries) {
            if (entry.isLocked()) continue;
            if (read ? updated.add(entry.getId()) : updated.remove(entry.getId())) changed.add(entry);
        }
        if (changed.isEmpty()) return;
        if (read) changed.forEach(entry -> viewed.add(entry.getId()));
        else viewed.removeIf(id -> !updated.contains(id));
        changed.forEach(BookEntry::markReadStateDirty);
        PersistentData.save();

        // An open entry is marked read again when Patchouli restores its screen.
        if (parent instanceof GuiBookEntry page) {
            var stack = parent.book.getContents().guiStack;
            while (stack.peek() instanceof GuiBookEntry prior && prior.getEntry() == page.getEntry()) stack.pop();
            parent.displayLexiconGui(stack.isEmpty() ? new GuiBookLanding(parent.book) : stack.pop(), false);
        } else {
            updateAvailability(parent, entries);
        }
    }

    @Override public List<Component> getTooltipLines() {
        if (active) return details;
        return List.of(Component.literal(read ? "Всё уже прочитано" : "Все статьи уже отмечены как непрочитанные"));
    }

    @Override public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int x = getX(), y = getY();
        boolean hover = isHoveredOrFocused();
        GuiBook.drawFromTexture(graphics, parent.book, x, y, 285, 160, 13, 10);
        GuiBook.drawFromTexture(graphics, parent.book, x + 1, y, u + (hover && active ? 11 : 0), v, 11, 11);
        graphics.drawString(parent.getMinecraft().font, read ? "+" : "-", x + 1, y,
                !active ? 0x9B9589 : read ? 0x55FF55 : 0xFFB343, true);
        if (hover) parent.setTooltip(getTooltipLines());
    }
}
