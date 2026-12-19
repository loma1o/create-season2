import friends.nature.RadarEquipment;
import friends.nature.RadarRules;
import java.util.concurrent.CompletableFuture;

public final class RadarEquipmentCheck {
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    public static void main(String[] args) {
        var me = new Object();
        var other = new Object();
        var ring = new Object();
        var differentItem = new Object();
        RadarEquipment.record(me, ring, true);
        check(RadarEquipment.lookup(me, ring) == null);
        try (var scan = RadarEquipment.open(me, ring)) {
            check(RadarEquipment.lookup(me, ring) == null);
            RadarEquipment.record(other, ring, false);
            RadarEquipment.record(me, differentItem, false);
            check(RadarEquipment.lookup(me, ring) == null);
            RadarEquipment.record(me, ring, false);
            check(Boolean.FALSE.equals(RadarEquipment.lookup(me, ring)));
            check(RadarEquipment.lookup(other, ring) == null && RadarEquipment.lookup(me, differentItem) == null);
            check(CompletableFuture.supplyAsync(() -> RadarEquipment.lookup(me, ring)).join() == null);
            try (var nested = RadarEquipment.open(other, ring)) {
                check(RadarEquipment.lookup(me, ring) == null);
                RadarEquipment.record(other, ring, true);
                check(Boolean.TRUE.equals(RadarEquipment.lookup(other, ring)));
                throw new IllegalStateException("test");
            } catch (IllegalStateException expected) {
                check("test".equals(expected.getMessage()));
            }
            check(Boolean.FALSE.equals(RadarEquipment.lookup(me, ring)));
        }
        try (var next = RadarEquipment.open(me, ring)) {
            check(RadarEquipment.lookup(me, ring) == null);
            RadarEquipment.record(me, ring, true);
            check(Boolean.TRUE.equals(RadarEquipment.lookup(me, ring)));
        }
        check(RadarEquipment.lookup(me, ring) == null);
        check(RadarRules.within(48, 48 * 48) && !RadarRules.within(48, 48 * 48 + 1));
        check(!RadarRules.within(0, 0));
        check(RadarRules.radius(new int[]{0, 1, 0, 17, -1}) == 48);
        check(RadarRules.radius(new int[]{17, 18, 19, 0, 0}) == 0);
        check(RadarRules.radius(new int[]{-1, -1, -1, -1, -1}) == 48);
        System.out.println("PASS: viewer / item / thread / scan isolation, nesting, failures and radar boundaries");
    }
}
