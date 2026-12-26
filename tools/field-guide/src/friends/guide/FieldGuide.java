package friends.guide;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import vazkii.patchouli.api.PatchouliAPI;
import vazkii.patchouli.common.item.PatchouliDataComponents;

@Mod(FieldGuide.MOD_ID)
public final class FieldGuide {
    public static final String MOD_ID = "friends_guide";
    public static final ResourceLocation BOOK = ResourceLocation.fromNamespaceAndPath(MOD_ID, "field_guide");
    static final String CLAIMED = "friends_guide_received";
    // Ars Nouveau 5.14 checks this before adding its first-login notebook.
    static final String ARS_SEEN = "an_book_";

    public FieldGuide() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, FieldGuide::onLogin);
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) return;
        var data = player.getPersistentData();
        var persist = data.getCompound(Player.PERSISTED_NBT_TAG);
        if (persist.getBoolean(CLAIMED)) return;
        var guide = PatchouliAPI.get().getBookStack(BOOK);
        if (!isGuide(guide)) return;
        var inventory = player.getInventory();
        boolean carried = inventory.items.stream().anyMatch(FieldGuide::isGuide)
                || inventory.offhand.stream().anyMatch(FieldGuide::isGuide);
        // Keep full inventories intact and try again on the next login.
        mark(persist, carried || inventory.getFreeSlot() >= 0 && inventory.add(guide.copy()));
        data.put(Player.PERSISTED_NBT_TAG, persist);
    }

    static boolean isGuide(ItemStack stack) {
        return !stack.isEmpty() && BOOK.equals(stack.get(PatchouliDataComponents.BOOK));
    }

    static void mark(CompoundTag persist, boolean delivered) {
        persist.putBoolean(ARS_SEEN, true);
        if (delivered) persist.putBoolean(CLAIMED, true);
    }
}
