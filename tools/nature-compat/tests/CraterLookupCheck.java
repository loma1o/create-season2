package friends.nature.mixin;

import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.*;
import net.minecraft.core.BlockPos;

// Run on the client compile classpath against the release jar, without starting Minecraft.
public final class CraterLookupCheck extends CraterLookupMixin {
    private static class Index implements LocalRef<Set<BlockPos>> {
        private Set<BlockPos> positions;
        public Set<BlockPos> get() { return positions; }
        public void set(Set<BlockPos> value) { positions = value; }
    }

    public static void main(String[] args) throws Exception {
        var lookup = CraterLookupMixin.class.getDeclaredMethod("friends$craterContains",
                List.class, Object.class, LocalRef.class);
        lookup.setAccessible(true);
        var handler = new CraterLookupCheck();
        for (int count : new int[]{0, 1, 200, 20000, 50}) {
            List<BlockPos> original = new ObjectArrayList<>();
            Set<BlockPos> candidates = new LinkedHashSet<>();
            for (int i = 0; i < count; i++) {
                BlockPos pos = new BlockPos(i % 30, (i / 30) % 30 - 64, i / 900);
                candidates.add(pos);
                if (i % 7 == 0) original.add(pos.immutable());
            }
            List<BlockPos> actual = new ObjectArrayList<>(original);
            var index = new Index();
            long start = System.nanoTime();
            for (var p : candidates)
                if (!original.contains(p) && p.getX() % 3 != 0) original.add(p);
            long middle = System.nanoTime();
            for (var p : candidates)
                if (!(boolean)lookup.invoke(handler, actual, p, index) && p.getX() % 3 != 0) actual.add(p);
            long end = System.nanoTime();
            if (!original.equals(actual)) throw new AssertionError("Different crater at " + count);
            System.out.printf("%d candidates, %d ordered blocks. List %.2f ms, indexed %.2f ms%n",
                    count, actual.size(), (middle-start)/1e6, (end-middle)/1e6);
        }
    }
}
