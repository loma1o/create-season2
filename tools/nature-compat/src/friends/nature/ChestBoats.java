package friends.nature;

import com.google.common.collect.ImmutableList;
import com.teamabnormals.boatload.core.api.BoatloadBoatType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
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
}
