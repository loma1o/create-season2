package friends.ores;

import com.google.gson.JsonArray;
import java.util.Arrays;
import java.util.List;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class MiningChart implements IRecipeCategory<MiningChart.Profile> {
    static final RecipeType<Profile> TYPE = RecipeType.create("friends_ore_guide", "ore_heights", Profile.class);
    private static final int LEFT = 3, WIDTH = 150, TOP = 23, BASE = 63;
    private final IDrawable icon;

    record Profile(List<ItemStack> items, int minY, double[] chances, double peak) {
        static Profile from(List<ItemStack> items, JsonArray bands) {
            int minY = Integer.MAX_VALUE;
            int maxY = Integer.MIN_VALUE;
            for (var entry : bands) {
                var band = entry.getAsJsonArray();
                minY = Math.min(minY, band.get(0).getAsInt());
                maxY = Math.max(maxY, band.get(1).getAsInt());
            }
            double[] chances = new double[maxY - minY + 1];
            for (var entry : bands) {
                var b = entry.getAsJsonArray();
                int lo = b.get(0).getAsInt(), hi = b.get(1).getAsInt();
                double attempts = b.get(2).getAsDouble();
                boolean uniform = b.get(3).getAsString().equals("uniform");
                int half = (hi - lo) / 2;
                int pairs = (half + 1) * (hi - lo - half + 1);
                for (int y = lo; y <= hi; y++) {
                    // A zero-plateau trapezoid is the sum of two independent uniform integer draws.
                    double probability = uniform ? 1.0 / (hi - lo + 1)
                            : (1 + Math.min(half, Math.min(y - lo, hi - y))) / (double) pairs;
                    chances[y - minY] += attempts * probability;
                }
            }
            return new Profile(List.copyOf(items), minY, chances, Arrays.stream(chances).max().orElseThrow());
        }

        int indexAt(int column) {
            return (int) Math.round((chances.length - 1) * column / (double) (WIDTH - 1));
        }
    }

    MiningChart(IGuiHelper gui) { icon = gui.createDrawableItemLike(Items.IRON_PICKAXE); }
    @Override public RecipeType<Profile> getRecipeType() { return TYPE; }
    @Override public Component getTitle() { return Component.literal("Высоты руд"); }
    @Override public IDrawable getIcon() { return icon; }
    @Override public int getWidth() { return 157; }
    @Override public int getHeight() { return 78; }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Profile profile, IFocusGroup focus) {
        builder.addOutputSlot(3, 2).addItemStacks(profile.items());
    }

    @Override
    public void draw(Profile p, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        g.drawString(font, "Частота попыток", 23, 6, 0xff404040, false);
        g.fill(LEFT, TOP, LEFT + WIDTH, BASE + 1, 0xff25313a);
        for (int x = 0; x < WIDTH; x++) {
            int index = p.indexAt(x);
            int bar = (int) Math.ceil(p.chances()[index] / p.peak() * (BASE - TOP));
            int color = (int) mouseX == LEFT + x && mouseY >= TOP && mouseY <= BASE ? 0xffffce72 : 0xff73cbd5;
            g.fill(LEFT + x, BASE - bar, LEFT + x + 1, BASE, color);
        }
        String low = "Y " + p.minY(), high = "Y " + (p.minY() + p.chances().length - 1);
        g.drawString(font, low, LEFT, BASE + 4, 0xff404040, false);
        g.drawString(font, high, LEFT + WIDTH - font.width(high), BASE + 4, 0xff404040, false);
    }

    @Override
    public void getTooltip(ITooltipBuilder tip, Profile p, IRecipeSlotsView slots, double x, double y) {
        if (x < LEFT || x >= LEFT + WIDTH || y < TOP || y > BASE) return;
        int i = p.indexAt((int) x - LEFT);
        tip.add(Component.literal("Y=" + (p.minY() + i) + " · " + Math.round(100 * p.chances()[i] / p.peak()) + "% от пика"));
        tip.add(Component.literal("Базовые попытки генерации жил."));
        tip.add(Component.literal("Состав породы и биом влияют на добычу."));
    }
}
