package friends.maritime;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipFile;
import java.io.StringReader;
import java.io.IOException;
import java.util.regex.Pattern;

/** Only modify pinned shaders.properties files. */
public final class PackProfiles {
    private static final String COMPLEMENTARY = "558cdf00f1e17df1238524c2862d55cb415570ae40dee1087148bd8f58a7358d";
    private static final String SOLSTICE = "f86ea3485c451e4335e07ec6f02b59e217eadc6b955c1288cdfe8924cab907ea";
    private static final Pattern PROFILE = Pattern.compile("(?m)^[ \\t]*profile\\.([A-Za-z0-9_]+)[ \\t]*=([^\\r\\n]*)");
    private static Map<String,String> styles(String hash) {
        return switch(hash) {
            case COMPLEMENTARY -> Map.of(
                "LOW","SHADER_STYLE=1 WATER_REFLECT_QUALITY=1 CLOUD_STYLE_DEFINE=1 WATER_STYLE_DEFINE=1",
                "MEDIUM","SHADER_STYLE=1 WATER_REFLECT_QUALITY=1 CLOUD_STYLE_DEFINE=1 WATER_STYLE_DEFINE=2",
                "HIGH","SHADER_STYLE=4 WATER_REFLECT_QUALITY=1 CLOUD_STYLE_DEFINE=3 WATER_STYLE_DEFINE=3");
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

    // Let Iris persist and subsequently edit the settings in its own file.
    public static Properties fresh(Path file) {
        Properties out=new Properties();
        String key=file.getFileName().toString();
        if(!key.endsWith(".zip.txt") || Files.exists(file))return out;
        Path zip=file.resolveSibling(key.substring(0,key.length()-4));
        if(!Files.isRegularFile(zip))return out;
        try(var z=new ZipFile(zip.toFile())){
            var entry=z.getEntry("shaders/shaders.properties");
            if(entry==null || entry.getSize()<0 || entry.getSize()>1048576)return out;
            String source=new String(z.getInputStream(entry).readNBytes(1048576),StandardCharsets.ISO_8859_1);
            String curated=select(source);
            if(curated==source)return out;
            Properties profiles=new Properties();
            profiles.load(new StringReader(curated));
            String initial=key.equals("Solstice-v3.1.zip.txt") ? "profile.MEDIUM" : profiles.stringPropertyNames().stream()
                .filter(k->k.equalsIgnoreCase("profile.high") || k.startsWith("profile.High_"))
                .findFirst().orElseThrow(IllegalArgumentException::new);
            inherit(profiles,initial,out,0);
            return out;
        }catch(IOException|IllegalArgumentException ex){return new Properties();}
    }

    private static void inherit(Properties profiles,String key,Properties out,int depth) {
        if(depth>3)throw new IllegalArgumentException(key);
        for(String token:profiles.getProperty(key,"").split("\\s+")){
            if(token.isEmpty())continue;
            if(token.startsWith("profile.")){inherit(profiles,token,out,depth+1);continue;}
            String[] pair=token.split("[=:]",2);
            out.setProperty(pair[0].replaceFirst("^!",""),pair.length==2?pair[1]:Boolean.toString(!token.startsWith("!")));
        }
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
        if (hash.equals(SOLSTICE)) {
            return PROFILE.matcher(source).replaceAll(match -> switch (match.group(1)) {
                case "LOW", "MEDIUM", "HIGH" -> match.group();
                default -> "";
            });
        }
        var styles=styles(hash);
        if(styles.isEmpty())return source;
        // Solas inherits LOW -> MEDIUM -> HIGH. Explicit overrides on every tier
        // keep texture flags from leaking when cycling back from HIGH.
        String result=PROFILE.matcher(source).replaceAll(match -> {
            String name=match.group(1);
            if(!styles.containsKey(name))return "";
            // Testigo is based on MakeUp High with shadows disabled, not on its native Low.
            if(name.equals("low") && styles.containsKey("shadowless_medium"))return "";
            var values=new LinkedHashMap<String,String>();
            merge(values,match.group(2));
            merge(values,styles.get(name));
            if(styles.containsKey("shadowless_medium"))merge(values,"COLOR_SCHEME=6 !BLOOM !DOF !MOTION_BLUR AVOID_DARK_LEVEL=0.005 IMAGE_SHARPENING SHARPENING=0.2");
            if(styles.get(name).contains("BLOCKY_CLOUDS"))merge(values,"!DIRECTIONAL_LIGHTMAPS");
            if(styles.get(name).contains("PLANAR_CLOUDS"))merge(values,"!LPV_CLOUDY_FOG !SHADOW_ENTITIES");
            String base="profile."+name+"="+String.join(" ",values.values());
            if(!name.equalsIgnoreCase("high"))return base;
            String label;
            String delta;
            if(values.containsKey("SHADER_STYLE")){
                label="High_RainGlow";
                delta="COLORED_LIGHTING=192 DETAIL_QUALITY=3 RAIN_PUDDLES=2";
            }else if(values.containsKey("COLOR_SCHEME")){
                label="Low_Testigo";
                delta="!COLORED_SHADOW !SHADOW_CASTING COLOR_SCHEME=7 SHADOW_QTY_SLIDER=1 SHADOW_DISTANCE_SLIDER=0 V_CLOUDS=1";
            }else if(values.containsKey("BLOCKY_CLOUDS")){
                label="High_StylistaLight";
                delta="DIRECTIONAL_LIGHTMAPS AIR_FOG_COLORED_LIGHT_SHAFTS COLORED_LIGHTS";
            }else{
                label="High_UltraFog";
                delta="LPV_CLOUDY_FOG SHADOW_ENTITIES VL_SAMPLES=12";
            }
            merge(values,delta);
            String replacement="profile."+label+"="+String.join(" ",values.values());
            return label.equals("Low_Testigo") ? base+"\n"+replacement : replacement;
        });
        if(styles.containsKey("LOW") && source.contains("dhClouds=off") && source.contains("screen.VANILLA_CLOUDS_CONFIG"))
            result=result.replace("clouds=off","#ifndef VANILLA_CLOUDS\nclouds=off\n#endif");
        if (hash.equals(COMPLEMENTARY)) {
            // MC 1.21.1 / Iris 1.8.14 has none of these inputs. The shader still
            // reads the resulting uniforms. Preserve them with their neutral values.
            result = Pattern.compile("(?m)^([ \\t]*(?:uniform\\.float\\.in(?:PaleGarden|SulfurCaves|IceCaves)"
                    + "|variable\\.float\\.endFlashFactor0)=)[^\\r\\n]*")
                .matcher(result).replaceAll(m -> m.group(1) + "0.0");
        }
        return result;
    }
}
