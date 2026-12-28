package friends.nature;

import com.railwayteam.railways.content.custom_tracks.phantom.PhantomSpriteManager;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.TextureAtlasStitchedEvent;

@EventBusSubscriber(value = Dist.CLIENT, modid = "friends_nature_compat")
public final class PhantomAtlas {
    @SubscribeEvent
    public static void onAtlasReady(TextureAtlasStitchedEvent event) {
        // Request one native visibility pass on the next render tick. Missing
        // or replaced sprites do not keep the manager spinning every frame.
        if (InventoryMenu.BLOCK_ATLAS.equals(event.getAtlas().location())) {
            PhantomSpriteManager.hasChanged = true;
        }
    }
}
