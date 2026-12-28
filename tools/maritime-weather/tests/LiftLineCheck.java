import com.blorbee.liftlines.content.cable.CableLoadDeflection;
import com.blorbee.liftlines.content.cable.CablePath;
import com.blorbee.liftlines.content.cable.CableRoute;
import com.blorbee.liftlines.content.cable.CableSpanLoad;
import com.blorbee.liftlines.content.cable.CableStrength;
import friends.maritime.AirRoute;
import net.minecraft.core.BlockPos;
import org.joml.Vector3d;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static friends.maritime.HullGrades.*;

/** Run twice with the mapped classpath, first upstream, then with transformed classes first. */
public class LiftLineCheck {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static double sag(CableStrength grade, double mass, int span) {
        List<Vector3d> line = new ArrayList<>();
        for (int i = 0; i <= span; i++) line.add(new Vector3d(i, 0, 0));
        var deflection = new CableLoadDeflection();
        var loads = List.of(new CableLoadDeflection.Load(line.get(span / 2), mass));
        for (int tick = 0; tick < 100; tick++) deflection.apply(line, loads, grade);
        var loaded = deflection.apply(line, loads, grade);
        check(loaded.getFirst().equals(line.getFirst()) && loaded.getLast().equals(line.getLast()), "anchor moved");
        check(loaded.stream().allMatch(Vector3d::isFinite), "non-finite deflection");
        double drop = -loaded.get(span / 2).y;
        for (int tick = 0; tick < 100; tick++) deflection.apply(line, List.of(), grade);
        var relaxed = deflection.apply(line, List.of(), grade);
        check(Math.abs(-relaxed.get(span / 2).y - (span - 8) * 0.0125) < 1E-6, "unloaded span");
        return drop;
    }

    private static List<Vector3d> ends(List<CableRoute.Span> spans) {
        List<Vector3d> pts = new ArrayList<>();
        for (var s : spans) {
            pts.add(s.start());
            pts.add(s.end());
        }
        return pts;
    }

    private static void roundTrip(double radius, int rise, boolean tower) {
        BlockPos a = new BlockPos(-32, 192, 0), b = new BlockPos(32, 192 + rise, 0);
        int half = (int) Math.round(radius);
        int top = 192 + rise / 2;
        List<CableRoute.Pair> supports = tower ? List.of(new CableRoute.Pair(
                new BlockPos(0, top, half), new BlockPos(0, top, -half))) : List.of();
        check(CableRoute.validSpanGeometry(a, b, supports, radius), "invalid span");
        var spans = CableRoute.spans(a, b, supports, radius);
        var path = CablePath.create(a, b, supports, ends(spans.left()), ends(spans.right()), radius);
        check(path.length() > 128 && path.position(0).distance(path.position(path.length())) < 1E-7, "open loop");
        for (double d = -path.length(); d < path.length(); d += 0.05) {
            var p = path.position(d);
            check(p.isFinite() && p.distance(path.position(d + 0.05)) < 0.050001, "jump");
        }
    }

    // Highest point of a centred 3x3 roof relative to the grip pivot, both axes at the limit.
    // The roller extends 0.5 below the cable, a full support in its row extends 0.75.
    private static double roofDrop(double degrees, int spacer) {
        double angle = Math.toRadians(degrees), cs = Math.cos(angle);
        return (0.84375 + spacer) * cs * cs - 1.5 * Math.sin(angle) * (1 + cs);
    }

    private static void discovery() {
        check(AirRoute.radius(12) == 160, "spawn too far away");
        check(AirRoute.clear(3, 278, -11, 0, 320, (x,z) -> 144), "open water");
        check(!AirRoute.clear(3, 278, -11, 0, 320, (x,z) -> z == -50 && x == -5 ? 280 : 144), "wing blocked");
        check(!AirRoute.clear(3, 278, -11, Math.PI / 2, 320, (x,z) -> x < -220 ? Integer.MAX_VALUE : 144), "missing chunks");
        check(AirRoute.balloonY(8, 8, 224, 768, (x,z) -> 144) == 224, "sea");
        check(AirRoute.balloonY(-8, -8, 224, 768, (x,z) -> x == -12 && z == -4 ? 302 : 202) == 366, "slope");
        check(AirRoute.balloonY(8, 8, 224, 320, (x,z) -> 298) == 309, "height limit");
    }

    public static void main(String[] args) {
        boolean vanilla = args.length == 1 && args[0].equals("upstream");
        double mass = 18 * grade("minecraft", "oak_planks", Family.WOOD, Form.FULL).mass()
                + 14 * grade("minecraft", "glass", Family.GLASS, Form.FULL).mass() + 2;
        for (double radius : new double[]{2.1, 2.95}) {
            for (int rise : new int[]{-16, 0, 16}) {
                roundTrip(radius, rise, false);
                roundTrip(radius, rise, true);
            }
        }
        for (var cable : CableStrength.values()) {
            double expected = switch (cable) {
                case IRON -> 3.244;
                case REINFORCED -> vanilla ? 1.6248 : 1.00656;
                case FLEXIBLE -> vanilla ? 21.1 : 3.8328;
            };
            double got = sag(cable, mass, 32);
            check(Math.abs(got - expected) < 1E-5, cable + " sag " + got);
            check(sag(cable, 5, 32) < got && sag(cable, mass, 64) > got, "weight/span response");
            System.out.printf(Locale.ROOT, "%s, %.1f kpg, span 32, sag %.3f%n", cable, mass, got);
        }
        var span = new CableSpanLoad.Span(new Vector3d(), new Vector3d(64, 0, 0));
        var grip = new CableSpanLoad.Grip(new UUID(0, 1), new Vector3d(32, 0, 0), mass);
        double load = CableSpanLoad.calculate(List.of(span), List.of(grip)).getFirst().load();
        check(load > CableStrength.IRON.capacity() && load < CableStrength.REINFORCED.capacity(), "overload");
        check(roofDrop(25, 1) < 0.5 && roofDrop(12, 0) < 0.5 && roofDrop(12, 1) > 0.75, "roof clearance");
        discovery();
        System.out.printf(Locale.ROOT, "12 routes OK, 64-block load %.1f, 3x3 roof drop %.3f, clearance probes OK%n",
                load, roofDrop(12, 1));
    }
}
