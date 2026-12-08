package friends.maritime;

import java.util.LinkedHashMap;
import java.util.Map;
import net.irisshaders.iris.gl.uniform.UniformHolder;
import net.irisshaders.iris.gl.uniform.UniformUpdateFrequency;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** Forward AW's existing state; do not run a second snow simulation or roof scan. */
public final class IrisGroundCover {
    private static final Map<String, Vector4f> FOUR = new LinkedHashMap<>();
    private static final Map<String, Vector3f> THREE = new LinkedHashMap<>();
    private static float leaves, paneReady;
    static {
        for (String name : new String[]{"AwFrost", "AwSnow", "AwSnowTint", "AwSnowEdge", "AwSnowSprite",
                "AwPowderSprite", "AwSnowSideSprite", "AwWaterSprite", "AwWaterFlowSprite", "AwRoofCam"})
            FOUR.put(name, new Vector4f());
        for (String name : new String[]{"AwSnowMost", "AwFrostCam", "AwFrostDetail", "AwSnowWind", "AwSnowColumns"})
            THREE.put(name, new Vector3f());
    }
    public static void capture(String name, float[] value) {
        var four = FOUR.get(name);
        if (four != null && value.length == 4) four.set(value[0],value[1],value[2],value[3]);
        var three = THREE.get(name);
        if (three != null && value.length == 3) three.set(value[0],value[1],value[2]);
        if (name.equals("AwSnowLeaves") && value.length == 1) leaves = value[0];
        if (name.equals("AwPaneReady") && value.length == 1) paneReady = value[0];
    }
    public static void register(UniformHolder holder) {
        var frequency = UniformUpdateFrequency.PER_FRAME;
        FOUR.forEach((name,vector) -> holder.uniform4f(frequency,"friends"+name,() -> vector));
        THREE.forEach((name,vector) -> holder.uniform3f(frequency,"friends"+name,() -> vector));
        holder.uniform1f(frequency,"friendsAwSnowLeaves",(java.util.function.DoubleSupplier)() -> leaves);
        holder.uniform1f(frequency,"friendsAwPaneReady",(java.util.function.DoubleSupplier)() -> paneReady);
    }
}
