package friends.nature;

import dev.ftb.mods.ftblibrary.sidebar.SidebarButtonManager;
import dev.ftb.mods.ftblibrary.sidebar.SidebarGroupGuiButton;
import dev.ftb.mods.ftblibrary.sidebar.SidebarGuiButton;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.appleseed.appleseed.client.screen.InventoryScreenButton;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** One instance per player inventory. The original widgets still own their callbacks. */
@EventBusSubscriber(value = Dist.CLIENT, modid = "friends_nature_compat")
public final class InventoryPanel implements Renderable, GuiEventListener {
    private final InventoryScreen screen;
    private final List<Cell> cells = new ArrayList<>();
    private InventoryLayout layout;
    private int lastLeft;
    private boolean lastBook;

    private InventoryPanel(InventoryScreen screen) { this.screen = screen; }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void attach(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof InventoryScreen inv) || Minecraft.getInstance().screen != inv) return;
        InventoryPanel panel = new InventoryPanel(inv);
        InventoryScreenButton diet = null;
        SidebarGroupGuiButton group = null;
        for (var widget : event.getListenersList()) {
            if (widget instanceof InventoryPanel) return;
            if (widget instanceof InventoryScreenButton button) diet = button;
            if (widget instanceof SidebarGroupGuiButton button) group = button;
        }
        if (group != null) {
            for (var entry : SidebarButtonManager.INSTANCE.getButtonList()) {
                String id = entry.getSidebarButton().getId().toString();
                if (diet != null && id.equals("appleseed:diet")) continue;
                panel.addSidebar(entry, id);
            }
            event.removeListener(group);
        }
        panel.add("fishing", 30, new ItemStack(Items.TROPICAL_FISH),
                () -> Minecraft.getInstance().setScreen(new AtlasScreen(inv)));
        if (diet != null) {
            panel.add("diet", 40, new ItemStack(Items.COOKED_CHICKEN), diet::onPress);
            event.removeListener(diet);
        }
        panel.add("preferences", 50, new ItemStack(Items.COMPARATOR),
                () -> Minecraft.getInstance().setScreen(new PreferencesScreen(inv)));
        panel.cells.sort(Comparator.comparingInt(c -> c.rank));
        panel.arrange();
        event.addListener(panel);
        for (Cell button : panel.cells) event.addListener(button);
    }

    private void add(String key, int rank, ItemStack icon, Runnable action) {
        cells.add(new Cell(key, rank, icon, action, null));
    }

    private void addSidebar(SidebarGuiButton entry, String id) {
        String key = switch (id) {
            case "ftblibrary:toggle/gamemode" -> "mode";
            case "ftblibrary:toggle/day" -> "day";
            case "ftblibrary:toggle/night" -> "night";
            case "ftblibrary:toggle/rain" -> "rain";
            case "ftbteams:my_team" -> "team";
            case "ftbquests:quests" -> "quests";
            case "appleseed:diet" -> "diet";
            case "ftblibrary:config" -> "settings";
            default -> "";
        };
        int rank = switch (key) {
            case "mode" -> 0;
            case "day" -> 1;
            case "night" -> 2;
            case "rain" -> 3;
            case "team" -> 10;
            case "quests" -> 20;
            case "diet" -> 40;
            case "settings" -> 70;
            default -> 60;
        };
        cells.add(new Cell(key, rank, ItemStack.EMPTY,
                () -> entry.getSidebarButton().clickButton(Screen.hasShiftDown()), entry));
    }

    private void arrange() {
        int left = screen.getGuiLeft();
        boolean book = screen.getRecipeBookComponent().isVisible();
        boolean changed = layout == null || lastBook != book || lastLeft != left;
        int commands = 0, entries = 0;
        for (Cell c : cells) {
            boolean allowed = c.allowed();
            changed |= c.available != allowed;
            c.available = allowed;
            if (allowed) {
                if (c.command()) commands++;
                else entries++;
            }
        }
        if (!changed) return;
        lastBook = book;
        lastLeft = left;
        layout = InventoryLayout.fit(screen.width, screen.height, left, book, commands, entries);
        int index = 0;
        for (Cell c : cells) {
            c.visible = c.available && !layout.hidden();
            if (!c.visible) continue;
            var box = layout.cell(index++);
            c.setRectangle(box.w(), box.h(), box.x(), box.y());
            c.label = !c.command() && layout.labels();
            c.setTooltip(c.tooltip());
        }
        // FTB's own integration registers this exclusion with JEI, EMI and REI.
        var b = layout.frame();
        SidebarGroupGuiButton.lastDrawnArea = new Rect2i(b.x(), b.y(), b.w(), b.h());
    }

    private static InventoryPanel find(InventoryScreen inv) {
        for (var widget : inv.children()) {
            if (widget instanceof InventoryPanel p) return p;
        }
        return null;
    }

    // On narrow screens the open recipe book skips the inventory's widget pass entirely.
    // Reflow beforehand so invisible buttons and the JEI exclusion disappear together.
    @SubscribeEvent
    public static void beforeRender(ScreenEvent.Render.Pre event) {
        if (event.getScreen() instanceof InventoryScreen inv) {
            InventoryPanel p = find(inv);
            if (p != null) p.arrange();
        }
    }

    public static boolean contains(InventoryScreen inv, double x, double y) {
        InventoryPanel p = find(inv);
        return p != null && p.layout.frame().contains(x, y);
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (!layout.frame().contains(x, y)) return false;
        if (button != 0 || !screen.getMenu().getCarried().isEmpty()) return true;
        for (Cell c : cells) if (c.isMouseOver(x, y)) return false;
        return true;
    }

    @Override public boolean isFocused() { return false; }
    @Override public void setFocused(boolean value) {}

    @Override public void render(GuiGraphics g, int mx, int my, float tick) {
        if (layout.hidden()) return;
        var box = layout.frame();
        int x = box.x(), y = box.y(), right = x + box.w(), bottom = y + box.h();
        g.fill(x, y, right, bottom, 0xc4122028);
        if (layout.commands() > 0 && layout.separatorY() < bottom - 2) {
            int line = layout.separatorY();
            g.fill(x + 3, line, right - 3, line + 1, 0x665f999c);
        }
    }

    private final class Cell extends AbstractButton {
        final String key;
        final int rank;
        final ItemStack icon;
        final Runnable action;
        final SidebarGuiButton source;
        final Component shortcut;
        boolean available, label;

        Cell(String key, int rank, ItemStack icon, Runnable action, SidebarGuiButton source) {
            super(0, 0, 20, 20, Component.translatable(key.isEmpty()
                    ? source.getSidebarButton().getLangKey() : "friends.menu." + key));
            this.key = key;
            this.rank = rank;
            this.icon = icon;
            this.action = action;
            this.source = source;
            this.shortcut = key.equals("preferences") ? CaveClient.preferencesShortcut() : null;
        }

        boolean command() { return rank < 10; }
        boolean allowed() {
            return source == null || source.isEnabled() && source.getSidebarButton().canSee();
        }

        Tooltip tooltip() {
            if (key.equals("preferences")) {
                var name = Component.translatable("key.friends_nature.spiders");
                if (shortcut != null) name.append(" (").append(shortcut).append(")");
                return Tooltip.create(name);
            }
            if (!label) return Tooltip.create(getMessage());
            return switch (key) {
                case "fishing", "diet", "settings" -> Tooltip.create(Component.translatable("friends.menu." + key + ".hint"));
                default -> null;
            };
        }

        @Override public void onPress() {
            if (!visible || !allowed() || !screen.getMenu().getCarried().isEmpty()) return;
            action.run();
        }

        @Override protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }

        @Override protected void renderWidget(GuiGraphics g, int mx, int my, float partialTick) {
            var minecraft = Minecraft.getInstance();
            var font = minecraft.font;
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            boolean hot = isHovered() || isFocused() && minecraft.getLastInputType().isKeyboard();
            int accent = command() ? 0xffffce77 : 0xff8fe8d2;
            if (hot) {
                g.fill(x, y, x + w, y + h, command() ? 0xb55d4c37 : 0xb532615f);
                g.fill(x, y, x + 1, y + h, accent);
            }
            int ix = label ? x + 2 : x + (w - 12) / 2, iy = y + (h - 12) / 2;
            // Keep FTB's badges in the same 16 px coordinate system as their icon.
            g.pose().pushPose();
            g.pose().translate(ix, iy, 0);
            g.pose().scale(0.75f, 0.75f, 1f);
            if (source == null) g.renderItem(icon, 0, 0);
            else {
                var button = source.getSidebarButton();
                button.getData().icon().draw(g, 0, 0, 16, 16);
                for (var overlay : button.getExtraRenderers()) overlay.render(g, font, 16);
            }
            g.pose().popPose();
            if (source != null && isHovered() && (Screen.hasShiftDown() || key.equals("quests") || key.equals("team")))
                screen.setTooltipForNextRenderPass(source.getSidebarButton().getTooltip(Screen.hasShiftDown()).stream()
                        .map(Component::getVisualOrderText).toList());
            if (!label) return;
            int color = hot ? accent : key.equals("settings") ? 0xffb3c9ce : 0xfff0f3e7;
            int inset = 17, textWidth = w - inset - 2;
            int textY = y + (h - font.lineHeight) / 2 + 1;
            int labelWidth = font.width(getMessage());
            if (labelWidth <= textWidth) g.drawString(font, getMessage(), x + inset, textY, color, false);
            else g.drawString(font, font.substrByWidth(getMessage(), textWidth - font.width("…")).getString() + "…",
                    x + inset, textY, color, false);
            // A long remapped key stays in the tooltip without widening the menu.
            if (shortcut != null) {
                int keyWidth = font.width(shortcut);
                if (labelWidth + 3 + keyWidth <= textWidth)
                    g.drawString(font, shortcut, x + w - keyWidth - 2, textY, hot ? accent : 0xff9cb9bf, false);
            }
        }
    }
}
