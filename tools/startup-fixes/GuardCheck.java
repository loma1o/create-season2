import java.lang.reflect.Method;
import java.nio.file.*;
import java.util.function.Consumer;
import jdk.internal.org.objectweb.asm.*;
import jdk.internal.org.objectweb.asm.util.CheckClassAdapter;

/** Offline ASM and filesystem guard test; no game classes are initialized. */
public final class GuardCheck {
    static final String LEVEL = "net/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess";
    static final String OWNER = "org/betterx/bclib/api/v2/datafixer/DataFixerAPI";
    static final String DESC = "(Ljava/io/File;Ljava/lang/String;ZLjava/util/function/Consumer;L" + LEVEL + ";)Z";
    static class Loader extends ClassLoader {
        Class<?> put(String name, byte[] bytes) { return defineClass(name.replace('/', '.'), bytes, 0, bytes.length); }
    }
    static byte[] stub(String name, boolean method) {
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        if (method) {
            MethodVisitor visitor = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "fixData", DESC, null, null);
            visitor.visitCode(); visitor.visitInsn(Opcodes.ICONST_1); visitor.visitInsn(Opcodes.IRETURN); visitor.visitMaxs(1, 5); visitor.visitEnd();
        }
        writer.visitEnd(); return writer.toByteArray();
    }
    public static void main(String[] args) throws Exception {
        byte[] real = Files.readAllBytes(Path.of(args[0]));
        new ClassReader(real).accept(new CheckClassAdapter(new ClassWriter(0)), 0);
        Loader loader = new Loader();
        Class<?> level = loader.put(LEVEL, stub(LEVEL, false));
        byte[] guarded = FriendsServerRepair.guardNewWorld(stub(OWNER, true));
        Class<?> target = loader.put(OWNER, guarded);
        Method method = target.getMethod("fixData", java.io.File.class, String.class, boolean.class, Consumer.class, level);
        Path fresh = Files.createTempDirectory(Path.of(args[1]), "new-world-guard-");
        if ((boolean)method.invoke(null, fresh.toFile(), "new", false, null, null)) throw new AssertionError("New-world migration should be skipped");
        Files.writeString(fresh.resolve("level.dat"), "not valid NBT; existing file must still reach original validation");
        if (!(boolean)method.invoke(null, fresh.toFile(), "existing", false, null, null)) throw new AssertionError("Existing-world validation changed");
        System.out.println("PASS: real patched BCLib ASM structure; executable guard skips new worlds and preserves original existing-file validation. No Minecraft startup.");
    }
}
