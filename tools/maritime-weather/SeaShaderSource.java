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
                    .replace("playerPos = position.xyz;", """
                        #if defined OVERWORLD && !defined GBUFFERS_COLORWHEEL_TRANSLUCENT
                        friendsSeaSurface = vec4(0.0);
                        bool friendsMoved = mat == 32000 && friendsMoveSea(position.xyz);
                        // Side vertices still move to keep the water mesh connected.
                        if (dot(normal, normalize(gbufferModelView[1].xyz)) < 0.9)
                            friendsSeaSurface = vec4(0.0);
                        #endif
                        playerPos = position.xyz;""")
                    .replace("// Blending", """
                        #if defined OVERWORLD && !defined GBUFFERS_COLORWHEEL_TRANSLUCENT
                        if (mat == 32000 && friendsSeaSurface.w > 0.5) {
                            vec3 tiltedUp = normalize(mat3(gbufferModelView) *
                                vec3(-friendsSeaSurface.x, 1.0, -friendsSeaSurface.y));
                            normalM = friendsTiltNormal(normalM, upVec, tiltedUp);
                            geoNormal = friendsTiltNormal(geoNormal, upVec, tiltedUp);
                            worldGeoNormal = normalize(mat3(gbufferModelViewInverse) * geoNormal);
                            fresnel = clamp(1.0 + dot(normalM, nViewPos), 0.0, 1.0);
                            if (isEyeInWater != 1) {
                                fresnelM = pow3(fresnel);
                                // Texture the crest with the shader's own noise, anchored to the world.
                                float crestNoise = texture2D(noisetex, (playerPos.xz + cameraPosition.xz) * 0.12).g;
                                float crestFoam = friendsSeaSurface.z * smoothstep(0.25, 0.7, crestNoise);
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
