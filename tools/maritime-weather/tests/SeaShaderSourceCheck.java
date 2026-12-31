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
                    "in vec4 friendsSeaSurface;", "out vec4 friendsSeaSurface;", "#define FRIENDS_PROJECTED_SEA",
                    "friendsSeaSurface = vec4(0.0);", "friendsProjectedSurface(vec3 rasterPosition)", "friendsSeaRegion", "friendsPlanePoint(vec3 rasterPosition)"}) {
                if (!patched.contains(marker)) throw new AssertionError("Missing " + marker);
            }
            if (patched.indexOf("if (friendsHasReflectionDetail) normalM=friendsReflectionNormal;") <= patched.indexOf("DoLighting(color")) throw new AssertionError("Near reflection detail must follow lighting");
            String other = original + "\n// unrecognized version\n";
            if (!SeaShaderSource.patch(other).equals(other) || SeaShaderSource.supported)
                throw new AssertionError("Modified unsupported shader");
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
                if (name.equals("dh_water") && result.indexOf("if (friendsHasReflectionDetail) normalM=friendsReflectionNormal;") <= result.indexOf("DoLighting(color") ) throw new AssertionError("DH reflection detail must follow lighting");
                String unknown = input+"\n// changed\n";
                if (!patcher.apply(unknown).equals(unknown)) throw new AssertionError("Modified unknown " + name);
                if (!patcher.apply(input).equals(result)) throw new AssertionError("Reload " + name);
                if (args.length > 1) Files.writeString(Path.of(args[1]).resolveSibling(name+".glsl"),result);
            }
            String material = new String(zip.getInputStream(zip.getEntry("shaders/lib/materials/specificMaterials/translucents/water.glsl")).readAllBytes(),StandardCharsets.UTF_8);
            String projectedMaterial = SeaShaderSource.patchWaterMaterial(material);
            if(!SeaShaderSource.projectedMaterialSupported || !projectedMaterial.contains("vec4 friendsSurface=friendsGeometrySurface(playerPos,friendsOpticalDetail)")
                    || !projectedMaterial.contains("if (!friendsUseSurface)")
                    || !projectedMaterial.contains("normalM=surfaceNormal")
                    || !projectedMaterial.contains("vec2 normalMed=vec2(0.0), normalSmall=vec2(0.0);")
                    || !projectedMaterial.contains("normalize(mix(normalM,friendsReflectionNormal,0.45))")
                    || !projectedMaterial.contains("reflectMult*=1.0-0.08*smoothstep")
                    || !projectedMaterial.contains("friendsNativeWaterDetail(gaux4,nativeUV,wind,friendsDetailFootprint")
                    || !projectedMaterial.contains("vec4(WATER_BUMP_MED,WATER_BUMP_SMALL,WATER_BUMP_BIG,WATER_BUMPINESS)")
                    || projectedMaterial.contains("foamCoverage")
                    || !projectedMaterial.contains("friendsHasReflectionDetail=true;")
                    || !SeaShaderSource.patchWaterMaterial(material+"\n").equals(material+"\n"))
                throw new AssertionError("Projected shared material or source guard");
            String reflections = new String(zip.getInputStream(zip.getEntry("shaders/lib/materials/materialMethods/reflections.glsl")).readAllBytes(),StandardCharsets.UTF_8);
            String safeReflections = SeaShaderSource.patchReflections(reflections);
            if(!safeReflections.contains("nViewPosR=ray;RVdotU=dot(ray,upVec);")
                    || !safeReflections.contains("hit.y>=friendsSeaFrame.y-0.02")
                    || !safeReflections.contains("int sampleCount = 30;")
                    || !safeReflections.contains("if (friendsManagedReflection && lViewPos < 28.0")
                    || !safeReflections.contains("probe < 4")
                    || !safeReflections.contains("hit.y >= friendsSeaFrame.y - 0.02")
                    || !safeReflections.contains("""
                        #if defined FRIENDS_PROJECTED_SEA && !defined COMPOSITE && (defined GBUFFERS_WATER || defined DH_WATER)
                            int refinementCount = 4;
                        #else
                            int refinementCount = 6;
                        #endif
                        """)
                    || !SeaShaderSource.patchReflections(reflections+"\n").equals(reflections+"\n")
                    || !SeaShaderSource.patchReflections(safeReflections).equals(safeReflections))
                throw new AssertionError("Managed reflection guard");
            String common = new String(zip.getInputStream(zip.getEntry("shaders/lib/common.glsl")).readAllBytes(),StandardCharsets.UTF_8);
            String patchedCommon = SeaShaderSource.patchClouds(common);
            for (String marker : new String[]{"const float shadowDistance = 128.0; //[",
                    "#define SHADOW_QUALITY 2 //", "#define LIGHTSHAFT_QUALI_DEFINE 1 //",
                    "#define BLOCK_REFLECT_QUALITY 1 //", "#define WATER_REFLECT_QUALITY 1 //",
                    "#define ENTITY_SHADOW 1 //", "#define CLOUD_QUALITY 2 //",
                    "#define WATER_BUMPINESS 1.50 //", "#define WATER_BUMP_SMALL 1.40 //", "#define WATER_SIZE_MULT 120 //"})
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
