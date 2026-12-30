import friends.maritime.DimensionWeatherHazard;
import java.net.JarURLConnection;
import java.util.HashSet;
import java.util.Set;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

public class StormIntervalCheck {
    private static final String TARGET = "net/antopfr/advancedweather/server/event/LightningServerEvent";
    private static final String MIXIN = "friends/maritime/mixin/StormIntervalMixin";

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

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        var target = method(TARGET, "tickLightning");
        check(constant(target,100) == 1 && constant(target,200) == 1 && constant(target,120) == 1,
                "native cooldown and Nether ceiling constants");
        boolean nextInt = false, min = false, decrement = false;
        int strikeCalls = 0;
        for (var insn : target.instructions) {
            if (insn instanceof MethodInsnNode m) {
                nextInt |= m.owner.equals("java/util/Random") && m.name.equals("nextInt");
                min |= m.owner.equals("java/lang/Math") && m.name.equals("min") && m.desc.equals("(II)I");
                if (m.owner.equals(TARGET) && m.name.equals("strike")) strikeCalls++;
            }
            decrement |= insn.getOpcode() == Opcodes.ISUB;
        }
        check(nextInt && min && decrement && strikeCalls == 2, "native random, upper clamp, decrement, strike branches");

        var dispatch = method(TARGET, "onPlayerTick");
        Set<String> kinds = new HashSet<>();
        for (var insn : dispatch.instructions)
            if (insn instanceof FieldInsnNode f && f.owner.equals("net/antopfr/advancedweather/weather/WeatherTypes")) kinds.add(f.name);
        check(kinds.equals(Set.of("THUNDERSTORM","NETHERSTORM","ENDERSTORM")), "only the three native storms dispatch lightning");

        var source = ClassLoader.getSystemResource(TARGET + ".class");
        check(source != null && source.openConnection() instanceof JarURLConnection, "pinned weather JAR");
        var connection = (JarURLConnection) source.openConnection();
        int callers=0;
        try (var jar = connection.getJarFile()) {
            for (var entry : jar.stream().filter(e -> e.getName().endsWith(".class")).toList()) {
                var node = new ClassNode();
                try (var stream = jar.getInputStream(entry)) { new ClassReader(stream).accept(node,0); }
                for (var method : node.methods) for (var insn : method.instructions) {
                    if (insn instanceof MethodInsnNode m && m.owner.equals(TARGET) && m.name.equals("tickLightning")) {
                        check(node.name.equals(TARGET) && method.name.equals("onPlayerTick"), "unexpected lightning caller " + node.name + "." + method.name);
                        callers++;
                    }
                }
            }
        }
        check(callers == 1, "single private scheduler caller");
        var strike = method(TARGET, "strike");
        check(java.util.Arrays.stream(strike.instructions.toArray()).anyMatch(i -> i instanceof MethodInsnNode m && m.name.equals("setVisualOnly")),
                "native visual-only bolt branch");

        var minimum = method(MIXIN, "friends$interval");
        var range = method(MIXIN, "friends$intervalRange");
        check(constant(minimum,199) == 1 && constant(range,401) == 1, "expected 199 + [0,400] + one tick");
        for (int r = 0; r < DimensionWeatherHazard.LIGHTNING_COOLDOWN_RANGE; r++) {
            int interval = DimensionWeatherHazard.LIGHTNING_COOLDOWN_MIN + r + 1;
            check(interval >= 200 && interval <= 600, "cooldown " + interval);
        }
        check(DimensionWeatherHazard.lightningCeiling(0,128,128)==120, "native Nether ceiling");
        check(DimensionWeatherHazard.lightningCeiling(0,384,384)==376, "amplified Nether ceiling");
        check(DimensionWeatherHazard.lightningCeiling(0,256,384)==255, "physical build limit");
        check(DimensionWeatherHazard.lightningCeiling(-64,320,384)==312, "negative minY");
        System.out.println("PASS: native per-player storm cooldown 200..600 ticks, sole scheduler caller, dimension-aware Nether ceiling, strike semantics untouched");
    }
}
