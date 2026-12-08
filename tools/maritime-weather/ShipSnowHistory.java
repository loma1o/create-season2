package friends.maritime;

import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.world.phys.Vec3;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

final class ShipSnowHistory {
    private record Patch(Vec3 center, boolean edge) {}
    private record Cover(double density, long tick) {}
    private static final Map<ClientSubLevel, Map<Patch, Cover>> ships = new WeakHashMap<>();

    static int approach(ClientSubLevel ship, Vec3 center, boolean edge, int target, long now) {
        if (ship == null) return target;
        var patches = ships.computeIfAbsent(ship, ignored -> new HashMap<>());
        var key = new Patch(center, edge);
        var old = patches.get(key);
        if (target == 0 && old == null) return 0;
        double before = old == null ? 0 : old.density;
        long elapsed = old == null ? 1 : Math.max(0, now - old.tick);
        double value = target > before ? Math.min(target, before + elapsed / 10.0)
                : Math.max(target, before - elapsed / 35.0);
        if (value == 0) patches.remove(key);
        else patches.put(key, new Cover(value, now));
        return (int)Math.round(value);
    }

    static void wash(ClientSubLevel ship, Vec3 center) {
        var patches = ships.get(ship);
        if (patches != null) {
            patches.remove(new Patch(center, false));
            patches.remove(new Patch(center, true));
        }
    }

    static boolean present(ClientSubLevel ship, Vec3 anchor, boolean edge) {
        var patches = ships.get(ship);
        return patches != null && patches.containsKey(new Patch(anchor, edge));
    }

    static void prune(long tick) {
        ships.entrySet().removeIf(entry -> {
            entry.getValue().values().removeIf(p -> tick - p.tick > 240 || p.tick > tick);
            return entry.getKey().isRemoved() || entry.getValue().isEmpty();
        });
    }

    static void clear() { ships.clear(); }
}
