package friends.maritime;

import me.corvino.aeronauticsdiscovery.pin.PinTrigger.Kind;

public final class FlyoverFuelCheck {
    private static void check(Kind action, boolean crashed, int supplied, int left, int expected) {
        int result = FlyoverFuel.remaining(action, crashed, supplied, left);
        if (result != expected) throw new AssertionError(action + ": " + result + " != " + expected);
    }
    public static void main(String[] args) {
        final int infinite = 51_840_000, full = 12_000;
        check(Kind.ASSEMBLED, false, infinite, 0, full);
        check(Kind.ASSEMBLED, false, 300, 0, 300);
        check(Kind.ASSEMBLED, false, 0, 0, 0);
        for (int left = 0; left <= full; left++) {
            for (Kind kind : Kind.values()) {
                check(kind, true, full, left, Math.min(100, left));
                if (kind == Kind.ASSEMBLED) continue;
                boolean impact = kind == Kind.EXTERNAL_FORCE || kind == Kind.EXPLOSION;
                check(kind, false, full, left, impact ? Math.min(100, left) : left);
            }
        }
        check(Kind.RELEASED, false, full, infinite, full);
        check(Kind.PLAYER_PROXIMITY, false, 20, 2_500, 20);
        check(Kind.PROJECTILE, false, full, 0, 0);
    }
}
