package friends.maritime;

import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.world.phys.Vec3;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

final class ShipSnowHistory {
    private record Cover(double density, long seen) {}
    private static final Map<ClientSubLevel, Map<Vec3, Cover>> ships = new WeakHashMap<>();

    // Wind adds fresh snow. Only thaw or immersion takes existing grains away.
    static int accumulate(ClientSubLevel ship, Vec3 face, int fresh, int seasonalLimit, long tick) {
        if (ship == null) return fresh;
        var patches = ships.computeIfAbsent(ship, ignored -> new HashMap<>());
        var old = patches.get(face);
        double previous = old == null ? 0 : old.density;
        long elapsed = old == null ? 1 : Math.clamp(tick - old.seen, 0, 40);
        double density = Math.min(seasonalLimit,
                Math.max(previous, Math.min(fresh, previous + elapsed / 10.0)));
        if (density > 0) patches.put(face, new Cover(density, tick));
        else patches.remove(face);
        return (int)Math.round(density);
    }

    static void wash(ClientSubLevel ship, Vec3 face) {
        var patches = ships.get(ship);
        if (patches != null) patches.remove(face);
    }

    static boolean present(ClientSubLevel ship, Vec3 face) {
        var patches = ships.get(ship);
        return patches != null && patches.containsKey(face);
    }

    static void prune(long tick) {
        ships.entrySet().removeIf(entry -> {
            entry.getValue().values().removeIf(p -> tick - p.seen > 1200 || p.seen > tick);
            return entry.getKey().isRemoved() || entry.getValue().isEmpty();
        });
    }

    static void clear() { ships.clear(); }
}
