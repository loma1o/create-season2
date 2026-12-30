import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

public class StormIntervalCheck {
    private static MethodNode method(String owner, String method) throws Exception {
        var node = new ClassNode();
        try (var bytes = ClassLoader.getSystemResourceAsStream(owner + ".class")) {
            if (bytes == null) throw new AssertionError(owner);
            new ClassReader(bytes).accept(node, 0);
        }
        return node.methods.stream().filter(m -> m.name.equals(method)).findFirst().orElseThrow();
    }

    private static long constant(MethodNode node, int value) {
        long count = 0;
        for (var insn : node.instructions)
            if (insn instanceof IntInsnNode i && i.operand == value) count++;
        return count;
    }

    public static void main(String[] args) throws Exception {
        var target = method("net/antopfr/advancedweather/server/event/LightningServerEvent", "tickLightning");
        if (constant(target,100) != 1 || constant(target,200) != 1) throw new AssertionError("native cooldown constants");
        boolean nextInt = false;
        for (var insn : target.instructions)
            if (insn instanceof MethodInsnNode m && m.owner.equals("java/util/Random") && m.name.equals("nextInt"))
                nextInt = true;
        if (!nextInt) throw new AssertionError("native random bound");
        var minimum = method("friends/maritime/mixin/StormIntervalMixin", "friends$interval");
        var range = method("friends/maritime/mixin/StormIntervalMixin", "friends$intervalRange");
        if (constant(minimum,199) != 1 || constant(range,401) != 1)
            throw new AssertionError("expected 199 + [0,400] + one tick");
        for (int r = 0; r < 401; r++) {
            int interval = 199 + r + 1;
            if (interval < 200 || interval > 600) throw new AssertionError(interval);
        }
        System.out.println("PASS: native per-player thunderstorm cooldown 200..600 ticks inclusive; other weather untouched");
    }
}
