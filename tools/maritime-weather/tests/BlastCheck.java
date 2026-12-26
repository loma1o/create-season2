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
        for (int i = 0; i <= 60; i++) {
            float amount = pulse.advance();
            check(amount >= 0 && amount <= last, "monotone recovery");
            check(Math.abs(pulse.sample(1) - amount) < 1e-6f, "sound and image must agree");
            last = amount;
        }
        check(last == 0 && !pulse.active() && pulse.sample(0) == 0, "bounded tail");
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
        p.hit(Double.NaN, 1);
        p.hit(1, 0);
        p.hit(0.01, 1);
        check(!p.active(), "disabled or negligible");
        p.hit(1, 1);
        check(p.advance() == 0.5f, "onset");
        p.hit(0.2, 1);
        check(p.advance() == 1, "weak hit must not interrupt a stronger hit");
        recover(p);
        for (int i = 0; i < 160; i++) {
            p.hit(1, 5);
            check(p.advance() >= 0.5f, "no flickering during a barrage");
        }
        recover(p);
        p.hit(0.6, 1);
        p.advance();
        p.reset();
        check(!p.active() && p.sample(0.5f) == 0, "world change");
        mesh(1920, 1080);
        mesh(3440, 1440);
        mesh(853, 481);
        System.out.println("PASS: concussion envelope, retriggers and overlay geometry");
    }
}
