package friends.maritime;
import java.util.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.*;

@EventBusSubscriber(modid="friends_maritime_weather")
public final class FishingCrafting {
    public static final ThreadLocal<ServerPlayer> PLAYER=new ThreadLocal<>();
    private static volatile Map<Object,ResourceLocation> gated=Map.of();
    private FishingCrafting() {}
    private static void refresh(MinecraftServer server) {
        var result=new IdentityHashMap<Object,ResourceLocation>();
        for(var holder:server.getRecipeManager().getRecipes()) {
            String path=holder.id().getPath();
            if(holder.id().getNamespace().equals("reelrivals")&&(path.startsWith("rod_")||path.startsWith("bait_")||path.startsWith("lure_")))result.put(holder.value(),holder.id());
        }
        gated=Collections.unmodifiableMap(result);
    }
    public static boolean allowed(Object recipe) {
        var id=gated.get(recipe);if(id==null)return true;
        var player=PLAYER.get();return player!=null&&player.getRecipeBook().contains(id);
    }
    @SubscribeEvent public static void started(ServerStartedEvent e) {refresh(e.getServer());}
    @SubscribeEvent public static void sync(OnDatapackSyncEvent e) {refresh(e.getPlayerList().getServer());}
    @SubscribeEvent public static void stopped(ServerStoppedEvent e) {gated=Map.of();PLAYER.remove();}
}
