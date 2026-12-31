import friends.nature.LandingArea;
import java.util.HashSet;
import java.util.Set;

public final class LandingAreaCheck {
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    public static void main(String[] args) {
        check(LandingArea.loaded(5.2, 8.2, 5.8, 8.8, (x,z) -> x == 0 && z == 0));
        check(!LandingArea.loaded(15.1, 8.2, 15.9, 8.8, (x,z) -> x == 0));
        check(!LandingArea.loaded(-15.9, -15.9, -15.1, -15.1, (x,z) -> x != -2 || z != -2));
        check(!LandingArea.loaded(1, 1, 15, 15, (x,z) -> x == 0 && z == 0));
        for (int x = -32; x <= 32; x++) {
            for (double size : new double[]{0.4, 1.0, 3.75, 12.0, 32.0}) {
                double lo = x + 0.5 - size / 2, hi = x + 0.5 + size / 2;
                Set<Long> needed = new HashSet<>();
                for (int a = (int)Math.floor(lo - 1e-7) - 1; a <= (int)Math.floor(hi + 1e-7) + 1; a++) {
                    for (int b = (int)Math.floor(-hi - 1e-7) - 1; b <= (int)Math.floor(-lo + 1e-7) + 1; b++)
                        needed.add(key(Math.floorDiv(a, 16), Math.floorDiv(b, 16)));
                }
                check(LandingArea.loaded(lo, -hi, hi, -lo, (cx,cz) -> needed.remove(key(cx,cz))));
                check(needed.isEmpty());
            }
        }
        System.out.println("PASS pending collision neighbours, negative coordinates and large creatures");
    }

    private static long key(int x, int z) {
        return ((long) x << 32) | (z & 0xffffffffL);
    }
}
