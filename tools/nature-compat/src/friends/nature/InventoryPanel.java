package friends.nature;

import dev.ftb.mods.ftblibrary.sidebar.SidebarButtonManager;
import dev.ftb.mods.ftblibrary.sidebar.SidebarGroupGuiButton;
import dev.ftb.mods.ftblibrary.sidebar.SidebarGuiButton;
import friends.nature.mixin.RecipeSprites;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.appleseed.appleseed.client.screen.InventoryScreenButton;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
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
        ImageButton recipes = null;
        InventoryScreenButton diet = null;
        SidebarGroupGuiButton group = null;
        for (var widget : event.getListenersList()) {
            if (widget instanceof InventoryPanel) return;
            if (widget instanceof ImageButton button && button instanceof RecipeSprites access
                    && access.friends$recipeSprites() == RecipeBookComponent.RECIPE_BUTTON_SPRITES) recipes = button;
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
        if (recipes != null) {
            panel.add("recipes", 50, new ItemStack(Items.KNOWLEDGE_BOOK), recipes::onPress);
            event.removeListener(recipes);
        }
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
        layout = InventoryLayout.fit(screen.width, screen.height, left, screen.getGuiTop(), book, commands, entries);
        int index = 0;
        for (Cell c : cells) {
            c.visible = c.available && (!layout.bookOnly() || c.recipes());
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

    public static boolean contains(InventoryScreen inv, double x, double y) {
        for (var widget : inv.children()) {
            if (widget instanceof InventoryPanel p) return p.layout.frame().contains(x, y);
        }
        return false;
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
        arrange();
        var box = layout.frame();
        int x = box.x(), y = box.y(), right = x + box.w(), bottom = y + box.h();
        if (layout.bookOnly()) return;
        g.fill(x + 2, y + 3, right + 2, bottom + 2, 0x6605070a);
        g.fill(x, y + 2, right, bottom - 2, 0xff081318);
        g.fill(x + 2, y, right - 2, bottom, 0xff081318);
        g.fill(x + 1, y + 1, right - 1, bottom - 1, 0xff4c686b);
        g.fill(x + 2, y + 2, right - 2, bottom - 2, 0xff10212a);
        if (layout.commands() > 0) {
            int line = layout.separatorY();
            g.fill(x + 5, line, right - 5, line + 1, 0xff866842);
            g.fill((x + right) / 2 - 2, line, (x + right) / 2 + 2, line + 1, 0xffe6bc74);
        }
    }

    private final class Cell extends AbstractButton {
        final String key;
        final int rank;
        final ItemStack icon;
        final Runnable action;
        final SidebarGuiButton source;
        boolean available, label;

        Cell(String key, int rank, ItemStack icon, Runnable action, SidebarGuiButton source) {
            super(0, 0, 20, 20, Component.translatable(key.isEmpty()
                    ? source.getSidebarButton().getLangKey() : "friends.menu." + key));
            this.key = key;
            this.rank = rank;
            this.icon = icon;
            this.action = action;
            this.source = source;
        }

        boolean command() { return rank < 10; }
        boolean recipes() { return key.equals("recipes"); }
        boolean allowed() {
            return source == null || source.isEnabled() && source.getSidebarButton().canSee();
        }

        Tooltip tooltip() {
            if (!label) return Tooltip.create(getMessage());
            return switch (key) {
                case "fishing", "diet", "recipes", "settings" -> Tooltip.create(Component.translatable("friends.menu." + key + ".hint"));
                default -> null;
            };
        }

        @Override public void onPress() {
            if (!visible || !allowed() || !screen.getMenu().getCarried().isEmpty()) return;
            action.run();
            if (recipes()) arrange();
        }

        @Override protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }

        @Override protected void renderWidget(GuiGraphics g, int mx, int my, float partialTick) {
            var minecraft = Minecraft.getInstance();
            var font = minecraft.font;
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            boolean hot = isHovered() || isFocused() && minecraft.getLastInputType().isKeyboard();
            boolean activeBook = recipes() && lastBook;
            int accent = command() ? 0xffffce77 : 0xff8fe8d2;
            int bg = command() ? 0xff29343a : key.equals("settings") ? 0xff172d36 : 0xff203b45;
            g.fill(x, y, x + w, y + h, hot ? (command() ? 0xff5d4c37 : 0xff32615f) : activeBook ? 0xff27504f : bg);
            g.fill(x, y, x + w, y + 1, hot ? accent : 0x1bffffff);
            if (hot || activeBook) g.fill(x, y + 1, x + 2, y + h, accent);
            boolean tight = w < 94;
            int ix = label ? x + (tight ? 2 : 4) : x + (w - 16) / 2, iy = y + (h - 16) / 2;
            if (source == null) g.renderItem(icon, ix, iy);
            else {
                var button = source.getSidebarButton();
                g.pose().pushPose();
                button.getData().icon().draw(g, ix, iy, 16, 16);
                g.pose().translate(ix, iy, 0);
                for (var overlay : button.getExtraRenderers()) overlay.render(g, font, 16);
                g.pose().popPose();
                if (isHovered() && (Screen.hasShiftDown() || key.equals("quests") || key.equals("team")))
                    screen.setTooltipForNextRenderPass(button.getTooltip(Screen.hasShiftDown()).stream()
                            .map(Component::getVisualOrderText).toList());
            }
            if (!label) return;
            int color = hot || activeBook ? accent : key.equals("settings") ? 0xffb3c9ce : 0xfff0f3e7;
            int inset = tight ? 20 : 23;
            int textWidth = w - inset - (tight ? 2 : 4);
            int textY = y + (h - font.lineHeight) / 2 + 1;
            int measured = font.width(getMessage());
            boolean arrow = measured + 8 < textWidth;
            if (measured <= textWidth) g.drawString(font, getMessage(), x + inset, textY, color, false);
            else g.drawString(font, font.substrByWidth(getMessage(), textWidth - font.width("…")).getString() + "…",
                    x + inset, textY, color, false);
            if (arrow) {
                int a = x + w - 7, b = y + h / 2;
                int tint = hot || activeBook ? accent : 0xff719698;
                int direction = activeBook ? -1 : 1;
                for (int p = -2; p <= 2; p++) {
                    int ax = a + (1 - Math.abs(p)) * direction;
                    g.fill(ax, b + p, ax + 1, b + p + 1, tint);
                }
            }
        }
    }
}
