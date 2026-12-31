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
    public static boolean distantSupported, terrainSupported, projectedMaterialSupported;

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
                .replace("#define WATER_REFLECT_QUALITY 2 //", "#define WATER_REFLECT_QUALITY 1 //")
                .replace("#define WATER_BUMPINESS 1.25 //", "#define WATER_BUMPINESS 1.50 //")
                .replace("#define WATER_BUMP_SMALL 0.75 //", "#define WATER_BUMP_SMALL 1.40 //")
                .replace("#define WATER_SIZE_MULT 100 //", "#define WATER_SIZE_MULT 120 //")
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

    private static String projectedReflection(String text) {
        return text.replace("// Reflections", """
            #ifdef FRIENDS_PROJECTED_SEA
            if (friendsHasReflectionDetail) normalM=friendsReflectionNormal;
            #endif
            // Reflections""");
    }

    public static String patchReflections(String text) {
        try {
            if (!matches(text, "feea6173d9568d565842d3a59702a717362252671539716ddef881d4d36804f8")) return text;
            return text.replace("// ============================== End of Step 1", """
                #ifdef FRIENDS_PROJECTED_SEA
                    bool friendsManagedReflection=friendsSeaBase.z>0.5&&isEyeInWater!=1;
                    if(friendsManagedReflection) {
                        vec3 seaUp=normalize(upVec);
                        vec3 ray=normalize(reflect(nViewPos,normalM));
                        float elevation=dot(ray,seaUp);
                        float above=0.025+0.5*(elevation-0.025+sqrt(pow2(elevation-0.025)+0.0016));
                        ray=normalize(ray+seaUp*(above-elevation));
                        normalMR=normalize(ray-nViewPos);
                        nViewPosR=ray;RVdotU=dot(ray,upVec);RVdotS=dot(ray,sunVec);
                        geoNormal=seaUp;
                    }
                #endif
                // ============================== End of Step 1""")
                .replace("// ============================== End of Step 2", """
                    #if defined FRIENDS_PROJECTED_SEA && defined GBUFFERS_WATER && defined OVERWORLD && !defined COMPOSITE && WATER_REFLECT_QUALITY == 1 && WORLD_SPACE_REFLECTIONS_INTERNAL == -1
                        // Restore local parallax on the cheap mirror. At distance only the native
                        // sky and mirror are used. No second DH depth search, no change to waves.
                        if (friendsManagedReflection && lViewPos < 28.0 && nViewPosR.z < -0.05) {
                            float stride = max(0.65, 0.16 * lViewPos);
                            vec3 start = viewPos + 0.08 * geoNormal;
                            for (int probe = 0; probe < 4; ++probe) {
                                vec3 trial = start + nViewPosR * stride;
                                vec2 uv = nvec3(gbufferProjection * vec4(trial, 1.0)).xy * 0.5 + 0.5;
                                if (max(abs(uv.x - 0.5), abs(uv.y - 0.5)) > 0.498) break;
                                float depth = texture2D(depthtex, uv).r;
                                vec3 surface = ScreenToView(vec3(uv, depth));
                                if (depth < 1.0 && abs(trial.z - surface.z) < 0.65 * stride) {
                                    float t = (surface.z - start.z) / nViewPosR.z;
                                    vec3 rayPoint = start + nViewPosR * t;
                                    vec2 hitUV = nvec3(gbufferProjection * vec4(rayPoint, 1.0)).xy * 0.5 + 0.5;
                                    float edge = max(abs(hitUV.x - 0.5), abs(hitUV.y - 0.5));
                                    if (t > 0.1 && edge < 0.499) {
                                        float hitDepth = texture2D(depthtex, hitUV).r;
                                        vec3 hitView = ScreenToView(vec3(hitUV, hitDepth));
                                        vec3 hit = (gbufferModelViewInverse * vec4(hitView, 1.0)).xyz;
                                        if (hitDepth < 1.0 && hit.y >= friendsSeaFrame.y - 0.02 && abs(hitView.z - rayPoint.z) < 0.45 + t * 0.06) {
                                            float weight = (1.0 - smoothstep(13.0, 28.0, lViewPos)) * (1.0 - smoothstep(0.46, 0.499, edge));
                                            reflection = mix(reflection, vec4(pow2(texture2D(gaux2, hitUV).rgb * 2.0), 1.0), weight);
                                            break;
                                        }
                                    }
                                }
                                stride *= 2.3;
                            }
                        }
                    #endif
                    """ + "// ============================== End of Step 2")
                // Keep all 30 search steps and both depth buffers. Only shorten hit
                // refinement in water passes, never the later composite or other worlds.
                .replace("int refinementCount = 6;", """
                    #if defined FRIENDS_PROJECTED_SEA && !defined COMPOSITE && (defined GBUFFERS_WATER || defined DH_WATER)
                        int refinementCount = 4;
                    #else
                        int refinementCount = 6;
                    #endif
                    """)
                .replace("bool possibleReflection = dot(normalize(viewRefPos - start), geoNormal) > 0.0;", """
                    bool possibleReflection = dot(normalize(viewRefPos - start), geoNormal) > 0.0;
                    #ifdef FRIENDS_PROJECTED_SEA
                    if(friendsManagedReflection) {
                        vec3 hit=(gbufferModelViewInverse*vec4(viewRefPos,1.0)).xyz;
                        possibleReflection=possibleReflection&&hit.y>=friendsSeaFrame.y-0.02;
                    }
                    #endif""");
        } catch (NoSuchAlgorithmException error) { throw new IllegalStateException(error); }
    }

    public static String patchDistant(String text) {
        try {
            distantSupported = matches(text, "26a848ad9b6757a061b0fc0ca01a0e1a515fc538a6d6d984cf442772c604eaea");
            if (!distantSupported) return text;
            return projectedReflection(ShaderVariants.complementaryFade(text))
                .replace("#include \"/lib/common.glsl\"", "#include \"/lib/common.glsl\"\n" + resource("friends-sea-projected.glsl"))
                .replace("gl_Position = dhProjection * gbufferModelView * position;", """
                    #ifdef OVERWORLD
                    friendsSeaSurface = vec4(0.0);
                    friendsSeaBase = vec3(position.xz,0.0);
                    if (dhMaterialId == DH_BLOCK_WATER) friendsMoveSea(position.xyz, GetLightMapCoordinates().y);
                    if (gl_Normal.y < 0.9) { friendsSeaSurface = vec4(0.0); friendsSeaBase.z = 0.0; }
                    #endif
                    gl_Position = dhProjection * gbufferModelView * position;""");
        } catch (IOException | NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    public static String patchWaterMaterial(String text) {
        try {
            projectedMaterialSupported=matches(text, "fc8ac09f090b019cd2000fcd2737b2231092a3b572948bea6609887b424a32dc");
            if (!projectedMaterialSupported) return text;
            return text.replace("waterPos = 0.032 * (waterPos + worldPos.y * 2.0);", """
                waterPos = 0.032 * (waterPos + worldPos.y * 2.0);
                #ifdef FRIENDS_PROJECTED_SEA
                vec2 friendsOpticalDetail;
                  vec4 friendsSurface=friendsGeometrySurface(playerPos,friendsOpticalDetail);
                bool friendsUseSurface=friendsSurface.w>0.5;
                #if WATER_STYLE >= 2 && !defined PHYSICS_OCEAN_V3
                vec2 friendsDetailPoint=friendsMaterialPoint(playerPos);
                float friendsDetailFootprint=max(0.02,max(length(dFdx(friendsDetailPoint)),length(dFdy(friendsDetailPoint))));
                #endif
                if (friendsUseSurface) {
                    vec2 seaPoint=friendsPlanePoint(playerPos)+cameraPosition.xz;
                    waterPos=0.032*(seaPoint+(friendsSeaFrame.y+cameraPosition.y-0.11)*2.0);
                }
                #endif
                """)
                .replace("#if !defined PHYSICS_OCEAN_V3 && (WATER_STYLE >= 2", """
                    #ifdef FRIENDS_PROJECTED_SEA
                    #if !defined PHYSICS_OCEAN_V3 && WATER_STYLE >= 2
                    vec2 normalMed=vec2(0.0), normalSmall=vec2(0.0);
                    #endif
                    if (!friendsUseSurface) {
                    #endif
                    #if !defined PHYSICS_OCEAN_V3 && (WATER_STYLE >= 2""")
                .replace("vec2 normalMed = texture2D", """
                    #ifndef FRIENDS_PROJECTED_SEA
                    vec2
                    #endif
                    normalMed = texture2D""")
                .replace("vec2 normalSmall = texture2D", """
                    #ifndef FRIENDS_PROJECTED_SEA
                    vec2
                    #endif
                    normalSmall = texture2D""")
                .replace("// ============================== End of Step 2", """
                    #ifdef FRIENDS_PROJECTED_SEA
                    } else {
                        vec3 surfaceNormal=normalize(mat3(gbufferModelView)*vec3(-friendsSurface.x,1.0,-friendsSurface.y));
                        if(dot(nViewPos,surfaceNormal)>0.0)surfaceNormal=-surfaceNormal;
                        normalM=surfaceNormal;
                        geoNormal=surfaceNormal;
                        worldGeoNormal=normalize(mat3(gbufferModelViewInverse)*surfaceNormal);
                        fresnel=clamp(1.0+dot(normalM,nViewPos),0.0,1.0);
                        fresnel2=pow2(fresnel);
                        fresnel4=pow2(fresnel2);
                        #ifdef GBUFFERS_WATER
                        fresnelM=pow3(fresnel);
                        #endif
                        #if WATER_STYLE >= 2
                        wind*=2.5;
                        #endif
                    }
                    #endif
                    // ============================== End of Step 2""")
                .replace("// ============================== End of Step 3", """
                    #ifdef FRIENDS_PROJECTED_SEA
                    #if WATER_STYLE >= 2 && !defined PHYSICS_OCEAN_V3
                    if(friendsUseSurface&&friendsSeaAppearance.z>=1.5) {
                        vec2 nativeUV=0.08*(friendsDetailPoint+cameraPosition.xz+(friendsSeaFrame.y+cameraPosition.y-0.11)*2.0)
                            *(float(WATER_SIZE_MULT)*0.01);
                        vec2 nativeDetail=friendsNativeWaterDetail(gaux4,nativeUV,wind,friendsDetailFootprint,
                            vec4(WATER_BUMP_MED,WATER_BUMP_SMALL,WATER_BUMP_BIG,WATER_BUMPINESS),
                            friendsProjectedGain(friendsDetailPoint),fresnel);
                        friendsOpticalDetail=0.18*friendsOpticalDetail+nativeDetail;
                        friendsOpticalDetail*=min(1.0,0.22/max(length(friendsOpticalDetail),0.0001));
                    }
                    #endif
                    if (friendsUseSurface&&dot(friendsOpticalDetail,friendsOpticalDetail)>0.00000001) {
                        vec3 rippleNormal=normalize(mat3(gbufferModelView)*vec3(-friendsSurface.x-friendsOpticalDetail.x,1.0,-friendsSurface.y-friendsOpticalDetail.y));
                        if(dot(rippleNormal,normalM)<0.0)rippleNormal=-rippleNormal;
                        float facing=dot(nViewPos,rippleNormal);
                        if(facing> -0.02)rippleNormal=normalize(rippleNormal-nViewPos*(facing+0.02));
                        friendsReflectionNormal=rippleNormal;
                        friendsHasReflectionDetail=true;
                    }
                    #endif
                    // ============================== End of Step 3""")
                .replace("vec3 lightNormal = normalize(vec3(lightNormalP, 1.0) * tbnMatrix);", """
                    vec3 lightNormal = normalize(vec3(lightNormalP, 1.0) * tbnMatrix);
                    #ifdef FRIENDS_PROJECTED_SEA
                      if (friendsUseSurface) lightNormal=friendsHasReflectionDetail
                          ? normalize(mix(normalM,friendsReflectionNormal,0.45)) : normalM;
                    #endif
                      """)
                .replace("// ============================== End of Step 4", """
                    #ifdef FRIENDS_PROJECTED_SEA
                    if(friendsUseSurface&&friendsHasReflectionDetail)
                        reflectMult*=1.0-0.08*smoothstep(0.025,0.19,length(friendsOpticalDetail));
                    #endif
                    // ============================== End of Step 4""");
        } catch (NoSuchAlgorithmException error) { throw new IllegalStateException(error); }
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
            try (var stream = SeaShaderSource.class.getResourceAsStream("/friends-sea-projected.glsl")) {
                if (stream == null) throw new IllegalStateException("Missing friends-sea-projected.glsl");
                String patch = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
                return projectedReflection(text).replace("#include \"/lib/common.glsl\"", "#include \"/lib/common.glsl\"\n" + patch)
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
