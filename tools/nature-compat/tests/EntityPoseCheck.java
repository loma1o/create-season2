package friends.nature;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.zip.ZipFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.*;

/** Offline regression for the world entity loop in NeoForge 21.1.256. */
public final class EntityPoseCheck {
    private static void check(boolean value, String name) {
        if (!value) throw new AssertionError(name);
    }

    private static ClassNode read(ZipFile jar, String name) throws Exception {
        var node = new ClassNode();
        try (var in = jar.getInputStream(jar.getEntry(name + ".class"))) {
            new ClassReader(in).accept(node, ClassReader.SKIP_FRAMES);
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

    public static void main(String[] args) throws Exception {
        Deque<Object> frames = new ArrayDeque<>();
        Object root = new String("root");
        frames.addLast(root);
        for (int n : new int[]{0, 1, 2, 8, 63, 0, 1}) {
            for (int i = 0; i < n; i++) frames.addLast(new Object());
            int[] pops = {0};
            int restored = EntityPoseRecovery.restore(frames, root, () -> {
                pops[0]++;
                frames.removeLast();
            });
            check(restored == n && pops[0] == n && frames.size() == 1
                    && frames.getFirst() == root, "preserve caller's original frame");
        }
        frames.addLast(new Object());
        Runnable forbidden = () -> { throw new AssertionError("foreign root changed"); };
        check(EntityPoseRecovery.restore(frames, null, forbidden) == 0, "nested pass");
        check(EntityPoseRecovery.restore(frames, new String("root"), forbidden) == 0, "identity");
        check(EntityPoseRecovery.restore(frames, frames.getLast(), forbidden) == 0, "nested caller");
        frames.clear();
        check(EntityPoseRecovery.restore(frames, root, forbidden) == 0, "underflow");
        frames.addLast(root);
        frames.addLast(new Object());
        try {
            EntityPoseRecovery.restore(frames, root, () -> {});
            throw new AssertionError("failed pop was hidden");
        } catch (IllegalStateException expected) {
            check(frames.size() == 2, "stalled pop");
        }
        try (var source = new ZipFile(args[0]); var merged = new ZipFile(args[1])) {
            String type = "net/minecraft/client/renderer/LevelRenderer";
            var before = read(source, type);
            var after = read(merged, type);
            check(calls(before, "renderLevel", "checkPoseStack") == 3, "pinned vanilla checks");
            check(calls(after, "renderLevel", "checkPoseStack") == 3, "all vanilla checks retained");
            check(calls(after, "renderEntity", "friends$rememberRoot") == 1, "entity entry");
            check(calls(after, "renderEntity", "friends$endEntity") >= 1, "entity exit");
            check(calls(after, "friends$endEntity", "restore") == 1, "bounded recovery");
            check(calls(after, "friends$endEntity", "report") == 1, "diagnostic");
            var poses = read(merged, "com/mojang/blaze3d/vertex/PoseStack");
            check(poses.methods.stream().anyMatch(m -> m.name.equals("friends$entityFrames")
                    && m.desc.equals("()Ljava/util/Deque;")), "frame accessor");
        }
        System.out.println("PASS: clean and leaked poses, identity, nested caller, underflow, failed pop, merged entity hooks and all vanilla checks");
    }
}
