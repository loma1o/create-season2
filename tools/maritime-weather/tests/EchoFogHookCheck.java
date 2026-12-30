import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

public class EchoFogHookCheck {
    private static ClassNode read(String name) throws Exception {
        var node = new ClassNode();
        try (var stream = ClassLoader.getSystemResourceAsStream(name + ".class")) {
            if (stream == null) throw new AssertionError(name);
            new ClassReader(stream).accept(node, 0);
        }
        return node;
    }

    private static MethodNode method(ClassNode cls, String name) {
        return cls.methods.stream().filter(m -> m.name.equals(name)).findFirst().orElseThrow();
    }

    public static void main(String[] args) throws Exception {
        String base = "org/rassvet/create_echo_radars/client/";
        var fog = read(base + "IrisNativeWaterFog");
        var prepare = method(fog, "prepare");
        var applied = method(fog, "appliedThisFrame");
        if (!prepare.desc.equals("(Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lnet/minecraft/world/phys/Vec3;)V")
                || !applied.desc.equals("()Z") || (prepare.access & Opcodes.ACC_STATIC) == 0
                || (applied.access & Opcodes.ACC_STATIC) == 0) throw new AssertionError("native fog hook signature");
        if (fog.fields.stream().noneMatch(f -> f.name.equals("applied") && f.desc.equals("Z"))
                || fog.fields.stream().noneMatch(f -> f.name.equals("bounds") && f.desc.equals("Lnet/minecraft/world/phys/AABB;")))
            throw new AssertionError("native fog state fields");
        var overlay = read(base + "SonarGlassOverlay");
        int count = 0;
        for (String name : new String[]{"onRenderLevel", "captureSodiumOpaqueDepth", "captureSodiumWorldCutoutDepth"}) {
            var m = method(overlay, name);
            boolean display = false;
            for (var insn : m.instructions) {
                if (insn instanceof MethodInsnNode call) {
                    if (call.name.equals("hasActiveDisplay")) display = true;
                    if (call.owner.equals(base + "DeepSeasFogState") && call.name.equals("shouldRender")) {
                        if (!display) throw new AssertionError("sonar display guard missing");
                        count++;
                        display = false;
                    }
                }
            }
        }
        if (count != 4) throw new AssertionError("expected four fallback capture gates: " + count);
        System.out.println("PASS: pinned Echo Radars native fog state and four sonar-safe fallback depth hooks");
    }
}
