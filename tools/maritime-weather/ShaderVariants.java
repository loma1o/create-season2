package friends.maritime;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Pinned Iris source adapters. Keep the pack's own fragment lighting and TAA. */
public final class ShaderVariants {
    private static final Set<String> ready = ConcurrentHashMap.newKeySet();

    public static boolean active(String pack) {
        return pack != null && ready.contains(pack);
    }

    private static String geometry() throws IOException {
        String sea = SeaShaderSource.resource("friends-sea.glsl");
        // Only vertex displacement. No new varyings required in the pack fragment shader.
        String common = sea.substring(sea.indexOf("uniform vec4 friendsSeaFrame"), sea.indexOf("#ifdef FRAGMENT_SHADER"));
        String vertex = sea.substring(sea.indexOf("out vec4 friendsSeaSurface;"), sea.lastIndexOf("return true;"));
        return "\n" + common + vertex.replaceAll("(?m)^out ", "")
            .replace("DH_WATER","FRIENDS_DISTANT") + "return true;\n}\n";
    }

    private static String inject(String source, String condition, boolean distant, String pack,
                                 String anchor, String body) throws IOException {
        int main = source.lastIndexOf("void main() {");
        int location = source.lastIndexOf(anchor);
        if (main < 0 || location < main) return source;
        String code = "\n#if " + condition + "\n" + (distant ? "#define FRIENDS_DISTANT\n" : "")
            + geometry() + "\n#endif\n";
        String changed = source.substring(0,main) + code + source.substring(main, location)
            + "\n#if " + condition + "\n" + body + "\n#endif\n" + source.substring(location);
        if (!distant) ready.add(pack);
        return changed;
    }

    public static String patch(Path path, String source) {
        String key = path.toString().replace('\\','/');
        int root = key.lastIndexOf("shaders/");
        if (root < 0) return source;
        key = key.substring(root + 8);
        String expected = switch (key) {
            case "world0/gbuffers_water.vsh" -> "905e3c821d0bdbe7e323cc6d1ee93e19df5c71746898ea9593b57164f77f4e55";
            case "world0/dh_water.vsh" -> "5f88c5a8dfda31ca95a315d4c98fd2e2de001a665fcf95f5783c1996c47c7306";
            case "src/position_vertex_water.glsl" -> "def2ef5e6943a7719f2d24e0f5d94e2378a62633378f288db27dde3e5a209eb4";
            case "src/position_vertex_dh.glsl" -> "1df8327a2b4184a05e55e67691fd32e26a49e4a6c1b7895e1d446a079c9b18b3";
            case "lib/config.glsl" -> "96d22be9ef5e39dd76b14e253a24f16f186e295aa434ffc8c6e6fac4ca1cdb92";
            case "program/gbuffers_all_translucent.vsh" -> "a885964d5c9a71071b0e0e8a3be995a07b8de5bf23999205013e58bcedb01977";
            case "program/dh_water.vsh" -> "0d9b11f0e709d19aba6e714da5adcf8aec370d9020c22ee49e7b7615491cdf68";
            case "settings.glsl" -> "810104f9b32ba0e11e4c0a35a5ba18d668328da83983bd926374e20fd80d8ea1";
            case "programs/gbuffers_water.glsl" -> "4b4d8f7b7d5da334dfc88c8236a2d9095520aa2e2e84cc0ffa027e7d4786ebbf";
            case "programs/dh_water.glsl" -> "bd14e5142ca580ba26225031b1704de764252c9391b0935a79ccbff8029159a1";
            case "lib/common.glsl" -> "284fe64052d1a0c3d8ddb5317a765ae618c96a64ce7232a20b44646e26f43526";
            default -> null;
        };
        if (expected == null) return source;
        try {
            byte[] data = source.replace("\r\n","\n").strip().getBytes(StandardCharsets.UTF_8);
            if (!expected.equals(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data)))) return source;
            return switch (key) {
                case "world0/gbuffers_water.vsh", "world0/dh_water.vsh" -> {
                    boolean dh = key.endsWith("/dh_water.vsh");
                    String header = "\n#define FRIENDS_MAKEUP\n" + (dh ? "#define FRIENDS_DISTANT\n" : "") + geometry();
                    yield source.replace("#version 120","#version 130").replace("#include ",header+"\n#include ");
                }
                case "src/position_vertex_water.glsl" -> {
                    ready.add("MakeUp-UltraFast-9.6b.zip");
                    yield source.replace("worldposition = position +", """
                        #ifdef FRIENDS_MAKEUP
                        if (mc_Entity.x == ENTITY_WATER && friendsMoveSea(position.xyz,gl_MultiTexCoord1.y/240.0)) {
                            viewSpacePos4D = gbufferModelView * position;
                            fragposition = viewSpacePos4D.xyz;
                        }
                        #endif
                        worldposition = position +""")
                        .replace("gl_Position = gl_ModelViewProjectionMatrix * gl_Vertex;", """
                        #ifdef FRIENDS_MAKEUP
                        gl_Position = gl_ProjectionMatrix * viewSpacePos4D;
                        #else
                        gl_Position = gl_ModelViewProjectionMatrix * gl_Vertex;
                        #endif
                        """);
                }
                case "src/position_vertex_dh.glsl" -> source.replace("position.y -= 0.125;", """
                        position.y -= 0.125;
                        #ifdef FRIENDS_MAKEUP
                        friendsMoveSea(position.xyz, (gl_TextureMatrix[1]*gl_MultiTexCoord1).y);
                        #endif
                        """);
                case "program/gbuffers_all_translucent.vsh" -> inject(source,
                    "defined WORLD_OVERWORLD && defined PROGRAM_GBUFFERS_WATER",false,"photon_v1.4.zip",
                    "position_scene = position_scene + cameraPosition;", """
                    if (material_mask == 1u) friendsMoveSea(position_scene, light_levels.y);
                    """);
                case "program/dh_water.vsh" -> inject(source,"defined WORLD_OVERWORLD",true,"photon_v1.4.zip",
                    "vec4 clip_pos = dhProjection", """
                    if (is_water == 1u && friendsMoveSea(scene_pos,light_levels.y))
                        pos = transform(gbufferModelView,scene_pos);
                    """);
                case "programs/gbuffers_water.glsl", "programs/dh_water.glsl" -> inject(source,
                    "defined OVERWORLD && !defined GBUFFERS_WATER_COLORWHEEL",key.endsWith("/dh_water.glsl"),
                    "Solas Shader V3.9.zip","gl_Position = gl_ProjectionMatrix * gbufferModelView * position;",
                    "if (mat == 10001) friendsMoveSea(position.xyz,lmCoord.y);");
                // Match AW's 160 + 288, preserving secondary cloud layers.
                case "lib/config.glsl" -> source
                    .replace("// Cloud parameters", "// Cloud parameters\n#if !defined NETHER && !defined END && !defined UNKNOWN_DIM")
                    .replace("#define CLOUD_PLANE 319.0","#define CLOUD_PLANE 448.0")
                    .replace("#define CLOUD_PLANE_SUP 380.0","#define CLOUD_PLANE_SUP 509.0")
                    .replace("#define CLOUD_PLANE_SUP 590.0","#define CLOUD_PLANE_SUP 719.0")
                    .replace("#define CLOUD_PLANE_CENTER 335.0","#define CLOUD_PLANE_CENTER 464.0")
                    .replace("#define CLOUD_PLANE_CENTER 375.0","#define CLOUD_PLANE_CENTER 504.0")
                    .replace("#define CLOUD_STEPS_AVG", "#else\n" + source.substring(source.indexOf("// Cloud parameters"),source.indexOf("#define CLOUD_STEPS_AVG"))+"\n#endif\n#define CLOUD_STEPS_AVG");
                case "settings.glsl" -> source.replace("#define CLOUDS_CUMULUS_ALTITUDE 1200.0 // [400.0 ",
                    "#define CLOUDS_CUMULUS_ALTITUDE 448.0 // [400.0 448.0 ")
                    .replace("#define BLOCKY_CLOUDS_ALTITUDE 192.0 // [64.0 ",
                        "#define BLOCKY_CLOUDS_ALTITUDE 448.0 // [448.0 64.0 ");
                case "lib/common.glsl" -> source.replace("#define VC_HEIGHT 190.0 //[",
                    "#define VC_HEIGHT 448.0 //[448.0 ");
                default -> source;
            };
        } catch (IOException | NoSuchAlgorithmException ignored) {
            return source;
        }
    }
}
