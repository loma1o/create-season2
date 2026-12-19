package friends.nature;

import java.util.*;
import java.util.zip.ZipFile;
import org.objectweb.asm.*;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.SimpleRemapper;
import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.*;

/**
 * Arguments: transformed targets with GN's default callbacks, then with the fast path.
 * Only exercise the getter methods, relocated onto ordinary JVM fixtures.
 */
public final class DirectReadCheck extends ClassLoader {
    public static final Object AIR = new Object();
    static Object mapped;
    static int calls;

    public static Object remapItem(Object original) { return remapBlock(original); }
    public static Object remapBlock(Object original) { calls++; return mapped == null ? original : mapped; }

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }
    private static String owner(boolean item) {
        return item ? "net/minecraft/world/item/ItemStack" : "net/minecraft/world/level/block/state/BlockBehaviour$BlockStateBase";
    }

    private static ClassNode read(String jar, boolean item) throws Exception {
        try (var zip = new ZipFile(jar)) {
            var n = new ClassNode();
            new ClassReader(zip.getInputStream(zip.getEntry(owner(item) + ".class"))).accept(n, ClassReader.SKIP_DEBUG);
            return n;
        }
    }

    private static MethodNode getter(ClassNode n, boolean item) {
        return n.methods.stream().filter(m -> m.name.equals(item ? "getItem" : "getBlock") && m.desc.startsWith("()")).findFirst().orElseThrow();
    }

    private Class<?> fixture(ClassNode n, boolean item) {
        var shell = new ClassNode();
        String helper = DirectReadCheck.class.getName().replace('.', '/');
        String type = item ? "net/minecraft/world/item/Item" : "net/minecraft/world/level/block/Block";
        shell.visit(V21, ACC_PUBLIC, n.name, null, "java/lang/Object", null);
        shell.visitField(ACC_PUBLIC, item ? "item" : "owner", item ? "L" + type + ";" : "Ljava/lang/Object;", null, null);
        shell.visitField(ACC_PUBLIC, "empty", "Z", null, null);
        var ctor = shell.visitMethod(ACC_PUBLIC, "<init>", "()V", null, null);
        ctor.visitCode();
        ctor.visitVarInsn(ALOAD, 0);
        ctor.visitMethodInsn(INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        ctor.visitInsn(RETURN);
        ctor.visitMaxs(1,1);
        ctor.visitEnd();
        var empty = shell.visitMethod(ACC_PUBLIC, "isEmpty", "()Z", null, null);
        empty.visitCode();
        empty.visitVarInsn(ALOAD, 0);
        empty.visitFieldInsn(GETFIELD, n.name, "empty", "Z");
        empty.visitInsn(IRETURN);
        empty.visitMaxs(1,1);
        empty.visitEnd();
        for (var m : n.methods) if (m == getter(n,item) || m.name.startsWith("friends$direct")
                || m.name.endsWith(item ? "$remapGetItem" : "$remapBlock")) shell.methods.add(m);

        var writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES);
        shell.accept(new ClassRemapper(writer,new SimpleRemapper(Map.of(
            n.name, "test/Owner", type,"java/lang/Object", "net/minecraft/world/item/Items", helper,
            "dev/lopyluna/gnkinetics/content/utils/GearsRemapper",helper))));
        byte[] bytes = writer.toByteArray();
        return defineClass("test.Owner", bytes, 0, bytes.length);
    }

    private static void exercise(ClassNode n, boolean item) throws Exception {
        var cls = new DirectReadCheck().fixture(n,item);
        Object state = cls.getConstructor().newInstance();
        var field = cls.getField(item ? "item" : "owner");
        var get = cls.getMethod(item ? "getItem" : "getBlock");
        for (int i = 0; i < 2048; i++) {
            Object value = new String("value");
            field.set(state,value);
            boolean empty = item && (i % 5 == 0);
            cls.getField("empty").set(state,empty);
            mapped = switch (i % 3) { case 0 -> null; case 1 -> new String("value"); default -> new Object(); };
            calls = 0;
            check(get.invoke(state) == (empty ? AIR : i % 3 == 2 ? mapped : value));
            check(calls == (empty ? 0 : 1));
        }
    }

    public static void main(String[] args) throws Exception {
        for (boolean item : new boolean[]{true,false}) {
            var before = read(args[0],item);
            var after = read(args[1],item);
            exercise(before,item);
            exercise(after,item);
            check(!DirectReadHooks.fold(after,item));
            var direct = after.methods.stream().filter(m -> m.name.startsWith("friends$direct")).findFirst().orElseThrow();
            before.methods.add(direct);
            check(DirectReadHooks.fold(before,item));
            exercise(before,item);
            for (int mutation = 0; mutation < 3; mutation++) {
                var other = read(args[0],item);
                other.methods.add(direct);
                var g = getter(other,item);
                if (mutation == 0) g.instructions.insert(new InsnNode(NOP));
                if (mutation == 1) for (var method : other.methods) if (method.name.endsWith(item ? "$remapGetItem" : "$remapBlock"))
                    method.instructions.insert(new InsnNode(NOP));
                if (mutation == 2) for (var op : g.instructions) if (op instanceof MethodInsnNode m && m.name.equals("isCancelled")) m.name = "unknown";
                int size = g.instructions.size();
                check(!DirectReadHooks.fold(other,item) && g.instructions.size() == size);
            }
        }
        System.out.println("PASS: original and transformed getters, live remaps, equal-but-distinct, empty stacks, six incompatible shapes");
    }
}
