package friends.maritime;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;

/** Black translucent rings below the HUD. The centre has no geometry, even with Iris. */
final class BlastVignette {
    private static final int STEPS = 48;
    private static final float[] X = new float[STEPS], Y = new float[STEPS];
    private static final float[] RADIUS = {0.48f, 0.65f, 0.80f, 1.00f, 1.20f, 1.45f};
    private static final int[] OPACITY = {0, 7, 37, 100, 146, 166};

    static {
        for (int i = 0; i < STEPS; i++) {
            double a = i * (2 * Math.PI / STEPS);
            X[i] = (float) Math.cos(a);
            Y[i] = (float) Math.sin(a);
        }
    }

    static void render(GuiGraphics gui, float strength) {
        if (!(strength > 0.003f)) return;
        var layer = RenderType.guiOverlay();
        var buffers = gui.bufferSource();
        draw(buffers.getBuffer(layer), gui.pose().last().pose(), gui.guiWidth(), gui.guiHeight(), strength);
        buffers.endBatch(layer);
    }

    static void draw(VertexConsumer out, Matrix4f pose, int width, int height, float strength) {
        float w = width * 0.5f, h = height * 0.5f;
        for (int r = 1; r < RADIUS.length; r++) {
            float in = RADIUS[r - 1], edge = RADIUS[r];
            int a = Math.round(OPACITY[r - 1] * strength) << 24;
            int b = Math.round(OPACITY[r] * strength) << 24;
            for (int i = 0; i < STEPS; i++) {
                int j = (i + 1) % STEPS;
                out.addVertex(pose, w + w * in * X[i], h + h * in * Y[i], 0).setColor(a);
                out.addVertex(pose, w + w * in * X[j], h + h * in * Y[j], 0).setColor(a);
                out.addVertex(pose, w + w * edge * X[j], h + h * edge * Y[j], 0).setColor(b);
                out.addVertex(pose, w + w * edge * X[i], h + h * edge * Y[i], 0).setColor(b);
            }
        }
    }
}
