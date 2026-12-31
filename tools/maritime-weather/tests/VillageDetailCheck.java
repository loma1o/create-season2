package friends.maritime;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.createmod.catnip.render.TemplateMesh;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;

/** Exercise the shipped Create mesh without starting Minecraft. */
public final class VillageDetailCheck {
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }
    private static float[] point(JsonObject box, String property) {
        var p = box.getAsJsonArray(property);
        return new float[]{p.get(0).getAsFloat() / 16, p.get(1).getAsFloat() / 16, p.get(2).getAsFloat() / 16};
    }
    private static int[] model(String dye, int axis, int sign) throws Exception {
        String path = "/assets/create/models/block/" + dye + "_sail.json";
        JsonObject model;
        try (var in = new InputStreamReader(VillageDetailCheck.class.getResourceAsStream(path),
                StandardCharsets.UTF_8)) {
            model = JsonParser.parseReader(in).getAsJsonObject();
        }
        if (!dye.equals("white")) {
            check(model.get("parent").getAsString().equals("create:block/white_sail"));
            check(model.getAsJsonObject("textures").get("0").getAsString().endsWith("canvas_" + dye));
            return model("white", axis, sign);
        }
        var values = new ArrayList<Integer>();
        for (int tile : new int[]{-4,-3,-2,-1,1,2,3,4}) {
            for (var element : model.getAsJsonArray("elements")) {
                var box = element.getAsJsonObject();
                var lo = point(box, "from");
                var hi = point(box, "to");
                for (String face : box.getAsJsonObject("faces").keySet()) {
                    int d = Arrays.asList("west","east","down","up","north","south").indexOf(face);
                    int n = d / 2;
                    int normal = ((d % 2 == 0 ? -127 : 127) * sign & 255) << (8 * ((n + axis) % 3));
                    for (int i = 0; i < 4; ++i) {
                        var v = new float[3];
                        for (int j = 0; j < 3; j++) {
                            boolean upper = j == n ? (d & 1) != 0 : (i & (j == (n + 1) % 3 ? 1 : 2)) != 0;
                            float p = upper ? hi[j] : lo[j];
                            v[(j + axis) % 3] = (j == 0 ? tile : 0) + (sign > 0 ? p : 1 - p);
                        }
                        for (float f : v) values.add(Float.floatToIntBits(f));
                        for (int field = 3; field < 8; ++field) values.add(values.size());
                        values.add(normal);
                    }
                }
            }
        }
        return values.stream().mapToInt(Integer::intValue).toArray();
    }
    public static void main(String[] args) throws Exception {
        for (int i = 0; i < 3; ++i) {
            check(VillageDetail.keepPuff(i, 24 * 24));
            check(VillageDetail.keepPuff(i, 24 * 24 + 0.1) == (i <= 1));
            check(VillageDetail.keepPuff(i, 48 * 48) == (i <= 1));
            check(VillageDetail.keepPuff(i, 48 * 48 + 0.1) == (i == 0));
        }
        for (String color : new String[]{"white", "red", "cyan"}) {
            for (int axis = 0; axis < 3; ++axis) for (int sign : new int[]{1,-1}) {
                int[] raw = model(color, axis, sign);
                int[] saved = raw.clone();
                TemplateMesh mesh = new TemplateMesh(raw);
                var light = WindmillDetail.trim(mesh, 8);
                check(mesh.vertexCount() == 8 * 38 * 4 && light != null && light.vertexCount() == 8 * 18 * 4);
                int last = -1;
                for (int i = 0; i < light.vertexCount(); ++i) {
                    int old = (light.color(i) - 3) / 9;
                    check(old > last && light.normal(i) == mesh.normal(old) && light.light(i) == mesh.light(old)
                            && light.x(i) == mesh.x(old) && light.y(i) == mesh.y(old) && light.z(i) == mesh.z(old)
                            && light.u(i) == mesh.u(old) && light.v(i) == mesh.v(old) && light.overlay(i) == mesh.overlay(old));
                    last = old;
                }
                check(Arrays.equals(saved, raw));
                check(WindmillDetail.trim(mesh, 7) == null && WindmillDetail.trim(mesh, 9) == null);
                raw[0] = Float.floatToIntBits(42.125f);
                check(WindmillDetail.trim(new TemplateMesh(raw), 8) == null);
            }
        }
        System.out.println("PASS: smoke burst boundaries, 18 sail variants, vertex data and fallback");
    }
}
