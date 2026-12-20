package friends.maritime;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** Only modify the four exact shaders.properties shipped by the pack. */
public final class PackProfiles {
    private static final Pattern PROFILE = Pattern.compile("(?m)^[ \\t]*profile\\.([A-Za-z0-9_]+)[ \\t]*=([^\\r\\n]*)");
    private static Map<String,String> styles(String hash) {
        return switch(hash) {
            case "558cdf00f1e17df1238524c2862d55cb415570ae40dee1087148bd8f58a7358d" -> Map.of(
                "LOW","SHADER_STYLE=1 CLOUD_STYLE_DEFINE=1 WATER_STYLE_DEFINE=1",
                "MEDIUM","SHADER_STYLE=1 CLOUD_STYLE_DEFINE=1 WATER_STYLE_DEFINE=2",
                "HIGH","SHADER_STYLE=4 CLOUD_STYLE_DEFINE=3 WATER_STYLE_DEFINE=3");
            case "ed4d171c740aedc5ee31611bfec1629e84cdadedf5c25ba339aa1a6da7b5475f" -> Map.of(
                "shadowless_medium","V_CLOUDS=0 CLOUD_VOL_STYLE=1 WATER_TEXTURE=1 VANILLA_WATER",
                "low","V_CLOUDS=1 CLOUD_VOL_STYLE=1 WATER_TEXTURE=1 !VANILLA_WATER",
                "high","V_CLOUDS=2 CLOUD_VOL_STYLE=0 WATER_TEXTURE=0 !VANILLA_WATER");
            case "c08c43a575d0a949a7f2788dafc6f0b0a8c33b8a2fa7b5d19b42730d96e6342f" -> Map.of(
                "low","BLOCKY_CLOUDS !BLOCKY_CLOUDS_LAYER_2 BLOCKY_CLOUDS_ROUNDNESS=0.01 WATER_TEXTURE=WATER_TEXTURE_VANILLA !WATER_WAVES",
                "medium","BLOCKY_CLOUDS !BLOCKY_CLOUDS_LAYER_2 BLOCKY_CLOUDS_ROUNDNESS=0.28 WATER_TEXTURE=WATER_TEXTURE_HIGHLIGHT WATER_WAVES",
                "high","!BLOCKY_CLOUDS !BLOCKY_CLOUDS_LAYER_2 BLOCKY_CLOUDS_ROUNDNESS=0.28 WATER_TEXTURE=WATER_TEXTURE_OFF WATER_WAVES");
            case "8780e976ec8f957387361a780fb9cbd2b8e56ff3a2c95669b6f8495130a6581f" -> Map.of(
                "LOW","VANILLA_CLOUDS !PLANAR_CLOUDS !VOLUMETRIC_CLOUDS VANILLA_WATER WATER_NORMALS=0",
                "MEDIUM","!VANILLA_CLOUDS PLANAR_CLOUDS !VOLUMETRIC_CLOUDS !VANILLA_WATER WATER_NORMALS=2",
                "HIGH","!VANILLA_CLOUDS PLANAR_CLOUDS VOLUMETRIC_CLOUDS !VANILLA_WATER WATER_NORMALS=3");
            default -> Map.of();
        };
    }

    private static void merge(Map<String,String> values, String tokens) {
        for(String token : tokens.trim().split("\\s+")) {
            String key = token.replaceFirst("^!", "").split("[=:]",2)[0];
            values.put(key,token);
        }
    }

    public static String select(String source) {
        if(source==null)return null;
        final String hash;
        try {
            hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(source.getBytes(StandardCharsets.ISO_8859_1)));
        } catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
        var styles=styles(hash);
        if(styles.isEmpty())return source;
        // Solas inherits LOW -> MEDIUM -> HIGH. Explicit overrides on every tier
        // keep texture flags from leaking when cycling back from HIGH.
        String result=PROFILE.matcher(source).replaceAll(match -> {
            String name=match.group(1);
            if(!styles.containsKey(name))return "";
            var values=new LinkedHashMap<String,String>();
            merge(values,match.group(2));
            merge(values,styles.get(name));
            return "profile."+name+"="+String.join(" ",values.values());
        });
        if(styles.containsKey("LOW") && source.contains("dhClouds=off") && source.contains("screen.VANILLA_CLOUDS_CONFIG"))
            result=result.replace("clouds=off","#ifndef VANILLA_CLOUDS\nclouds=off\n#endif");
        return result;
    }
}
