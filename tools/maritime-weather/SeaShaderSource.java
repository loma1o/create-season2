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
                return text.replace("attribute vec4 mc_Entity;", patch + "\nattribute vec4 mc_Entity;")
                    .replace("playerPos = position.xyz;", """
                        #if defined OVERWORLD && !defined GBUFFERS_COLORWHEEL_TRANSLUCENT
                        bool friendsMoved = mat == 32000 && friendsMoveSea(position.xyz);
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
