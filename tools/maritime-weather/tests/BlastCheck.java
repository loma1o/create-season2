package friends.maritime;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.joml.Matrix4f;

/** Headless regression checks on the mapped client classpath. No game or audio device. */
public final class BlastCheck {
    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }

    private static void recover(BlastPulse pulse) {
        float last = 1;
        for (int i = 0; i <= 200; i++) {
            float amount = pulse.advance();
            check(amount >= 0 && amount <= last, "monotone recovery");
            check(Math.abs(pulse.sample(1) - amount) < 1e-6f, "sound and image must agree");
            last = amount;
        }
        check(last == 0 && !pulse.active() && pulse.sample(0) == 0, "bounded tail");
    }

    private static int duration(double exposure, double power) {
        BlastPulse p = new BlastPulse();
        p.hit(exposure, power, 1);
        int ticks = 1;
        while (p.advance() > 0) check(++ticks <= 200, "duration limit");
        check(p.advance() == 0 && !p.active(), "no tail after interpolation");
        return ticks;
    }

    private static void mesh(int width, int height) {
        try (var bytes = new ByteBufferBuilder(16384)) {
            var out = new BufferBuilder(bytes, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            BlastVignette.draw(out, new Matrix4f(), width, height, 1);
            try (var mesh = out.buildOrThrow()) {
                var data = mesh.vertexBuffer();
                int stride = DefaultVertexFormat.POSITION_COLOR.getVertexSize();
                int maxAlpha = 0;
                for (int i = 0; i < data.remaining(); i += stride) {
                    double x = 2 * data.getFloat(i) / width - 1;
                    double y = 2 * data.getFloat(i + 4) / height - 1;
                    check(Math.hypot(x, y) >= 0.47, "clear centre");
                    check((data.get(i + 12) | data.get(i + 13) | data.get(i + 14)) == 0, "black only");
                    maxAlpha = Math.max(maxAlpha, Byte.toUnsignedInt(data.get(i + 15)));
                }
                check(maxAlpha >= 80 && maxAlpha <= 170, "visible but translucent perimeter");
            }
        }
    }

    public static void main(String[] args) {
        BlastPulse p = new BlastPulse();
        p.hit(Double.NaN, 4, 1);
        p.hit(1, Double.NaN, 1);
        p.hit(1, 0, 1);
        p.hit(1, 4, 0);
        p.hit(0.01, 4, 1);
        check(!p.active(), "disabled or negligible");
        check(duration(1, 1) == 60 && duration(1, 12) == 200, "three to ten seconds");
        check(duration(1, 4) == 98 && duration(0.65, 4) == 93, "TNT falloff");
        for (int power = 2; power <= 20; power++) {
            int previous = 0;
            for (int percent = 13; percent <= 100; percent++) {
                double exposure = percent / 100.0;
                int n = duration(exposure, power);
                check(n >= 60 && n >= previous && n >= duration(exposure, power - 1), "monotone severity");
                previous = n;
            }
        }
        p.hit(1, 12, 1);
        check(p.advance() == 0.5f, "onset");
        p.hit(0.2, 2, 1);
        check(p.advance() == 1, "weak hit must not interrupt a stronger hit");
        p.hit(1, 1, 1);
        for (int i = 0; i < 197; i++) check(p.advance() > 0, "equal peak cannot shorten recovery");
        check(p.advance() == 0, "no summing durations");
        recover(p);
        for (int i = 0; i < 160; i++) {
            p.hit(1, 12, 5);
            check(p.advance() >= 0.5f, "no flickering during a barrage");
        }
        recover(p);
        p.hit(0.6, 4, 1);
        p.advance();
        p.reset();
        check(!p.active() && p.sample(0.5f) == 0, "world change");
        mesh(1920, 1080);
        mesh(3440, 1440);
        mesh(853, 481);
        System.out.println("PASS: concussion envelope, retriggers and overlay geometry");
    }
}
