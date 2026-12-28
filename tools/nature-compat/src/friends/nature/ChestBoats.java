package friends.nature;

import com.google.common.collect.ImmutableList;
import com.teamabnormals.boatload.core.api.BoatloadBoatType;
import com.teamabnormals.boatload.core.other.BoatloadItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import java.util.List;
import java.util.function.Supplier;

public final class ChestBoats {
    // Every Compat can add large/furnace boats for a wood with no chest boat.
    // Never edit the global type list, since the other vehicles still work.
    public static ImmutableList<BoatloadBoatType> available(ImmutableList<BoatloadBoatType> all, boolean needBase) {
        var result = ImmutableList.<BoatloadBoatType>builder();
        for (var type : all) {
            if (present(type.chestBoat()) && (!needBase || present(type.boat()))) result.add(type);
        }
        return result.build();
    }

    private static boolean present(Supplier<Item> slot) {
        Item item = slot == null ? null : slot.get();
        return item != null && item != Items.AIR;
    }

    // getTypeFromBoatItem falls back to OAK even for dirt. Require a real
    // vehicle before the special recipe reads its chest-boat supplier.
    private static boolean supportsChest(Item item) {
        if (item == Items.MINECART) return true;
        for (var type : BoatloadBoatType.values()) {
            if (type.boat() != null && type.boat().get() == item) return present(type.chestBoat());
        }
        return false;
    }

    public static CraftingInput specialInput(CraftingInput input) {
        if (input.ingredientCount() != 2) return CraftingInput.EMPTY;
        ItemStack chest = ItemStack.EMPTY, vehicle = ItemStack.EMPTY;
        for (int i = 0; i < input.size(); i++) {
            var stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.is(BoatloadItemTags.ADDITIONAL_CHESTS_ALLOWED_IN_VEHICLES)) chest = stack;
            else vehicle = stack;
        }
        if (chest.isEmpty() || vehicle.isEmpty() || !supportsChest(vehicle.getItem())) return CraftingInput.EMPTY;
        // The native recipe indexes the other stack as 1 - chestSlot.
        // Preserve the actual stacks when the two occupied slots have a gap.
        return input.size() == 2 ? input : CraftingInput.of(2, 1, List.of(vehicle, chest));
    }
}
