package friends.nature;

import com.mojang.logging.LogUtils;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.slf4j.Logger;

/** Remove only entries owned by a departed world, after its users have stopped. */
@EventBusSubscriber(modid="friends_nature_compat")
public final class WorldCacheCleanup {
    private static final Logger LOG = LogUtils.getLogger();
    private static final String TEMP = "com.momosoftworks.coldsweat.common.capability.handler.EntityTempManager";
    private static final String DH = "com.seibel.distanthorizons.coreapi.DependencyInjection.WorldGeneratorInjector";
    private static final String WRAPPER = "com.seibel.distanthorizons.common.wrappers.world.ServerLevelWrapper_neoforge";
    private WorldCacheCleanup() {}

    // Optional integrations. Resolve only on unload and never link a client class on a server.
    private static Object field(Object owner, String name) throws ReflectiveOperationException {
        Class<?> type = owner instanceof String s ? Class.forName(s) : owner.getClass();
        while (type != null) {
            try {
                Field f = type.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(owner instanceof String ? null : owner);
            } catch (NoSuchFieldException missing) {
                type = type.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }

    private static int prune(String type, Predicate<Object> matches, String... path) {
        try {
            Object value = type;
            for (String part : path) {
                value = field(value, part);
                if (value == null) return 0;
            }
            if (!(value instanceof Map<?,?> map)) throw new IllegalStateException("Expected a map");
            int before = map.size();
            map.keySet().removeIf(matches);
            return before - map.size();
        } catch (ClassNotFoundException absent) {
            return 0;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            LOG.warn("[FriendsMemory] Skipping {}.{}", type, String.join(".", path), failure);
            return 0;
        }
    }

    private static boolean belongsTo(Object wrapper, Predicate<Object> matches) {
        if (wrapper == null || !wrapper.getClass().getName().equals(WRAPPER)) return false;
        try {
            return matches.test(field(wrapper, "level"));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        Predicate<Object> level = key -> key instanceof ServerLevel l && l.getServer() == event.getServer();
        Predicate<Object> entity = key -> key instanceof Entity e && level.test(e.level());
        int whales = prune("com.github.alexthe666.alexsmobs.event.ServerEvents", level, "BEACHED_CACHALOT_WHALE_SPAWNER_MAP");
        int sonars = prune("org.rassvet.create_echo_radars.content.sonar.SonarScanManager", level, "INSTANCES");
        int caps = prune(TEMP, entity, "CAP_CACHE", "cache");
        int mods = prune(TEMP, entity, "TEMP_MODIFIER_IMMUNITIES", "cache");
        int generators = prune(DH, k -> belongsTo(k, level), "INSTANCE", "worldGeneratorByLevelWrapper");
        LOG.info("[FriendsMemory] Stopped server entries released whales={} sonar={} temperature={} immunity={} DH={}",
                whales, sonars, caps, mods, generators);
    }

    @SubscribeEvent
    public static void unloaded(LevelEvent.Unload event) {
        if (!(event.getLevel() instanceof Level level) || !level.isClientSide()) return;
        Predicate<Object> entity = key -> key instanceof Entity e && e.level() == level;
        int caps = prune(TEMP, entity, "CAP_CACHE", "clientCache", "cache");
        int rides = prune("strm.emfcompat.core.SubLevelHeight", entity, "RIDES");
        boolean waves = false;
        try {
            Object renderer = field("dev.ashok.sablewaves.client.WaveOverlayRenderer", "ACTIVE");
            if (renderer != null) {
                // The next render recreates the ocean if its level has changed.
                Field owner = renderer.getClass().getDeclaredField("oceanLevel");
                owner.setAccessible(true);
                if (owner.get(renderer) == level) {
                    owner.set(renderer, null);
                    waves = true;
                }
            }
        } catch (ClassNotFoundException absent) {
            // Optional client mod.
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            LOG.warn("[FriendsMemory] Skipping wave overlay", failure);
        }
        boolean outline = false;
        try {
            // Fabric only overwrites this field when the next block outline is drawn.
            Object context = field(field(level, "levelRenderer"), "context");
            if (context != null && context.getClass().getName().equals(
                    "net.fabricmc.fabric.impl.client.rendering.WorldRenderContextImpl")) {
                Field viewer = context.getClass().getDeclaredField("entity");
                viewer.setAccessible(true);
                if (entity.test(viewer.get(context))) {
                    viewer.set(context, null);
                    outline = true;
                }
            }
        } catch (NoSuchFieldException absent) {
            LOG.debug("[FriendsMemory] Block outline integration unavailable", absent);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            LOG.warn("[FriendsMemory] Skipping block outline", failure);
        }
        LOG.info("[FriendsMemory] Unloaded client entries released temperature={} rides={} waves={} outline={}",
                caps, rides, waves, outline);
    }
}
