package friends.maritime;

import dev.engine_room.flywheel.impl.BackendManagerImpl;
import net.irisshaders.iris.api.v0.IrisApi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Refresh visual ownership once when the user toggles shaders, outside any render pass. */
@EventBusSubscriber(modid="friends_maritime_weather",value=Dist.CLIENT)
public final class RenderingPolicy {
    private static ClientLevel lastLevel;
    private static boolean lastShaders;
    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var level=Minecraft.getInstance().level;
        if(level==null){lastLevel=null;return;}
        boolean shaders=IrisApi.getInstance().isShaderPackInUse();
        if(lastLevel!=level){lastLevel=level;lastShaders=shaders;return;}
        if(lastShaders!=shaders){
            lastShaders=shaders;
            BackendManagerImpl.onReloadLevelRenderer(level);
        }
    }
}
