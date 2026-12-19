package friends.nature;

import java.util.*;
import java.util.zip.ZipFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

/** Offline check against ArPhEx 6.0.5c and MixCheck's merged jar. No game classes are loaded. */
public final class ArphexVisualCheck {
    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }

    private static ClassNode read(ZipFile jar, String name) throws Exception {
        var node = new ClassNode();
        var entry = Objects.requireNonNull(jar.getEntry(name + ".class"), name);
        try (var stream = jar.getInputStream(entry)) {
            new ClassReader(stream).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        return node;
    }

    private static int calls(ClassNode type, String method, String name) {
        int count = 0;
        for (var m : type.methods) if (m.name.endsWith(method))
            for (var op : m.instructions)
                if (op instanceof MethodInsnNode call && call.name.endsWith(name)) count++;
        return count;
    }

    private static Set<String> targets(ClassNode factory) {
        var result = new HashSet<String>();
        for (var m : factory.methods) if (m.name.equals("onEntityTick"))
            for (var op : m.instructions)
                if (op instanceof TypeInsnNode t && t.getOpcode() == Opcodes.INSTANCEOF) result.add(t.desc);
        return result;
    }

    private static void bytecode(ZipFile source, ZipFile merged) throws Exception {
        String factory = "net/arphex/init/EntityAnimationFactory";
        String effect = "net/arphex/procedures/WorldRenderTestProcedure";
        String marker = "net/arphex/entity/GeckoPreviewEntity";
        var before = read(source, factory);
        var after = read(merged, factory);
        var expected = targets(before);
        check(expected.size() == 127 && expected.equals(targets(after)), "animation targets");
        for (var name : expected) {
            var c = read(source, name);
            check(c.interfaces.contains(marker), "missing interface on " + name);
        }
        check(calls(after, "onEntityTick", "applyPortableBuiltinAnimation") == 127, "lost animations");
        check(calls(after, "onEntityTick", "friends$animationTarget") == 1, "tick guard");
        var original = read(source, effect);
        var render = read(merged, effect);
        check(calls(original, "execute", "entitiesInCubeWithNearestFirst") == 1, "pinned query");
        check(calls(render, "execute", "friends$scanEffects") == 1, "scan guard");
        // The 25-block filtered query and three unfiltered overloads have the same name.
        check(calls(original, "execute", "entitiesOfClassInCube") == 4, "pinned nearby queries");
        check(calls(render, "execute", "entitiesOfClassInCube") == 4, "nearby queries changed");
        check(calls(render, "friends$scanEffects", "entitiesInCubeWithNearestFirst") == 2,
                "native fallback and full query");
        check(calls(render, "friends$scanEffects", "begin") == 1
                && calls(render, "friends$scanEffects", "complete") == 1, "miss tracking");
    }

    private static void exercise() {
        var cache = new EmptyEffectScan();
        Object level = new Object(), held = new Object(), feet = new Object();
        long first = cache.begin(level, 1, held, feet, 0, 0, 0, 20, 0);
        check(first != 0, "first");
        cache.complete(first, true);
        check(cache.begin(level, 1, held, feet, 0, 0, 0, 20, 49_999_999) == 0, "miss");
        check(cache.begin(level, 1, held, feet, 0, 0, 0, 20, 50_000_000) != 0, "paused clock");
        for (int i = 0; i < 9; i++) {
            var hit = cache.begin(level, 1, held, feet, 0, 0, 0, 20, 100);
            check(hit != 0, "pending lookup");
            cache.complete(hit, true);
            check(cache.begin(i == 0 ? new Object() : level, i == 1 ? 2 : 1,
                    i == 2 ? new Object() : held, i == 3 ? new Object() : feet,
                    i == 4 ? .01 : 0, i == 5 ? .01 : 0, i == 6 ? .01 : 0,
                    i == 7 ? 21 : 20, i == 8 ? 99 : 101) != 0, "key " + i);
        }
        long outer = cache.begin(level, 1, held, feet, 0, 0, 0, 20, 200);
        long nested = cache.begin(level, 1, held, feet, 0, 0, 0, 20, 201);
        cache.complete(nested, false);
        cache.complete(outer, true);
        check(cache.begin(level, 1, held, feet, 0, 0, 0, 20, 202) != 0, "nested lookup");
        for (int fps : new int[]{20, 50, 60, 120, 144}) {
            for (boolean empty : new boolean[]{true, false}) {
                int scans = 0;
                var fixed = new EmptyEffectScan();
                for (int frame = 0; frame < fps; frame++) {
                    long now = frame * 1_000_000_000L / fps;
                    long ticket = fixed.begin(level, 1, held, feet, 0, 0, 0, now / 50_000_000L, now);
                    if (ticket != 0) {
                        scans++;
                        fixed.complete(ticket, empty);
                    }
                }
                check(scans == (empty ? 20 : fps), "query count at " + fps + " FPS");
            }
        }
    }

    public static void main(String[] args) throws Exception {
        exercise();
        try (var source = new ZipFile(args[0]); var merged = new ZipFile(args[1])) {
            bytecode(source, merged);
        }
        System.out.println("PASS: 127 animation types, miss expiry, world, player, gear, motion, " +
                "nested scans, both query hooks, 20-144 FPS fixtures and active effects");
    }
}
