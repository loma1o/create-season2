import friends.maritime.SeaShaderSource;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipFile;

/** Exercises the shipped patcher against the pinned external shader, without launching Minecraft. */
public class SeaShaderSourceCheck {
    public static void main(String[] args) throws Exception {
        try (var zip = new ZipFile(args[0])) {
            String original = new String(zip.getInputStream(zip.getEntry("shaders/program/gbuffers_water.glsl"))
                    .readAllBytes(), StandardCharsets.UTF_8);
            String patched = SeaShaderSource.patch(original);
            if (!SeaShaderSource.supported || patched.equals(original)) throw new AssertionError("No patch");
            for (String marker : new String[]{"bool friendsMoved = mat == 32000", "if (!friendsMoved)",
                    "in vec4 friendsSeaSurface;", "out vec4 friendsSeaSurface;", "normalM = friendsTiltNormal",
                    "crestFoam = friendsSurface.z", "friendsSeaSurface = vec4(0.0);", "friendsSurfaceDetail()", "uniform vec4 friendsSeaRegion;", "float waterGain=friendsRegionMask(pos.xz);", "friendsOpticalSurface(friendsSeaBase.xy", "meshGain=1.0-smoothstep", "friendsWave7"}) {
                if (!patched.contains(marker)) throw new AssertionError("Missing " + marker);
            }
            String other = original + "\n// unrecognized version\n";
            if (!SeaShaderSource.patch(other).equals(other) || SeaShaderSource.supported)
                throw new AssertionError("Modified unsupported shader");
            if (patched.contains("pos.xz +=") || !patched.contains("#ifndef DH_WATER")) throw new AssertionError("Unsafe shoreline geometry");
            if (!SeaShaderSource.patch(original).equals(patched) || !SeaShaderSource.supported)
                throw new AssertionError("Reload did not restore supported source");
            if (args.length > 1) Files.writeString(Path.of(args[1]), patched);
            for (String name : new String[]{"dh_water", "gbuffers_terrain"}) {
                String input = new String(zip.getInputStream(zip.getEntry("shaders/program/"+name+".glsl"))
                        .readAllBytes(), StandardCharsets.UTF_8);
                java.util.function.UnaryOperator<String> patcher = name.equals("dh_water")
                        ? SeaShaderSource::patchDistant : SeaShaderSource::patchTerrain;
                String result = patcher.apply(input);
                if (result.equals(input)) throw new AssertionError("Missing " + name);
                String unknown = input+"\n// changed\n";
                if (!patcher.apply(unknown).equals(unknown)) throw new AssertionError("Modified unknown " + name);
                if (!patcher.apply(input).equals(result)) throw new AssertionError("Reload " + name);
                if (args.length > 1) Files.writeString(Path.of(args[1]).resolveSibling(name+".glsl"),result);
            }
            String common = new String(zip.getInputStream(zip.getEntry("shaders/lib/common.glsl")).readAllBytes(),StandardCharsets.UTF_8);
            String patchedCommon = SeaShaderSource.patchClouds(common);
            for (String marker : new String[]{"const float shadowDistance = 128.0; //[",
                    "#define SHADOW_QUALITY 2 //", "#define LIGHTSHAFT_QUALI_DEFINE 1 //",
                    "#define BLOCK_REFLECT_QUALITY 1 //", "#define WATER_REFLECT_QUALITY 2 //",
                    "#define ENTITY_SHADOW 1 //", "#define CLOUD_QUALITY 2 //"})
                if (!patchedCommon.contains(marker)) throw new AssertionError("Missing default " + marker);
            if(!patchedCommon.contains("const float rainTexOpacity = 0.65;")
                    || !patchedCommon.contains("const float rainTexOpacity = pow(0.65,")
                    || !patchedCommon.contains("const float snowTexOpacity = 0.5;"))throw new AssertionError("Rain opacity or snow regression");
            if(!SeaShaderSource.patchClouds(common+"\n").equals(common+"\n"))throw new AssertionError("Unknown common modified");
            if(!SeaShaderSource.patchClouds(patchedCommon).equals(patchedCommon))throw new AssertionError("Common double patch");
            if(args.length>1)Files.writeString(Path.of(args[1]).resolveSibling("common.glsl"),patchedCommon);
            System.out.println("PASS: shipped water/terrain/common patches, rain opacity, unchanged snow, source guards and reload; no game started");
        }
    }
}
