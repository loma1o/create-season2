package friends.maritime;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.bearing.BearingContraption;
import com.simibubi.create.content.contraptions.bearing.SailBlock;
import net.createmod.catnip.render.SuperByteBuffer;
import net.createmod.catnip.render.TemplateMesh;
import net.minecraft.core.BlockPos;

import java.util.Arrays;

/** The fallback renderer streams every vertex of a rotating sail every frame.
 * Only trim verified stock sails. The full mesh owns the derived mesh, so an
 * atlas reload or a change to the structure automatically invalidates both. */
public interface WindmillDetail {
    SuperByteBuffer friends$distantSails(BearingContraption bearing);

    static boolean simple(BearingContraption bearing) {
        int count = bearing.getSailBlocks();
        var blocks = bearing.getBlocks();
        if (count < 8 || count > 64 || blocks.size() != count + 1 || !bearing.getActors().isEmpty()) return false;
        var center = blocks.get(BlockPos.ZERO);
        if (center == null || !AllBlocks.RADIAL_CHASSIS.has(center.state())) return false;
        for (var entry : blocks.entrySet()) {
            if (entry.getKey().equals(BlockPos.ZERO)) continue;
            var state = entry.getValue().state();
            if (!(state.getBlock() instanceof SailBlock sail) || sail.isFrame()) return false;
        }
        return true;
    }

    /** Keep the hub, canvas, visible back and long outside rails. Only the
     * narrow sides of corner fasteners and inside rails are omitted. The
     * measured stock sail has 38 quads. Reject a partial or unfamiliar mesh. */
    static TemplateMesh trim(TemplateMesh mesh, int sails) {
        int count = mesh.vertexCount();
        int expected = sails * 38 * 4;
        if (sails < 8 || sails > 64 || count % 4 != 0 || count < expected || count > expected + 2048) return null;
        int[] data = new int[count * TemplateMesh.INT_STRIDE];
        int[] detail = new int[7];
        int out = 0;
        for (int v = 0; v < count; v += 4) {
            float x0 = mesh.x(v), x1 = x0, y0 = mesh.y(v), y1 = y0, z0 = mesh.z(v), z1 = z0;
            for (int i = v + 1; i < v + 4; ++i) {
                x0 = Math.min(x0, mesh.x(i)); x1 = Math.max(x1, mesh.x(i));
                y0 = Math.min(y0, mesh.y(i)); y1 = Math.max(y1, mesh.y(i));
                z0 = Math.min(z0, mesh.z(i)); z1 = Math.max(z1, mesh.z(i));
            }
            int normal = mesh.normal(v);
            int x = (int)Math.floor((x0 + x1) * 0.5 - (byte)normal / 4096.0);
            int y = (int)Math.floor((y0 + y1) * 0.5 - (byte)(normal >>> 8) / 4096.0);
            int z = (int)Math.floor((z0 + z1) * 0.5 - (byte)(normal >>> 16) / 4096.0);
            if ((x | y | z) != 0) {
                int dx = units(x1 - x0), dy = units(y1 - y0), dz = units(z1 - z0);
                if (dx < 0 || dy < 0 || dz < 0 || dx * dy * dz != 0) return null;
                int area = dx * dy + dx * dz + dy * dz;
                switch (area) {
                    case 256 -> detail[0]++; // canvas
                    case 16  -> detail[1]++; // canvas edge
                    case 9   -> detail[2]++; // corner cap
                    case 20  -> detail[3]++; // rail back
                    case 12  -> { detail[4]++; continue; }
                    case 30  -> {
                        float pos = dx == 0 ? x0 : dy == 0 ? y0 : z0;
                        if (Math.abs(pos - Math.round(pos)) > 0.001f) { detail[5]++; continue; }
                        detail[6]++;
                    }
                    default -> { return null; }
                }
            }
            for (int i = v; i < v + 4; ++i) {
                data[out++] = Float.floatToRawIntBits(mesh.x(i));
                data[out++] = Float.floatToRawIntBits(mesh.y(i));
                data[out++] = Float.floatToRawIntBits(mesh.z(i));
                data[out++] = mesh.color(i);
                data[out++] = Float.floatToRawIntBits(mesh.u(i));
                data[out++] = Float.floatToRawIntBits(mesh.v(i));
                data[out++] = mesh.overlay(i);
                data[out++] = mesh.light(i);
                data[out++] = mesh.normal(i);
            }
        }
        if (!Arrays.equals(detail, new int[] {sails * 2, sails * 4, sails * 4, sails * 4, sails * 16, sails * 4, sails * 4})) return null;
        return new TemplateMesh(Arrays.copyOf(data, out));
    }

    private static int units(float extent) {
        int value = Math.round(extent * 16);
        return value >= 0 && value <= 16 && Math.abs(extent * 16 - value) < 0.001f ? value : -1;
    }
}
