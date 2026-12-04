package friends.chunkystartup;

import com.seibel.distanthorizons.core.dependencyInjection.ModAccessorInjector;
import com.seibel.distanthorizons.core.wrapperInterfaces.modAccessor.IChunkyAccessor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

@Mod(value = "friends_chunky_startup", dist = Dist.CLIENT)
public final class ChunkyStartup {
    private static volatile boolean pending;

    public ChunkyStartup() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, ServerStartedEvent.class, ChunkyStartup::started);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, false, ServerStoppingEvent.class, event -> close());
    }

    private static void started(ServerStartedEvent event) {
        synchronized (ChunkyStartup.class) {
            pending = true;
        }
        IChunkyAccessor accessor = ModAccessorInjector.INSTANCE.get(IChunkyAccessor.class);
        if (accessor != null) {
            accessor.tryRunFirstTimeSetup();
        }
    }

    private static synchronized void close() {
        pending = false;
    }

    // A client process may host several successive worlds, each with a fresh Chunky API.
    public static void bindWhenReady(Runnable bind) {
        if (pending) {
            synchronized (ChunkyStartup.class) {
                if (pending) {
                    bind.run();
                    pending = false;
                }
            }
        }
    }
}
