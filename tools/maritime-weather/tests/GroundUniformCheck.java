import friends.maritime.IrisGroundCover;
import net.irisshaders.iris.gl.uniform.UniformHolder;
import org.joml.Vector3f;
import org.joml.Vector4f;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.function.Supplier;
import java.util.function.DoubleSupplier;
import java.util.regex.Pattern;

/** Checks the shipped shader's uniform contract without a world or OpenGL context. */
public class GroundUniformCheck {
    public static void main(String[] args) throws Exception {
        var suppliers = new HashMap<String,Object>();
        var types = new HashMap<String,String>();
        var holder = (UniformHolder) Proxy.newProxyInstance(UniformHolder.class.getClassLoader(),
                new Class<?>[]{UniformHolder.class},(proxy,method,values) -> {
                    suppliers.put((String)values[1],values[2]);
                    types.put((String)values[1],method.getName());
                    return proxy;
                });
        IrisGroundCover.register(holder);
        String source;
        try (var stream = IrisGroundCover.class.getResourceAsStream("/friends-ground.glsl")) {
            source = new String(stream.readAllBytes(),StandardCharsets.UTF_8);
        }
        var matcher = Pattern.compile("uniform (vec4|vec3|float|sampler2D) (friendsAw\\w+);").matcher(source);
        int checked=0;
        while (matcher.find()) {
            String type=matcher.group(1),name=matcher.group(2);
            if (type.equals("sampler2D")) {
                if (!(name.equals("friendsAwRoofMap") || name.equals("friendsAwPaneMap")) || suppliers.containsKey(name)) throw new AssertionError("Sampler ownership");
                continue;
            }
            String method=switch(type) { case "vec4" -> "uniform4f"; case "vec3" -> "uniform3f"; default -> "uniform1f"; };
            if (!method.equals(types.get(name))) throw new AssertionError("Type mismatch: "+name);
            float[] data=type.equals("vec4")?new float[]{1,2,3,4}:type.equals("vec3")?new float[]{1,2,3}:new float[]{1};
            IrisGroundCover.capture(name.substring(7),data);
            Object value=suppliers.get(name);
            boolean ok=type.equals("vec4")?((Supplier<?>)value).get().equals(new Vector4f(1,2,3,4)):
                       type.equals("vec3")?((Supplier<?>)value).get().equals(new Vector3f(1,2,3)):
                       ((DoubleSupplier)value).getAsDouble()==1;
            if (!ok) throw new AssertionError("Forwarding failed: "+name);
            IrisGroundCover.capture(name.substring(7),new float[data.length]);
            checked++;
        }
        if (checked!=17 || checked!=suppliers.size()) throw new AssertionError("Incomplete contract: "+checked);
        if (source.contains("fragColor") || source.contains("_linearFog") || source.contains("v_Material"))
            throw new AssertionError("Vanilla output leaked into shader-pack pass");
        System.out.println("PASS: 17 AW uniforms forwarded with correct types, separate samplers and albedo-only output; no GL/game");
    }
}
