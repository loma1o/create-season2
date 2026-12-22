package friends.maritime;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class SeaShaderSource {
    public static final String PACK = "ComplementaryReimagined_r5.10.zip";
    private static final String FINGERPRINT = "751eae6edaab0cc0f843ef74f33561ba11d6118b5d987fc58fcd8c85fdb49879";
    public static boolean supported;
    public static boolean distantSupported, terrainSupported;

    private static boolean matches(String text, String fingerprint) throws NoSuchAlgorithmException {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8))).equals(fingerprint);
    }
    static String resource(String name) throws IOException {
        try (var stream = SeaShaderSource.class.getResourceAsStream("/" + name)) {
            if (stream == null) throw new IllegalStateException("Missing " + name);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    public static String patchWind(String text) {
        try {
            if (matches(text, "165394e4ef68e4164f26417d18a014b814c440e8a0a0c080c1755763521ca8ed")
                    || matches(text, "a58165625f6301e9b7a38dfd247846a30afc078772bcc1dfd04e2bb6050ca9e5")
                    || matches(text, "e5f04b98fd6444ea6bddd8716a8f40566eeee5929e2413b2e751e37fdcaab064")) {
                return text.replace("syncedTime;", "\n#ifdef FRIENDS_CLOUD_CLOCK\nFRIENDS_CLOUD_CLOCK;\n#else\nsyncedTime;\n#endif\n");
            }
        } catch (NoSuchAlgorithmException ignored) {}
        return text;
    }

    public static String patchClouds(String text) {
        try {
            if (!matches(text, "25ccf0f9e333f20ffb78a26e546dbc67ce11a8f932eb69695db1ef8e48202b58")) return text;
            return text.replace("    float syncedTime =", "    uniform float friendsCloudTime;\n#define FRIENDS_CLOUD_CLOCK friendsCloudTime\n    float syncedTime =")
                // Change only the defaults. Iris still parses the original option lists and overrides.
                .replace("#define T_SATURATION 1.00 ", "#define T_SATURATION 1.15 ")
                .replace("#define T_VIBRANCE 1.00 ", "#define T_VIBRANCE 1.20 ")
                .replace("#define TM_CONTRAST 1.05 ", "#define TM_CONTRAST 1.10 ")
                .replace("#define TM_EXPOSURE 1.00 ", "#define TM_EXPOSURE 1.05 ")
                .replace("const float shadowDistance = 192.0;", "const float shadowDistance = 128.0;")
                .replace("#define LIGHTSHAFT_QUALI_DEFINE 2 //", "#define LIGHTSHAFT_QUALI_DEFINE 1 //")
                .replace("#define BLOCK_REFLECT_QUALITY 3 //", "#define BLOCK_REFLECT_QUALITY 1 //")
                .replace("    float cloudHeightM = isnan(cloudHeight)",
                    "#ifdef OVERWORLD\n"
                    + "    uniform float friendsCloudAltitude;\n"
                    + "#endif\n"
                    + "    float cloudHeightM = isnan(cloudHeight)")
                .replace("    int cloudAlt1i = int(CLOUD_ALT1 + cloudHeightOffset);",
                    "#ifdef OVERWORLD\n"
                    + "    int cloudAlt1i = int(friendsCloudAltitude + float(CLOUD_ALT1) - 192.0);\n"
                    + "    int cloudAlt2i = int(friendsCloudAltitude + float(CLOUD_ALT2) - 192.0);\n"
                    + "#else\n"
                    + "    int cloudAlt1i = int(CLOUD_ALT1 + cloudHeightOffset);")
                .replace("    int cloudAlt2i = int(CLOUD_ALT2 + cloudHeightOffset);",
                    "    int cloudAlt2i = int(CLOUD_ALT2 + cloudHeightOffset);\n#endif")
                .replace("const float rainTexOpacity = 0.25;", "const float rainTexOpacity = 0.65;")
                .replace("const float rainTexOpacity = pow(0.25,", "const float rainTexOpacity = pow(0.65,");
        } catch (NoSuchAlgorithmException error) { throw new IllegalStateException(error); }
    }

    public static String patchDistant(String text) {
        try {
            distantSupported = matches(text, "26a848ad9b6757a061b0fc0ca01a0e1a515fc538a6d6d984cf442772c604eaea");
            if (!distantSupported) return text;
            return ShaderVariants.complementaryFade(text)
                .replace("#include \"/lib/common.glsl\"", "#include \"/lib/common.glsl\"\n" + resource("friends-sea.glsl"))
                .replace("gl_Position = dhProjection * gbufferModelView * position;", """
                    #ifdef OVERWORLD
                    friendsSeaSurface = vec4(0.0);
                    friendsSeaBase = vec3(position.xz,0.0);
                    if (dhMaterialId == DH_BLOCK_WATER) friendsMoveSea(position.xyz, GetLightMapCoordinates().y);
                    if (gl_Normal.y < 0.9) { friendsSeaSurface = vec4(0.0); friendsSeaBase.z = 0.0; }
                    #endif
                    gl_Position = dhProjection * gbufferModelView * position;""")
                .replace("float fresnelM = (pow3(fresnel)", """
                    #ifdef OVERWORLD
                    vec4 friendsSurface = friendsSurfaceDetail();
                    if (mat == DH_BLOCK_WATER && friendsSurface.w > 0.001) {
                        vec3 tiltedUp = normalize(mat3(gbufferModelView) * vec3(-friendsSurface.x,1.0,-friendsSurface.y));
                        normalM = friendsTiltNormal(normalM,upVec,tiltedUp);
                        geoNormal = friendsTiltNormal(geoNormal,upVec,tiltedUp);
                        worldGeoNormal = normalize(mat3(gbufferModelViewInverse)*geoNormal);
                        fresnel = clamp(1.0+dot(normalM,nViewPos),0.0,1.0);
                        float foam = friendsSurface.z * smoothstep(0.25,0.7,texture2D(noisetex,(playerPos.xz+cameraPosition.xz)*0.12).g);
                        if (isEyeInWater != 1) { color = mix(color,vec4(0.9,0.95,1.0,1.0),foam); reflectMult *= 1.0-foam; }
                    }
                    #endif
                    float fresnelM = (pow3(fresnel)""");
        } catch (IOException | NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    public static String patchTerrain(String text) {
        try {
            terrainSupported = matches(text, "381e8d1f772a80ddd1314e74c2b0633e92bbfbdfddab5e1fe9c6093a5c5870fe");
            if (!terrainSupported) return text;
            return text.replace("//Program//", resource("friends-ground.glsl") + "\n//Program//")
                .replace("DoLighting(color, shadowMult, playerPos", """
                    #if defined OVERWORLD && !defined GBUFFERS_COLORWHEEL
                    // Cover is albedo here: Complementary supplies lighting and fog afterwards.
                    float awMark = glColorRaw.a * 255.0;
                    vec4 awOpen = vec4(smoothstep(216.0,238.0,lmCoord.y*240.0),
                        step(236.5,awMark)*step(awMark,253.5), 1.0-step(0.5,abs(awMark-248.0)),lmCoord.y);
                    friendsApplyGroundCover(color,playerPos,awOpen,lmCoord.x,texCoord);
                    #endif
                    DoLighting(color, shadowMult, playerPos""");
        } catch (IOException | NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    // Apply to the local original at shader compilation. The mod only ships its own GLSL.
    public static String patch(String text) {
        try {
            var bytes = text.getBytes(StandardCharsets.UTF_8);
            supported = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)).equals(FINGERPRINT);
            if (!supported) return text;
            try (var stream = SeaShaderSource.class.getResourceAsStream("/friends-sea.glsl")) {
                if (stream == null) throw new IllegalStateException("Missing friends-sea.glsl");
                String patch = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
                return text.replace("#include \"/lib/common.glsl\"", "#include \"/lib/common.glsl\"\n" + patch)
                    // Deep Seas also patches this translucent program. Expose the pinned
                    // pack's glass material IDs to its hull-depth discard.
                    .replace("flat in int mat;", "flat in int mat;\nbool friendsIsClearGlass() { return mat == 32008 || mat == 32012; }")
                    .replace("playerPos = position.xyz;", """
                        #if defined OVERWORLD && !defined GBUFFERS_COLORWHEEL_TRANSLUCENT
                        friendsSeaSurface = vec4(0.0);
                        friendsIceDamping = 1.0;
                        friendsSeaBase = vec3(position.xz,0.0);
                        bool friendsMoved = mat == 32000 && friendsMoveSea(position.xyz,lmCoord.y);
                        // Side vertices still move to keep the water mesh connected.
                        if (dot(normal, normalize(gbufferModelView[1].xyz)) < 0.9)
                            { friendsSeaSurface = vec4(0.0); friendsSeaBase.z = 0.0; }
                        #endif
                        playerPos = position.xyz;""")
                    .replace("// Blending", """
                        #if defined OVERWORLD && !defined GBUFFERS_COLORWHEEL_TRANSLUCENT
                        vec4 friendsSurface = friendsSurfaceDetail();
                        if (mat == 32000 && friendsSurface.w > 0.001) {
                            vec3 tiltedUp = normalize(mat3(gbufferModelView) *
                                vec3(-friendsSurface.x, 1.0, -friendsSurface.y));
                            normalM = friendsTiltNormal(normalM, upVec, tiltedUp);
                            geoNormal = friendsTiltNormal(geoNormal, upVec, tiltedUp);
                            worldGeoNormal = normalize(mat3(gbufferModelViewInverse) * geoNormal);
                            fresnel = clamp(1.0 + dot(normalM, nViewPos), 0.0, 1.0);
                            if (isEyeInWater != 1) {
                                fresnelM = pow3(fresnel);
                                // Texture the crest with the shader's own noise, anchored to the world.
                                float crestNoise = texture2D(noisetex, (playerPos.xz + cameraPosition.xz) * 0.12).g;
                                float crestFoam = friendsSurface.z * smoothstep(0.25, 0.7, crestNoise);
                                color = mix(color, vec4(0.9, 0.95, 1.0, 1.0), crestFoam);
                                reflectMult *= 1.0 - crestFoam;
                                translucentMult.rgb *= 1.0 - crestFoam;
                            }
                        }
                        #endif
                        // Blending""")
                    .replace("DoWave(position.xyz, mat);", """
                        #if defined OVERWORLD && !defined GBUFFERS_COLORWHEEL_TRANSLUCENT
                        if (!friendsMoved)
                        #endif
                        DoWave(position.xyz, mat);""");
            }
        } catch (IOException | NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
