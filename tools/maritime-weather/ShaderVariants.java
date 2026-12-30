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

    private static String sharedSea(String sea) {
        return sea.substring(sea.indexOf("uniform vec4 friendsSeaFrame"), sea.indexOf("#ifdef FRAGMENT_SHADER"));
    }

    private static String geometry(String qualifier) throws IOException {
        String sea = SeaShaderSource.resource("friends-sea.glsl");
        String vertex = sea.substring(sea.indexOf("out vec4 friendsSeaSurface;"), sea.lastIndexOf("return true;"));
        return "\n" + sharedSea(sea) + vertex.replaceAll("(?m)^out ", qualifier)
            .replace("DH_WATER","FRIENDS_DISTANT") + "return true;\n}\n";
    }

    private static String optics(String qualifier, boolean standalone) throws IOException {
        String sea = SeaShaderSource.resource("friends-sea.glsl");
        int begin = sea.indexOf("vec4 friendsOpticalSurface(");
        int end = standalone ? sea.indexOf("#ifndef FRIENDS_OPTICS_ONLY", begin)
            : sea.lastIndexOf("#endif", sea.indexOf("#ifdef VERTEX_SHADER"));
        String fragment = sea.substring(begin, end);
        return "\n" + sharedSea(sea) + fragment.replaceAll("(?m)^in ", qualifier)
            .replace("DH_WATER","FRIENDS_DISTANT") + "\n";
    }

    private static String inject(String source, String condition, boolean distant, String pack,
                                 String anchor, String body) throws IOException {
        int main = source.lastIndexOf("void main() {");
        int location = source.lastIndexOf(anchor);
        if (main < 0 || location < main) return source;
        String qualifier = pack.startsWith("Solstice") ? "varying " : "out ";
        String code = "\n#if " + condition + "\n" + (distant ? "#define FRIENDS_DISTANT\n" : "")
            + geometry(qualifier) + "\n#endif\n";
        String changed = source.substring(0,main) + code + source.substring(main, location)
            + "\n#if " + condition + "\n" + body + "\n#endif\n" + source.substring(location);
        if (!distant) ready.add(pack);
        return changed;
    }
    // Apply after tone mapping, before the GUI. A sky depth of one also
    // covers the distant terrain pass, well beyond both AW visibility limits.
    private static String mist(String source,String uv,String output,String replacement) {
        int main=source.indexOf("void main()");
        if(main<0 || !source.contains(output))return source;
        String uniforms="uniform sampler2D depthtex0;\nuniform mat4 gbufferProjectionInverse;\n";
        // Complementary already includes both uniforms through lib/common.glsl.
        if(output.startsWith("gl_FragData") && uv.equals("texCoord"))uniforms="";
        if(uv.equals("uv"))uniforms="#ifndef DISTANCE_VIEW\n"+uniforms+"#endif\n";
        String code=uniforms+"""
            uniform float friendsMistAmount;
            uniform float friendsMorningMist;
            uniform float friendsSubmersion;
            uniform float friendsMistFar;
            uniform float friendsMistDay;
            vec3 friendsMist(vec3 rgb, vec2 st) {
                if (friendsMistAmount < 0.001 && friendsMorningMist < 0.001 && friendsSubmersion < 0.001) return rgb;
                float depth = texture2D(depthtex0, st).r;
                vec4 pos = gbufferProjectionInverse * vec4(st*2.0-1.0, depth*2.0-1.0, 1.0);
                float dist = length(pos.xyz) / max(abs(pos.w), 0.00001);
                if(friendsSubmersion>0.0) {
                    float haze = friendsSubmersion * (1.0-exp(-0.055*dist));
                    vec3 transmitted = rgb*exp(-vec3(1.65,0.98,0.74)*friendsSubmersion);
                    return mix(transmitted,vec3(0.022,0.096,0.138),0.88*haze);
                }
                float height = clamp(pos.y/max(length(pos.xyz),0.001),0.0,1.0);
                vec3 tint = mix(vec3(0.064,0.088,0.14), vec3(0.70,0.77,0.80), friendsMistDay);
                float fade = smoothstep(0.12,1.0,dist/max(1.0,friendsMistFar));
                float morning = smoothstep(20.0, 144.0, dist) * friendsMorningMist;
                return mix(rgb, tint*(1.0+0.12*height), max(fade*friendsMistAmount,morning));
            }
            """;
        if(!uv.equals("texcoord"))code=code.replace("texture2D(", "texture(");
        return source.substring(0,main)+code+source.substring(main).replace(output,replacement);
    }

    private static String storm(String source) {
        return "#ifndef FRIENDS_STORM_LIGHT\n#define FRIENDS_STORM_LIGHT\nuniform float friendsStormLight;\n#endif\n" + source;
    }

    private static String sky(String source) {
        return "#ifndef FRIENDS_SKY_REALM\n#define FRIENDS_SKY_REALM\nuniform float friendsSkyRealm;\n#endif\n"+source;
    }

    private static String makeupSun(String source) {
        return sky(source).replace("uniform sampler2D gaux4;", """
            uniform sampler2D gaux4;
            #if MC_VERSION >= 11604 && !defined THE_END && !defined NETHER
            uniform mat4 gbufferProjectionInverse;
            uniform vec3 sunPosition;
            uniform float rainStrength;
            #endif
            """).replace("#include \"/src/writebuffers.glsl\"", """
            #if MC_VERSION >= 11604 && !defined THE_END && !defined NETHER
            if (friendsSkyRealm > 0.5 && rainStrength < 0.999) {
                vec2 ndc = gl_FragCoord.xy * vec2(pixelSizeX, pixelSizeY) * 2.0 - 1.0;
                vec3 ray = normalize((gbufferProjectionInverse * vec4(ndc,1.0,1.0)).xyz);
                float alignment = dot(ray,normalize(sunPosition));
                float disk = smoothstep(0.9988,0.99905,alignment);
                float glow = smoothstep(0.976,1.0,alignment);
                blockColor.rgb += vec3(1.0,0.86,0.60)*(disk*1.1+glow*glow*0.08)*(1.0-rainStrength);
            }
            #endif
            #include "/src/writebuffers.glsl"
            """);
    }

    private static String solsticeWater(String source, boolean distant) throws IOException {
        String position = distant ? "worldPos" : "wp";
        String view = distant ? "viewPos" : "vp";
        String anchor = distant ? "viewPosV = viewPos.xyz;" : "worldPos = wp.xyz + cameraPosition;";
        String vertex = source.replace("void main() {", """
            uniform mat4 gbufferModelView;
            void main() {
            """);
        return inject(vertex, "!defined WORLD_NETHER && !defined WORLD_END", distant,
            "Solstice-v3.1.zip", anchor, """
            friendsResetSea(%s.xyz);
            if (isWater > 0.5 && friendsMoveSea(%s.xyz, lmcoord.y)) {
                %s = gbufferModelView * %s;
                if (dot(viewNormal,normalize(gbufferModelView[1].xyz)) < 0.9)
                    friendsSeaBase.z = 0.0;
            }
            """.formatted(position, position, view, position));
    }

    private static String solsticeOptics(String source, boolean distant) throws IOException {
        String guard = "!defined WORLD_NETHER && !defined WORLD_END";
        String optical = "\n#if " + guard + "\n" + (distant ? "#define FRIENDS_DISTANT\n" : "") + optics("varying ",false) + "\n#endif\n";
        return optical + source.replace("vec2 slope = waves.yz * slopeScale;", """
            vec2 slope = waves.yz * slopeScale;
            #if !defined WORLD_NETHER && !defined WORLD_END
            if (friendsSeaBase.z > 0.5) {
                vec4 friendsSurface = friendsSurfaceDetail();
                slope = friendsSurface.xy;
                slopeScale *= 0.12 * friendsSurface.w;
            }
            #endif
            """);
    }

    private static String makeupOptics(String source, boolean distant) throws IOException {
        String guard = "#ifdef FRIENDS_MAKEUP\n";
        String matrix = distant ? guard + "uniform mat4 gbufferModelView;\n#endif\n" : "";
        if (!distant) source = source.replace(
            "#if defined THE_END || (SHADOW_LOCK > 0 && defined SHADOW_CASTING && !defined NETHER)",
            "#if defined FRIENDS_MAKEUP || defined THE_END || (SHADOW_LOCK > 0 && defined SHADOW_CASTING && !defined NETHER)");
        return matrix + source.replace("float normalDotEye = dot(surfaceNormal, normalize(fragposition));", """
            #ifdef FRIENDS_MAKEUP
            if (friendsSeaBase.z > 0.5 && dot(waterNormal,upVector) > 0.9) {
                vec4 friendsSurface = friendsSurfaceDetail();
                surfaceNormal = normalize(mat3(gbufferModelView)*vec3(-friendsSurface.x,1.0,-friendsSurface.y));
                waterNormalBase = normalize(vec3(dot(surfaceNormal,tangent),dot(surfaceNormal,binormal),dot(surfaceNormal,waterNormal)));
            }
            #endif
            float normalDotEye = dot(surfaceNormal, normalize(fragposition));
            """);
    }

    private static String solasWater(String source, boolean distant) throws IOException {
        if (distant) source=source.replace("uniform sampler2D texture, noisetex;", "uniform sampler2D gtexture, noisetex;");
        String guard = "defined OVERWORLD && !defined GBUFFERS_WATER_COLORWHEEL";
        String changed = inject(source,guard,distant,"Solas Shader V3.9.zip",
            "gl_Position = gl_ProjectionMatrix * gbufferModelView * position;", """
            friendsResetSea(position.xyz);
            if (mat == 10001 && friendsMoveSea(position.xyz,lmCoord.y)
                && dot(normal,normalize(gbufferModelView[1].xyz)) < 0.9) friendsSeaBase.z=0.0;
            """);
        int main=changed.indexOf("void main() {");
        if(main<0)return changed;
        String optical="\n#if "+guard+"\n"+(distant ? "#define FRIENDS_DISTANT\n" : "")+optics("in ",false)+"\n#endif\n";
        return (changed.substring(0,main)+optical+changed.substring(main))
            .replace("refraction = (newNormal.xy - normal.xy) * 0.5 + 0.5;", """
                #if defined OVERWORLD && !defined GBUFFERS_WATER_COLORWHEEL
                if (friendsSeaBase.z > 0.5) {
                    vec4 friendsSurface=friendsSurfaceDetail();
                    newNormal=normalize(mat3(gbufferModelView)*vec3(-friendsSurface.x,1.0,-friendsSurface.y));
                    fresnel=clamp(1.0+dot(newNormal,nViewPos),0.0,1.0);
                }
                #endif
                refraction = (newNormal.xy - normal.xy) * 0.5 + 0.5;
                """);
    }
    private static final String PHOTON_VERTEX = "a885964d5c9a71071b0e0e8a3be995a07b8de5bf23999205013e58bcedb01977";
    private static final String PHOTON_FRAGMENT = "97751405d481eb0e4b0275fe7dd535fd8e471999cf6f0ac25a44fa4e122ff6d4";

    // Varyings have to link. Do not patch half of a user-modified program.
    private static boolean photonPair(Path path, boolean vertex) throws IOException, NoSuchAlgorithmException {
        var file = path.resolveSibling("gbuffers_all_translucent." + (vertex ? "fsh" : "vsh"));
        if (!java.nio.file.Files.isRegularFile(file)) return false;
        String other = java.nio.file.Files.readString(file).replace("\r\n","\n").strip();
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(other.getBytes(StandardCharsets.UTF_8));
        return (vertex ? PHOTON_FRAGMENT : PHOTON_VERTEX).equals(HexFormat.of().formatHex(digest));
    }

    private static String photonVertex(String source) throws IOException {
        String result = inject(source,
            "defined WORLD_OVERWORLD && defined PROGRAM_GBUFFERS_WATER",false,"photon_v1.4.zip",
            "position_scene = position_scene + cameraPosition;", """
            friendsResetSea(position_scene);
            bool friendsMoved = material_mask == 1u && friendsMoveSea(position_scene, light_levels.y);
            if (friendsMoved && abs(tbn[2].y) < 0.9) friendsSeaBase.z=0.0;
            """);
        return result.replace("position_scene = animate_vertex(", """
                #if defined WORLD_OVERWORLD && defined PROGRAM_GBUFFERS_WATER
                if (!friendsMoved)
                #endif
                    position_scene = animate_vertex(""");
    }

    private static String photonFragment(String source) throws IOException {
        String guard="defined WORLD_OVERWORLD && defined PROGRAM_GBUFFERS_WATER";
        String optical="\n#if "+guard+"\n"+optics("in ",false)+"\n#endif\n";
        int main=source.indexOf("void main() {");
        if(main<0)return source;
        return (source.substring(0,main)+optical+source.substring(main)).replace("if (true) {", """
            #if defined WORLD_OVERWORLD && defined PROGRAM_GBUFFERS_WATER
            if (friendsSeaBase.z > 0.5 && abs(tbn[2].y) > 0.9) {
                vec4 friendsSurface=friendsSurfaceDetail();
                normal=normalize(vec3(-friendsSurface.x,1.0,-friendsSurface.y));
                if (tbn[2].y < 0.0) normal=-normal;
                normal_tangent=normal*tbn;
            } else
            #endif
            {""");
    }

    private static String photonDistantOptics(String source) throws IOException {
        String optical="\n#ifdef WORLD_OVERWORLD\n"+optics("",true)+"\n#endif\n";
        return source.replace("vec4 draw_distant_water(", optical+"vec4 draw_distant_water(")
            .replace("if (flat_normal.y > eps) {", """
                #ifdef WORLD_OVERWORLD
                vec3 friendsRelative=position_world-cameraPosition;
                if (flat_normal.y > 0.9 && light_levels.y >= 0.9
                    && abs(friendsRelative.y-friendsSeaFrame.y+0.11) <= 1.15) {
                    vec4 friendsSurface=friendsOpticalSurface(friendsRelative.xz,1.0);
                    normal=normalize(vec3(-friendsSurface.x,1.0,-friendsSurface.y));
                } else
                #endif
                if (flat_normal.y > eps) {
                """);
    }
    public static String patch(Path path, String source) {
        String key = path.toString().replace('\\','/');
        int root = key.lastIndexOf("shaders/");
        if (root < 0) return source;
        key = key.substring(root + 8);
        String expected = switch (key) {
            case "lib/colors/lightAndAmbientColors.glsl" -> "5e36bf56ae61c2f90abba01b4a7ce3abf162cfd67a5afd3923fad850ec365516";
            case "lib/atmospherics/sky.glsl" -> "b5a2873e336f9f0d066bc99f86462e423de36be50c5837de70a193175d090501";
            case "src/hi_sky.glsl" -> "306e00da722a9efaea4e93a199c79a53c1dc71ff5cb520b83e5dd6a06f80f6ec";
            case "include/lighting/diffuse_lighting.glsl" -> "fe7ecdd68c143a7b1ff9e08f4ee5ccd12b627b0a5c2839a82e82e7833842cc0b";
            case "programs/deferred1.glsl" -> "60c49b696b3da51ee507408deeef3e5211a213e06295d33d24cbc6858ee35194";
            case "lib/lighting/gbuffersLighting.glsl" -> "ea576f6cfe29e710aebc7125719e8764d3dd2dfeea29cbb4540af0328c8505b8";
            case "program/gbuffers_skybasic.fsh" -> "408843531d0eba54aa6b75886e8d98c4d103b14ccaaa11fac21d9fe8c20a735e";
            case "lib/cloud_view.glsl" -> "d68529b5856b115d293b5982634c0d193d9e1fc6e889b41144c29ec353aea5a1";
            case "gbuffers_water.vsh" -> "d651a09cd013063473b414dfa601052463d668326f825869d5e4a2477cbffb4f";
            case "gbuffers_water.fsh" -> "be5668510f294e854a030c2590b536cbfb2082a706f9960ab1c55e3f0b9c9d3d";
            case "program/gbuffers_water.vsh" -> "1567b153bbd430ce3651627e818caf64dc139c534b26565fe804005b90f52d2e";
            case "program/gbuffers_water.fsh" -> "7a2416232a42682bbaad042cfaac90af52355c93008c6d91bb22903f91eeb3f3";
            case "lib/lighting.glsl" -> "0df522b3c07a47ead986ad7f7920e649a79ccfa7bf2224663db502c41ec614c0";
            case "lib/screen_shadow.glsl" -> "016c4231763816215283bb95b139d4d6566c445dcdf6d206feb7e26222660722";
            case "program/gbuffers_skybasic.glsl" -> "63b73a024e0372ff694542aaa251b757fce6365562652e12e18cf099076b3be6";
            case "program/gbuffers_skytextured.glsl" -> "13505563301b2ecef7e3359acdfb31f3d2c60b28a917b0ed962662a3cee89681";
            case "include/sky/sky.glsl" -> "5029f49e11670a2611f9a0aa08d20a06da48e7a67a3e06a2ef2753a155d99572";
            case "lib/atmosphere/sunMoon.glsl" -> "1c947e5e59bd0fd4e994ce68508e947a6d23dc32148a9ee6a9984b4346f85980";
            case "common/skybasic_fragment.glsl" -> "7c021f8d61e2967a2472119f52953fb99cd6cec074bcbfc181d450ff339720a6";
            case "common/composite_vertex.glsl" -> "0d82fe07371962dfe1c0d79e7fc65af70937d5ff0fcd8e62c8c6f3f013d31c94";
            case "lib/atmospherics/volumetricLight/volumetricLight.glsl" -> "21da0ec83721d64f8a3a187d86f6dbced060b3b98d558fdd78df5e4e581fa52f";
            case "lib/lighting/lightning.glsl" -> "41fd15e26a89b5a3af12824466146f28cc4be7a3cc2123a6efc68f3cc67ee364";
            case "program/final.glsl" -> "025ef123b27e3391556a36a276496f9758cf92ad3e582f7915785663381a8c5a";
            case "common/final_fragment.glsl" -> "908460e1fa2840be3d5dac40d18f4db4693d71ebc7ccc94b6afb4380972667f4";
            case "program/final.fsh" -> "6ecc85ecca5994b81cf42c492cd02e5692b6b20ef1f6ea6709d4c938a3b29ea1";
            case "programs/final.glsl" -> "65cc04ef1b9db10201e6f2c12194f3bc5d0acaf8d84c624a2c5df8e2943d3480";
            case "world0/gbuffers_water.vsh" -> "905e3c821d0bdbe7e323cc6d1ee93e19df5c71746898ea9593b57164f77f4e55";
            case "world0/dh_water.vsh" -> "5f88c5a8dfda31ca95a315d4c98fd2e2de001a665fcf95f5783c1996c47c7306";
            case "world0/gbuffers_water.fsh" -> "6fcdb4c6540ef2c3a03e20ce4be0f92de0ed01e18b23497433bb7194159c9240";
            case "world0/dh_water.fsh" -> "ea212102baab41955359261e4b82a3817a0ae5797ba4cc9da3c8c631aec3d62c";
            case "common/water_blocks_fragment.glsl" -> "8855726eaf7719a54d80d7149eee38f83b830c04974e60688c9cd7dac82484f4";
            case "src/position_vertex_water.glsl" -> "def2ef5e6943a7719f2d24e0f5d94e2378a62633378f288db27dde3e5a209eb4";
            case "src/position_vertex_dh.glsl" -> "1df8327a2b4184a05e55e67691fd32e26a49e4a6c1b7895e1d446a079c9b18b3";
            case "lib/config.glsl" -> "96d22be9ef5e39dd76b14e253a24f16f186e295aa434ffc8c6e6fac4ca1cdb92";
            case "program/gbuffers_all_translucent.vsh" -> PHOTON_VERTEX;
            case "program/gbuffers_all_translucent.fsh" -> PHOTON_FRAGMENT;
            case "include/misc/distant_water.glsl" -> "713eb0f857fecbcaf92e999f9db9cbfeec000631cae96bc2e52c826a45381853";
            case "program/dh_water.vsh" -> "0d9b11f0e709d19aba6e714da5adcf8aec370d9020c22ee49e7b7615491cdf68";
            case "include/fog/overworld/constants.glsl" -> "9e07cc5d8033145393b4fd8c7b4de431fc7d856e10de545f52851a682a6031eb";
            case "include/fog/overworld/raymarched.glsl" -> "19268cb9fdaa66a1cd0bddf0b04ab5d6ec65f54acba3374197bfb49993298f06";
            case "program/dh_water.fsh" -> "7d1e19c8d95675e0af22a24f1a1ad1a313bf130c57d6f5a549651b4a818e3724";
            case "program/dh_terrain.fsh" -> "47c1812dae8e01941748a8059ee5d4f3231aab1d4598cf5aed38b6d2cdde1aa7";
            case "settings.glsl" -> "810104f9b32ba0e11e4c0a35a5ba18d668328da83983bd926374e20fd80d8ea1";
            case "programs/gbuffers_water.glsl" -> "4b4d8f7b7d5da334dfc88c8236a2d9095520aa2e2e84cc0ffa027e7d4786ebbf";
            case "program/dh_terrain.glsl" -> "7a343b8272b84626a499ca2baa9f30d30cfe0c2010add45bc07d484f91e7aced";
            case "common/solid_dh_blocks_fragment.glsl" -> "af67afb4da001fee8bef57dbe9ed6fb606cd0cc70d4e1ef3eea0c4779b568fa9";
            case "common/solid_dh_water_fragment.glsl" -> "2a16365e8d080dc2a80aa15792729710db3075ca8448a161656138ddd27a7f25";
            case "programs/dh_terrain.glsl" -> "2759f4745e7c13b5924acf5bd1962b9fb2468a242e40b24e928a4ea36781b944";
            case "programs/dh_water.glsl" -> "bd14e5142ca580ba26225031b1704de764252c9391b0935a79ccbff8029159a1";
            case "lib/common.glsl" -> "284fe64052d1a0c3d8ddb5317a765ae618c96a64ce7232a20b44646e26f43526";
            default -> null;
        };
        if (expected == null) return source;
        try {
            byte[] data = source.replace("\r\n","\n").strip().getBytes(StandardCharsets.UTF_8);
            String digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
            if (key.equals("program/dh_water.vsh") && digest.equals("63b707ed8301fc1e372d53b5578ce578e7728624947946e42f7c447444f50399"))
                return solsticeWater(source, true);
            if (key.equals("program/dh_water.fsh") && digest.equals("ffdd79d8236b11d480d5182e10171e1e610925fea799f7fa1b8222d9dac549c5"))
                return solsticeOptics(source,true);
            if (!expected.equals(digest)) return source;
            return switch (key) {
                case "lib/colors/lightAndAmbientColors.glsl" -> storm(source)
                    .replace("mix(clearAmbientColor, rainAmbientColor, rainFactor);",
                        "mix(clearAmbientColor, rainAmbientColor, rainFactor) + vec3(0.10, 0.115, 0.15) * friendsStormLight;");
                case "lib/atmospherics/sky.glsl" -> storm(source)
                    .replace("vec3 finalSky = mix(upColor, middleColor, VdotUM1);",
                        "vec3 finalSky = mix(upColor, middleColor, VdotUM1) + vec3(0.095, 0.11, 0.15) * friendsStormLight;");
                case "src/hi_sky.glsl" -> source
                    .replace("    zenithSkyColor = rgbToXyz(ZenithSkyColorRGB);",
                        "    ZenithSkyColorRGB += vec3(0.09, 0.105, 0.14) * friendsStormLight;\n    zenithSkyColor = rgbToXyz(ZenithSkyColorRGB);");
                case "include/lighting/diffuse_lighting.glsl" -> storm(source)
                    .replace("lighting += skylight * get_skylight_falloff(light_levels.y);",
                        "lighting += (skylight + vec3(0.12, 0.14, 0.18) * friendsStormLight) * get_skylight_falloff(light_levels.y);");
                case "programs/deferred1.glsl" -> storm(source)
                    .replace("vec3 skyColor = atmosphereColor *",
                        "vec3 skyColor = vec3(0.05, 0.06, 0.085) * friendsStormLight + atmosphereColor *");
                case "lib/lighting/gbuffersLighting.glsl" -> storm(source)
                    .replace("float lightningFlash = 0.0;",
                        "float lightningFlash = 0.07 * friendsStormLight * lightmap.y;")
                    .replace("lightningFlash = lightningFlashEffect(lightningBoltPosition, worldPos, lightmap.y, 256.0);",
                        "lightningFlash += friendsStormLight * lightningFlashEffect(lightningBoltPosition, worldPos, lightmap.y, 256.0);");
                case "program/gbuffers_skybasic.fsh" -> storm(source)
                    .replace("if (lightningBoltPosition.w > 0.5) {",
                        "if (friendsStormLight > 0.0) {")
                    .replace("sky = min(sky, vec3(0.32, 0.34, 0.40));",
                        "if (lightningBoltPosition.w < 0.5) dirGlow = 0.35;")
                    .replace("vec3(0.55, 0.62, 0.90) * (0.12 + 0.88 * dirGlow)",
                        "vec3(0.11, 0.135, 0.18) * friendsStormLight * (0.55 + 0.45 * dirGlow)");
                case "lib/cloud_view.glsl" -> storm(source)
                    .replace("if (lightningBoltPosition.w > 0.5) {",
                        "if (lightningBoltPosition.w > 0.5 && friendsStormLight > 0.0) {")
                    .replace("exp(-boltDistance * 0.0035) * 1.6;",
                        "exp(-boltDistance * 0.0035) * (0.22 * friendsStormLight);");
                case "gbuffers_water.vsh", "gbuffers_water.fsh" -> source.replace("#version 120", "#version 150 compatibility");
                case "program/gbuffers_water.vsh" -> solsticeWater(source, false);
                case "program/gbuffers_water.fsh" -> solsticeOptics(source,false);
                case "lib/lighting.glsl" -> storm(source)
                    .replace("skyAmbient = ambCol * skyLight * 0.95 * ambF;",
                        "skyAmbient = (ambCol + vec3(0.085, 0.10, 0.14) * friendsStormLight) * skyLight * 0.95 * ambF;")
                    .replace("float ign = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) * 6.2832;", "float ign = 0.3926991;")
                    .replace("ign + float(i) * 2.3999632", "ign + float(i) * (6.2831853 / float(PCSS_FILTER_SAMPLES))")
                    .replace("penumbra * sqrt((float(i) + 0.5) / float(PCSS_FILTER_SAMPLES))", "min(penumbra, 2.0 / texels) * 0.7071068");
                case "lib/screen_shadow.glsl" -> source.replace("fract(jitter) * 0.5", "0.25");
                case "program/gbuffers_skybasic.glsl" -> sky(source.replace("if (absVdotS > sunSizeFactor1) {","if (absVdotS > sunSizeFactor1 && (friendsSkyRealm >= 0.0 || VdotS > 0.0)) {"));
                case "program/gbuffers_skytextured.glsl" -> sky(source.replace("if (isSun || isMoon) {","if (friendsSkyRealm < 0.0 && isMoon && !isSun) discard; if (isSun || isMoon) {"));
                case "include/sky/sky.glsl" -> storm(sky(source.replace("vec4 moon = draw_moon(ray_dir);","vec4 moon = friendsSkyRealm < 0.0 ? vec4(0.0) : draw_moon(ray_dir);")))
                    .replace("result.scattering.xyz + aurora * result.transmittance,",
                        "result.scattering.xyz + vec3(0.10, 0.12, 0.16) * friendsStormLight + aurora * result.transmittance,");
                case "lib/atmosphere/sunMoon.glsl" -> sky(source.replace("if (moon > 0.0) {","if (friendsSkyRealm < 0.0) moon = 0.0; if (moon > 0.0) {"));
                case "common/skybasic_fragment.glsl" -> makeupSun(source);
                case "common/composite_vertex.glsl" -> source.replace(
                    "exposure = (exp(-exposure) * 3.03) + 0.6;",
                    "exposure = (exp(-exposure) * 1.12) + 0.66;");
                case "lib/atmospherics/volumetricLight/volumetricLight.glsl" -> source
                    .replace("vec4 GetVolumetricLight(", "uniform float friendsSubmersion;\nvec4 GetVolumetricLight(")
                    .replace("volumetricLight.rgb *= vlMult;", """
                        volumetricLight.rgb *= vlMult;
                        if (isEyeInWater == 1) {
                            volumetricLight.rgb *= 1.0 - smoothstep(0.06, 0.38, friendsSubmersion);
                        }
                        """);
                case "lib/lighting/lightning.glsl" -> source.replace("return lightning;","return lightning * 0.08;");
                case "program/final.glsl" -> mist(source,"texCoord","gl_FragData[0] = vec4(color,","gl_FragData[0] = vec4(friendsMist(color, texCoord),");
                case "programs/final.glsl" -> mist(source,"texCoord","gl_FragColor.rgb = color;","gl_FragColor.rgb = friendsMist(color, texCoord);");
                case "common/final_fragment.glsl" -> mist(source,"texcoord","gl_FragData[0] = vec4(blockColor,","gl_FragData[0] = vec4(friendsMist(blockColor, texcoord),");
                case "program/final.fsh" -> mist(source,"uv","fragment_color = dither_8bit(fragment_color,","fragment_color = dither_8bit(friendsMist(fragment_color, uv),");
                case "world0/gbuffers_water.vsh", "world0/dh_water.vsh" -> {
                    boolean dh = key.endsWith("/dh_water.vsh");
                    String header = "\n#define FRIENDS_MAKEUP\n" + (dh ? "#define FRIENDS_DISTANT\n" : "") + geometry("varying ");
                    yield source.replace("#version 120","#version 130").replace("#include ",header+"\n#include ");
                }
                case "world0/gbuffers_water.fsh", "world0/dh_water.fsh" -> {
                    boolean dh = key.endsWith("/dh_water.fsh");
                    String header = "\n#define FRIENDS_MAKEUP\n" + (dh ? "#define FRIENDS_DISTANT\n" : "") + optics("varying ",false);
                    yield source.replace("#version 120","#version 130").replace("#include ",header+"\n#include ");
                }
                case "common/water_blocks_fragment.glsl" -> makeupOptics(source,false);
                case "src/position_vertex_water.glsl" -> {
                    ready.add("MakeUp-UltraFast-9.6b.zip");
                    yield source.replace("worldposition = position +", """
                        #ifdef FRIENDS_MAKEUP
                        friendsResetSea(position.xyz);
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
                case "src/position_vertex_dh.glsl" -> source.replace("if(dhMaterialId == DH_BLOCK_WATER)", """
                        #ifdef FRIENDS_MAKEUP
                        friendsResetSea(position.xyz);
                        #endif
                        if(dhMaterialId == DH_BLOCK_WATER)""")
                    .replace("position.y -= 0.125;", """
                        position.y -= 0.125;
                        #ifdef FRIENDS_MAKEUP
                        friendsMoveSea(position.xyz, (gl_TextureMatrix[1]*gl_MultiTexCoord1).y);
                        #endif
                        """);
                case "program/gbuffers_all_translucent.vsh" -> photonPair(path,true) ? photonVertex(source) : source;
                case "program/gbuffers_all_translucent.fsh" -> photonPair(path,false) ? photonFragment(source) : source;
                case "include/misc/distant_water.glsl" -> photonDistantOptics(source);
                case "program/dh_terrain.glsl" -> complementaryFade(source);
                // Remove the radial mask, keeping the native full-resolution depth checks.
                case "common/solid_dh_blocks_fragment.glsl" ->
                    removeBand(source, "// Avoid render unnecessary DH", "vec4 blockColor = tintColor;");
                case "common/solid_dh_water_fragment.glsl" ->
                    makeupOptics(removeBand(source, "// Avoid render unnecessary DH", "float d = texture2DLod("),true)
                        .replace("linearDepth < 0.9999 || visibleDistance < dhNearPlane + inf", "linearDepth < 0.9999");
                case "programs/dh_terrain.glsl" -> solasFade(source);
                case "programs/gbuffers_water.glsl", "programs/dh_water.glsl" ->
                    solasWater(key.endsWith("/dh_water.glsl") ? solasFade(source) : source, key.endsWith("/dh_water.glsl"));
                // Match AW's 160 + 288, preserving secondary cloud layers.
                case "lib/config.glsl" -> storm(source)
                    .replace("#define COLOR_SCHEME 1 ", "#define COLOR_SCHEME 6 ")
                    .replace("#define AOSTEPS 5 ", "#define AOSTEPS 3 ")
                    .replace("#define REFLECTION_SLIDER 2 ", "#define REFLECTION_SLIDER 1 ")
                    .replace("#define BLOOM_SAMPLES 3.0 ", "#define BLOOM_SAMPLES 2.0 ")
                    .replace("#define BLOOM //", "//#define BLOOM //")
                    .replace("#define AVOID_DARK_LEVEL 0.030 ", "#define AVOID_DARK_LEVEL 0.005 ")
                    .replace("// #define IMAGE_SHARPENING", "#define IMAGE_SHARPENING")
                    .replace("#define SHARPENING 0.5 ", "#define SHARPENING 0.2 ")
                    .replace("#define CLOUD_VOL_STYLE 0 ", "#define CLOUD_VOL_STYLE 1 ")
                    .replace("// Cloud parameters", "// Cloud parameters\n#if !defined NETHER && !defined END && !defined UNKNOWN_DIM")
                    .replace("#define CLOUD_PLANE 319.0","#define CLOUD_PLANE 448.0")
                    .replace("#define CLOUD_PLANE_SUP 380.0","#define CLOUD_PLANE_SUP 509.0")
                    .replace("#define CLOUD_PLANE_SUP 590.0","#define CLOUD_PLANE_SUP 719.0")
                    .replace("#define CLOUD_PLANE_CENTER 335.0","#define CLOUD_PLANE_CENTER 464.0")
                    .replace("#define CLOUD_PLANE_CENTER 375.0","#define CLOUD_PLANE_CENTER 504.0")
                    .replace("#define CLOUD_STEPS_AVG", "#else\n" + source.substring(source.indexOf("// Cloud parameters"),source.indexOf("#define CLOUD_STEPS_AVG"))+"\n#endif\n#define CLOUD_STEPS_AVG");
                // Scope the 1024 preset datum to air fog. Clouds and water absorption
                // use their own coordinates. Retain a continuous base under the noise.
                case "include/fog/overworld/constants.glsl" -> source
                    .replace("SEA_LEVEL - 24.0", "144.0 - 24.0")
                    .replace("+ SEA_LEVEL;", "+ 144.0;");
                case "include/fog/overworld/raymarched.glsl" -> source
                    .replace("air_fog_volume_bottom, SEA_LEVEL,", "air_fog_volume_bottom, 144.0,")
                    .replace("density.y *= 4.0 * sqr(noise);", """
                        float shoreWeight = 1.0 - smoothstep(4.0, 22.0, abs(world_pos.y - 144.0));
                        density.y *= mix(4.0 * sqr(noise), 0.72 + 0.56 * noise, shoreWeight);
                        """);
                case "program/dh_terrain.fsh" ->
                    removeBand(source, "// Overdraw fade", "#ifdef NOISE_ON_DH_TERRAIN");
                // Photon's water used to return before checking the native depth.
                // Don't shade the same nearby ocean twice when LODs overlap it.
                case "program/dh_water.fsh" -> removeBand(source, "// Overdraw fade", "// Encode gbuffer data")
                    .replace("float back_depth_mc = texelFetch(depthtex0, ivec2(gl_FragCoord.xy), 0).x;", "")
                    .replace("// Encode gbuffer data", """
                        float back_depth_mc = texelFetch(depthtex0, ivec2(gl_FragCoord.xy), 0).x;
                        if (is_water == 1u && back_depth_mc < 1.0) discard;
                        // Encode gbuffer data""");
                case "settings.glsl" -> source
                    // Photon multiplies world-space height by this scale. Keep
                    // the native 1200 m layer clear of our raised Y=144 sea.
                    .replace("#define CLOUDS_SCALE 10.0 // [1.0 ", "#define CLOUDS_SCALE 3.0 // [1.0 ")
                    .replace("#define BLOCKY_CLOUDS_ALTITUDE 192.0 // [64.0 ",
                        "#define BLOCKY_CLOUDS_ALTITUDE 448.0 // [448.0 64.0 ")
                    .replace("#define GRADE_CONTRAST   1.00 ", "#define GRADE_CONTRAST   1.08 ")
                    .replace("#define GRADE_ORANGE_SAT_BOOST 0.00 ", "#define GRADE_ORANGE_SAT_BOOST 0.20 ")
                    .replace("#define GRADE_TEAL_SAT_BOOST 0.10 ", "#define GRADE_TEAL_SAT_BOOST 0.30 ")
                    .replace("#define AIR_FOG_MIE_DENSITY_NOON      0.0001 ", "#define AIR_FOG_MIE_DENSITY_NOON      0.0006 ")
                    .replace("#define RAIN_OPACITY 0.25 ", "#define RAIN_OPACITY 0.43 ")
                    .replace("//#define GALAXY\n", "#define GALAXY\n")
                    .replace("  #define LIGHTNING_FLASH", "  //#define LIGHTNING_FLASH")
                    .replace("#define CLOUDS_CUMULUS_DENSITY 1.00 ", "#define CLOUDS_CUMULUS_DENSITY 1.15 ");
                case "lib/common.glsl" -> source.replace("#define VC_HEIGHT 190.0 //[",
                    "#define VC_HEIGHT 448.0 //[448.0 ")
                    .replace("#define NORMAL_STRENGTH 3.0 ", "#define NORMAL_STRENGTH 6.0 ")
                    .replace("#define NORMAL_THRESHOLD 0.15 ", "#define NORMAL_THRESHOLD 0.10 ")
                    .replace("#define FLOODFILL_BRIGHTNESS 1.00 ", "#define FLOODFILL_BRIGHTNESS 1.25 ")
                    .replace("#define FLOODFILL_RADIUS 1.6 ", "#define FLOODFILL_RADIUS 1.3 ")
                    .replace("#define BLOOM_STRENGTH_OVERWORLD 1.00 ", "#define BLOOM_STRENGTH_OVERWORLD 0.75 ")
                    .replace("#define RAIN_PUDDLES_STRENGTH 1.00 ", "#define RAIN_PUDDLES_STRENGTH 1.25 ");
                default -> source;
            };
        } catch (IOException | NoSuchAlgorithmException ignored) {
            return source;
        }
    }

    // Called only for the exact shader versions pinned above. Don't use
    // smoothstep(0,0,x): its result is undefined at coincident endpoints.
    private static String removeBand(String source, String from, String until) {
        int start = source.indexOf(from);
        int end = source.indexOf(until, start);
        if (start < 0 || end < start) return source;
        return source.substring(0, start) + "// Friends: native depth only\n" + source.substring(end);
    }

    static String complementaryFade(String source) {
        return source.replace("color.a *= smoothstep(far * 0.4, far * 0.6, lengthCylinder);",
            "// Friends: native depth only");
    }

    private static String solasFade(String source) {
        return removeBand(source, "float dither = Bayer8(gl_FragCoord.xy);",
                source.contains("//Volumetric Clouds Blending") ? "//Volumetric Clouds Blending" : "vec3 noisePos = (worldPos");
    }
}
