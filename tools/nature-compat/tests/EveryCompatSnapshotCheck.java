package friends.nature.mixin;

import com.google.common.collect.ListMultimap;
import com.google.common.collect.MultimapBuilder;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Collection;
import java.util.ConcurrentModificationException;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import net.mehvahdjukaar.every_compat.EveryCompat;
import net.mehvahdjukaar.every_compat.api.CompatModule;

public final class EveryCompatSnapshotCheck {
    private static final Method SNAPSHOT;

    static {
        try {
            SNAPSHOT = EveryCompatModulesMixin.class.getDeclaredMethod("friends$moduleSnapshot", Collection.class);
            SNAPSHOT.setAccessible(true);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static Collection<?> snapshot(Collection<?> live) {
        try {
            return (Collection<?>) SNAPSHOT.invoke(null, live);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    public static void main(String[] args) throws Exception {
        if (!EveryCompatSnapshotCheck.class.desiredAssertionStatus()) throw new AssertionError("run with -ea");
        int modifiers = EveryCompat.class.getMethod("addModule", CompatModule.class).getModifiers();
        assert Modifier.isStatic(modifiers) && Modifier.isSynchronized(modifiers);

        ListMultimap<String,String> modules = MultimapBuilder.linkedHashKeys().arrayListValues().build();
        var live = modules.values();
        assert snapshot(live).isEmpty();
        modules.put("a", "first");
        modules.put("b", "second");
        var original = live.iterator();
        assert original.next().equals("first");
        var safe = snapshot(live);
        var walker = safe.iterator();
        assert walker.next().equals("first");
        synchronized (EveryCompat.class) {
            modules.put("tradeworks", "shelf");
        }
        try {
            original.next();
            throw new AssertionError("Expected live iterator to fail after adding a key");
        } catch (ConcurrentModificationException expected) {
            // The same interleaving must allow the snapshot to finish.
        }
        assert walker.next().equals("second") && !walker.hasNext();
        assert snapshot(live).equals(List.of("first", "second", "shelf"));
        assert !Thread.holdsLock(EveryCompat.class);
        var ready = new CountDownLatch(1);
        var observed = new AtomicReference<Collection<?>>();
        var reader = new Thread(() -> {
            ready.countDown();
            observed.set(snapshot(live));
        });
        synchronized (EveryCompat.class) {
            reader.start();
            assert ready.await(3, TimeUnit.SECONDS);
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
            while (reader.isAlive() && reader.getState()!=Thread.State.BLOCKED && System.nanoTime()<deadline)
                Thread.onSpinWait();
            assert reader.getState() == Thread.State.BLOCKED;
            modules.put("a", "first");
            modules.put("a", "additional");
        }
        reader.join(3000);
        assert !reader.isAlive();
        assert observed.get().equals(List.of("first", "first", "additional", "second", "shelf"));
        assert safe.equals(List.of("first", "second"));
        System.out.println("Reproduced live iterator failure. Snapshot preserved order, duplicates and later writes.");
    }
}
