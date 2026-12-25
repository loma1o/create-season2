package friends.russian;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** A client resource pack, independent of the selected language and existing options.txt. */
@Mod(value = "friends_russian", dist = Dist.CLIENT)
public final class Russian {
    public Russian(IEventBus modBus) {
        modBus.addListener(Russian::packs);
        NeoForge.EVENT_BUS.addListener(Russian::tooltip);
        NeoForge.EVENT_BUS.addListener(Russian::systemNotice);
    }

    private static void packs(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) return;
        event.addPackFinders(ResourceLocation.fromNamespaceAndPath("friends_russian", "resourcepacks/russian"),
                PackType.CLIENT_RESOURCES, Component.literal("Create Friends • Русский перевод"),
                PackSource.BUILT_IN, true, Pack.Position.TOP);
    }

    public static boolean active() {
        return I18n.exists("friends_russian.active");
    }

    // Only the pinned server templates. The signed player-chat event has a different type.
    private static void systemNotice(ClientChatReceivedEvent.System event) {
        if (!active()) return;
        var before = event.getMessage();
        var after = PrintedText.notice(before);
        if (after != before) event.setMessage(after);
    }

    // Migrations and sale logic still use the original item and numeric tags.
    private static void tooltip(ItemTooltipEvent event) {
        var stack = event.getItemStack();
        if (!active()) return;
        if (event.getEntity() != null && Screen.hasShiftDown()) {
            PrintedText.computerHelp(BuiltInRegistries.ITEM.getKey(stack.getItem()), event.getToolTip());
        }
        var data = stack.get(DataComponents.CUSTOM_DATA);
        if (data != null && data.contains("reelrivals")) {
            PrintedText.equipment(event.getToolTip(), stack.has(DataComponents.CUSTOM_NAME));
        }
    }
}
