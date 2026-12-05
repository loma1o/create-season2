package friends.maritime;

import dev.ashok.sablewaves.ocean.OceanConditions;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

@EventBusSubscriber(modid = "friends_maritime_weather", value = Dist.CLIENT)
public final class ClientSea {
    @SubscribeEvent
    public static void leaveWorld(ClientPlayerNetworkEvent.LoggingOut event) {
        if (ModList.get().isLoaded("iris")) ShaderSea.clear();
    }

    public static void update(OceanConditions ocean, Level level, double t) {
        if (Wind.active(level)) {
            var pos = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            LocalSea.weather(level, ocean, pos.x, pos.z);
        }
        ocean.updateAt(level, t);
    }
}
