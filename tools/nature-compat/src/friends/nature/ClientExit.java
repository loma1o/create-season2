package friends.nature;

import com.mojang.logging.LogUtils;
import dev.uncandango.alltheleaks.feature.common.mods.minecraft.MemoryMonitor;
import java.lang.management.ManagementFactory;
import net.minecraft.Util;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** Keep both mods' shutdown work. Avoid performing the same explicit collection twice. */
@EventBusSubscriber(value = Dist.CLIENT, modid = "friends_nature_compat")
public final class ClientExit {
    private static final ExitCollection GATE = new ExitCollection();
    private ClientExit() {}

    private static long fullCollections() {
        try {
            for (var collector : ManagementFactory.getGarbageCollectorMXBeans())
                if ("G1 Old Generation".equals(collector.getName())) return collector.getCollectionCount();
        } catch (RuntimeException | LinkageError unavailable) {
            // Fall back to the AllTheLeaks timestamp.
        }
        return -1;
    }

    private static long lastCollection() {
        try {
            if (!MemoryMonitor.isExplicitGcDisabled()) return MemoryMonitor.lastRunGc();
        } catch (RuntimeException | LinkageError unavailable) {
            // Without either observation, perform the deferred request normally.
        }
        return -1;
    }

    @SubscribeEvent
    public static void opened(ServerStartedEvent event) {
        if (!event.getServer().isDedicatedServer()) GATE.opened(true);
    }

    @SubscribeEvent
    public static void multiplayer(ClientPlayerNetworkEvent.LoggingIn event) {
        if (event.getConnection() != null && !event.getConnection().isMemoryConnection()) GATE.opened(false);
    }

    // DH cleans up in ClientPacketListener.close(), before the NeoForge logout callback.
    public static void disconnect() {
        GATE.leaving(Util.getMillis());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void stopping(ServerStoppingEvent event) {
        if (!event.getServer().isDedicatedServer()) GATE.leaving(Util.getMillis());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void start(ServerStoppedEvent event) {
        if (!event.getServer().isDedicatedServer()) GATE.start(Util.getMillis(), fullCollections());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void complete(ServerStoppedEvent event) {
        if (event.getServer().isDedicatedServer()) return;
        Runtime rt = Runtime.getRuntime();
        long last = lastCollection(), count = fullCollections();
        if (GATE.complete(Util.getMillis(), last, count, rt.totalMemory() - rt.freeMemory(), rt.maxMemory())) {
            LogUtils.getLogger().info("[FriendsMemory] Running deferred DH collection as a fallback");
            System.gc();
        }
    }

    public static boolean shareCollection() {
        if (Boolean.getBoolean("friends.repeatExitGc")) return false;
        Runtime rt = Runtime.getRuntime();
        var decision = GATE.request(Util.getMillis(), rt.totalMemory() - rt.freeMemory(), rt.maxMemory());
        if (decision == ExitCollection.Decision.RUN) return false;
        LogUtils.getLogger().info("[FriendsMemory] DH unload collection at local shutdown: {}", decision);
        return true;
    }
}
