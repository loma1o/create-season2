import friends.nature.SearchWindow;
import java.util.Random;

class SearchWindowCheck {
    private static long key(int x, int y, int z) {
        return ((x & 0x3FFFFFFL) << 38) | ((z & 0x3FFFFFFL) << 12) | (y & 4095L);
    }
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }
    public static void main(String[] args) {
        var a = new SearchWindow<Long>();
        var b = new SearchWindow<Long>();
        for (int x = -6; x < 10; x++) for (int y = -2; y < 2; y++) for (int z = -8; z < 8; z++) {
            long k = key(x,y,z);
            check(a.read(k) == null && a.remember(k, k) == k);
        }
        for (int x = -6; x < 10; x++) for (int y = -2; y < 2; y++) for (int z = -8; z < 8; z++) {
            long k = key(x,y,z);
            check(a.read(k) == k && b.read(k) == null);
            check(a.read(key(x + 16, y, z)) == null && a.read(key(x, y + 4, z)) == null);
            check(a.read(key(x, y, z - 16)) == null);
        }
        a.clear();
        check(a.read(0) == null);
        var random = new Random(661);
        for (int i = 0; i < 100000; i++) {
            var k = key(random.nextInt(60000000) - 30000000, random.nextInt(1024) - 256, random.nextInt(60000000) - 30000000);
            a.remember(k, k);
            check(a.read(k) == k);
            if ((i & 255) == 0) {
                a.clear();
                check(a.read(k) == null);
            }
        }
        System.out.println("PASS: packed negative coordinates, neighbourhood, collision fallback, search reset and isolation");
    }
}
