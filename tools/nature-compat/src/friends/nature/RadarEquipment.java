package friends.nature;

/** One synchronous Xaero scan, one viewer and one item. No game-tick or world cache. */
public final class RadarEquipment implements AutoCloseable {
    private static final ThreadLocal<RadarEquipment> ACTIVE = new ThreadLocal<>();
    private final RadarEquipment previous;
    private final Object viewer, ring;
    private Boolean equipped;

    private RadarEquipment(Object viewer, Object ring) {
        this.previous = ACTIVE.get();
        this.viewer = viewer;
        this.ring = ring;
    }

    public static RadarEquipment open(Object viewer, Object ring) {
        var scope = new RadarEquipment(viewer, ring);
        ACTIVE.set(scope);
        return scope;
    }

    public static Boolean lookup(Object viewer, Object item) {
        var scan = ACTIVE.get();
        return scan != null && viewer != null && scan.viewer == viewer && scan.ring == item ? scan.equipped : null;
    }

    public static void record(Object viewer, Object item, Boolean equipped) {
        var scan = ACTIVE.get();
        if (scan != null && viewer != null && scan.viewer == viewer && scan.ring == item) scan.equipped = equipped;
    }

    @Override public void close() {
        if (previous == null) ACTIVE.remove();
        else ACTIVE.set(previous);
    }
}
