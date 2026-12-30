package friends.maritime;

import java.io.StringReader;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.ZipFile;

public final class PackProfilesCheck {
    public static void main(String[] args) throws Exception {
        if(args.length!=4 && args.length!=5)throw new IllegalArgumentException("Expected Complementary, MakeUp, Photon, Solas and optional Solstice");
        if(args.length==5) checkSolstice(args[4]);
        int i=0;
        for(String file:Arrays.copyOf(args,4))try(var zip=new ZipFile(file)){
            switch(i) {
                case 0 -> checkStorm(zip,"lib/colors/lightAndAmbientColors.glsl","lib/atmospherics/sky.glsl");
                case 1 -> checkStorm(zip,"lib/config.glsl","src/hi_sky.glsl");
                case 2 -> checkStorm(zip,"include/lighting/diffuse_lighting.glsl","include/sky/sky.glsl");
                case 3 -> checkStorm(zip,"lib/lighting/gbuffersLighting.glsl","programs/deferred1.glsl");
            }
            String finalPath="shaders/"+List.of("program/final.glsl","common/final_fragment.glsl",
                "program/final.fsh","programs/final.glsl").get(i);
            String shader=new String(zip.getInputStream(zip.getEntry(finalPath)).readAllBytes(),StandardCharsets.UTF_8);
            String fog=ShaderVariants.patch(Path.of(finalPath),shader);
            if(i!=2)for(boolean water:new boolean[]{false,true}){
                String part=water?"water":"terrain";
                String name="shaders/"+switch(i){
                    case 0 -> "program/dh_"+part+".glsl";
                    case 1 -> "common/solid_dh_"+(water?"water":"blocks")+"_fragment.glsl";
                    default -> "programs/dh_"+part+".glsl";
                };
                String raw=new String(zip.getInputStream(zip.getEntry(name)).readAllBytes(),StandardCharsets.UTF_8);
                boolean sea=i==0 && water;
                String result=sea?SeaShaderSource.patchDistant(raw):ShaderVariants.patch(Path.of(name),raw);
                if(i==3 && water) try(var fs=java.nio.file.FileSystems.newFileSystem(Path.of(file))) {
                    var entry=fs.getPath("/"+name);
                    result=ShaderVariants.patch(entry,raw);
                }
                if(!water && (!result.contains("friendsDhSectionReady(") || !result.contains("// Friends: native depth only"))) throw new AssertionError("Terrain ready mask missing: "+name);
                if(water && i!=3 && ((i==1 ? !result.contains("friendsManaged") : !result.contains("// Friends: native depth only")) || (i!=1 && !result.contains("friendsMoveSea("))
                        || result.contains("visibleDistance < dhNearPlane") || result.contains("if (viewLength < minDist)")
                        || result.contains("smoothstep(far * 0.4, far * 0.6, lengthCylinder)")
                        || !result.contains(switch (i) {
                            case 0 -> "texture2D(depthtex0, screenPos.xy).r < 1.0";
                            case 1 -> "if(linearDepth < 0.9999)";
                            default -> "if (opaqueDepth < 1.0)";
                        }))) throw new AssertionError(name);
                if(water && i==3 && (!result.contains("friendsSolasNormal(worldPos,friendsFlat,false)") || !result.contains("friendsDhSectionReady(worldPos+cameraPosition)") || result.contains("if (viewLength < minDist)") || result.contains("friendsMoveSea(position.xyz") || !result.contains("friendsSolasNativeZ"))) throw new AssertionError(name);
                String custom=raw+"//modified";
                if(!(sea?SeaShaderSource.patchDistant(custom):ShaderVariants.patch(Path.of(name),custom)).equals(custom))
                    throw new AssertionError("custom "+name);
            }
            if(i==0 || i==1){
                String entry=i==0 ? "shaders/lib/atmospherics/volumetricLight/volumetricLight.glsl"
                    : "shaders/common/composite_vertex.glsl";
                String raw=new String(zip.getInputStream(zip.getEntry(entry)).readAllBytes(),StandardCharsets.UTF_8);
                String result=ShaderVariants.patch(Path.of(entry),raw);
                if (!result.contains(i==0 ? "smoothstep(0.06, 0.38, friendsSubmersion)" : "* 1.12) + 0.66;")
                        || !ShaderVariants.patch(Path.of(entry),raw+"//changed").equals(raw+"//changed"))
                    throw new AssertionError(entry);
            }
            String[] skies=switch(i){
                case 0->new String[]{"program/gbuffers_skybasic.glsl","program/gbuffers_skytextured.glsl"};
                case 1->new String[]{"common/skybasic_fragment.glsl"};
                case 2->new String[]{"include/sky/sky.glsl"};
                default->new String[]{"lib/atmosphere/sunMoon.glsl"};
            };
            for(String sky:skies){
                String fileName="shaders/"+sky;
                String raw=new String(zip.getInputStream(zip.getEntry(fileName)).readAllBytes(),StandardCharsets.UTF_8);
                String result=ShaderVariants.patch(Path.of(fileName),raw);
                if(result.split("friendsSkyRealm",-1).length!=3 ||
                   !ShaderVariants.patch(Path.of(fileName),raw+"//changed").equals(raw+"//changed"))
                    throw new AssertionError(fileName);
            }
            if(!fog.contains("friendsSubmersion") || !fog.contains("friendsMorningMist") || fog.indexOf("friendsMist(")==fog.lastIndexOf("friendsMist(")
                || !ShaderVariants.patch(Path.of(finalPath),shader+"// changed").equals(shader+"// changed"))
                throw new AssertionError(finalPath);
            String path="shaders/"+List.of("lib/common.glsl","lib/config.glsl","settings.glsl","lib/common.glsl").get(i);
            String text=new String(zip.getInputStream(zip.getEntry(path)).readAllBytes(),StandardCharsets.UTF_8);
            String defaults=i==0?SeaShaderSource.patchClouds(text):ShaderVariants.patch(Path.of(path),text);
            if(i==2 && (!defaults.contains("\n#define GALAXY\n") || defaults.contains("  #define LIGHTNING_FLASH")))
                throw new AssertionError("Photon sky");
            if(i==2){
                try (var fs = java.nio.file.FileSystems.newFileSystem(Path.of(file))) {
                    Path folder = fs.getPath("/shaders/program");
                    Path vertex = folder.resolve("gbuffers_all_translucent.vsh");
                    Path fragment = folder.resolve("gbuffers_all_translucent.fsh");
                    String vs = ShaderVariants.patch(vertex, java.nio.file.Files.readString(vertex));
                    String fsSource = ShaderVariants.patch(fragment, java.nio.file.Files.readString(fragment));
                    if (!vs.contains("friendsMoveSea(position_scene") || !fsSource.contains("friendsPhotonNormal(position_scene"))
                        throw new AssertionError("Photon projected water mesh and lighting");
                    Path helper = fs.getPath("/shaders/include/misc/distant_water.glsl");
                    if (!ShaderVariants.patch(helper, java.nio.file.Files.readString(helper)).contains("friendsPhotonNormal(position_world-cameraPosition"))
                        throw new AssertionError("Photon distant lighting");
                    Path dhWater=folder.resolve("dh_water.fsh");
                    String waterSource=ShaderVariants.patch(dhWater,java.nio.file.Files.readString(dhWater));
                    if (!waterSource.contains("friendsDhSectionReady(") || !waterSource.contains("float back_depth_mc") || waterSource.contains("// Overdraw fade"))
                        throw new AssertionError("Photon DH water depth/ready mask");
                }
                for(String part:List.of("program/dh_terrain.fsh",
                    "include/fog/overworld/constants.glsl","include/fog/overworld/raymarched.glsl")){
                    String entry="shaders/"+part;
                    String input=new String(zip.getInputStream(zip.getEntry(entry)).readAllBytes(),StandardCharsets.UTF_8);
                    String patched=ShaderVariants.patch(Path.of(entry),input);
                    if(part.equals("program/dh_terrain.fsh")) {
                        if(!patched.contains("friendsDhSectionReady(") || patched.contains("dh_fade_end_distance")) throw new AssertionError("Photon terrain ready mask");
                        continue;
                    }
                    if(part.startsWith("program/") ?
                        !patched.contains("// Friends: native depth only") || patched.contains("dh_fade_end_distance")
                        || part.contains("water") && (!patched.contains("is_water == 1u && back_depth_mc < 1.0")
                            || patched.indexOf("float back_depth_mc =") != patched.lastIndexOf("float back_depth_mc =")) :
                        patched.contains("SEA_LEVEL") || !patched.contains("144.0") ||
                        (part.contains("raymarched") && !patched.contains("0.72 + 0.56 * noise")))
                        throw new AssertionError(entry);
                    if(!ShaderVariants.patch(Path.of(entry),input+"//custom").equals(input+"//custom"))
                        throw new AssertionError("custom "+entry);
                }
            }
            if(i==3){
                String bolt="shaders/lib/lighting/lightning.glsl";
                String lightning=new String(zip.getInputStream(zip.getEntry(bolt)).readAllBytes(),StandardCharsets.UTF_8);
                if(!ShaderVariants.patch(Path.of(bolt),lightning).contains("return lightning * 0.08;"))throw new AssertionError("Solas flash");
            }
            for(String option:List.of("T_VIBRANCE 1.20,T_SATURATION 1.15,TM_CONTRAST 1.10,TM_EXPOSURE 1.05",
                    "COLOR_SCHEME 6,AOSTEPS 3,REFLECTION_SLIDER 1,BLOOM_SAMPLES 2.0,CLOUD_VOL_STYLE 1",
                    "GRADE_CONTRAST   1.08,GRADE_TEAL_SAT_BOOST 0.30,GRADE_ORANGE_SAT_BOOST 0.20,RAIN_OPACITY 0.43,CLOUDS_CUMULUS_DENSITY 1.15,CLOUDS_CUMULUS_ALTITUDE 1200.0,CLOUDS_SCALE 3.0",
                    "NORMAL_STRENGTH 6.0,NORMAL_THRESHOLD 0.10,FLOODFILL_BRIGHTNESS 1.25,FLOODFILL_RADIUS 1.3,BLOOM_STRENGTH_OVERWORLD 0.75").get(i).split(","))
                if(!defaults.contains("#define "+option+" "))throw new AssertionError(file+" "+option);
            String source=new String(zip.getInputStream(zip.getEntry("shaders/shaders.properties")).readAllBytes(),StandardCharsets.ISO_8859_1);
            String edited=PackProfiles.select(source);
            if(!PackProfiles.select(source+" ").equals(source+" "))throw new AssertionError("Unpinned archive");
            Properties props=new Properties();
            props.load(new StringReader(edited));
            if (i == 0) {
                for (String key : List.of("uniform.float.inPaleGarden", "uniform.float.inSulfurCaves",
                        "uniform.float.inIceCaves", "variable.float.endFlashFactor0")) {
                    if (!"0.0".equals(props.getProperty(key))) throw new AssertionError(key);
                }
                Properties before = new Properties();
                before.load(new StringReader(source));
                for (String key : List.of("uniform.float.inSoulValley", "variable.float.endFlashFactor1",
                        "uniform.float.endFlashIntensityM")) {
                    if (!before.getProperty(key).equals(props.getProperty(key))) throw new AssertionError(key);
                }
            }
            Set<String> names=new TreeSet<>();
            for(String key:props.stringPropertyNames())if(key.startsWith("profile.")){
                names.add(key.substring(8));
                Set<String> seen=new HashSet<>();
                String data=props.getProperty(key);
                for(String option:data.split("\\s+")){
                    if(option.startsWith("profile.")&&!props.containsKey(option))throw new AssertionError(option);
                    String name=option.replaceFirst("^!","").split("[=:]")[0];
                    if(!seen.add(name))throw new AssertionError(name);
                }
                if(!data.contains("CLOUD")||!data.contains("WATER"))throw new AssertionError(data);
            }
            Set<String> expected=switch(i++){
                case 1->Set.of("shadowless_medium","high","Low_Testigo");
                case 2->Set.of("low","medium","High_StylistaLight");
                case 0->Set.of("LOW","MEDIUM","High_RainGlow");
                default->Set.of("LOW","MEDIUM","High_UltraFog");
            };
            if(!names.equals(expected))throw new AssertionError(file+names);
            String trial=List.of("High_RainGlow","Low_Testigo","High_StylistaLight","High_UltraFog").get(i-1);
            String flag=List.of("COLORED_LIGHTING=192","COLOR_SCHEME=7","DIRECTIONAL_LIGHTMAPS","LPV_CLOUDY_FOG").get(i-1);
            for(String name:names)if(Arrays.asList(props.getProperty("profile."+name).split(" ")).contains(flag)!=name.equals(trial))
                throw new AssertionError(name+" "+flag);
            Path ini=Path.of(file+".txt");
            Properties high=PackProfiles.fresh(ini);
            if(java.nio.file.Files.exists(ini)){
                if(!high.isEmpty())throw new AssertionError("Existing changes overwritten");
            }else{
                String option=List.of("SHADER_STYLE","COLOR_SCHEME","shadowMapResolution","VOXEL_VOLUME_SIZE").get(i-1);
                if(!List.of("4","6","2048","192").get(i-1).equals(high.getProperty(option)))throw new AssertionError(file+high);
                if(i==4 && !"true".equals(high.getProperty("REFRACTION")))throw new AssertionError("Solas parent");
                if(i!=2 && !List.of("192","","true","true").get(i-1).equals(high.getProperty(flag.split("=")[0])))
                    throw new AssertionError("Wrong default "+file);
            }
            System.out.println(file+" "+names);
        }
    }

    private static void checkStorm(ZipFile zip, String... names) throws Exception {
        for(String name:names) {
            String path="shaders/"+name;
            String raw=new String(zip.getInputStream(zip.getEntry(path)).readAllBytes(),StandardCharsets.UTF_8);
            String patched=ShaderVariants.patch(Path.of(path),raw);
            boolean declaration=patched.contains("uniform float friendsStormLight;");
            boolean used=patched.replace("uniform float friendsStormLight;","").contains("friendsStormLight");
            if(declaration==name.equals("src/hi_sky.glsl") || used==name.equals("lib/config.glsl")
                    || !ShaderVariants.patch(Path.of(path),raw+"//custom").equals(raw+"//custom"))
                throw new AssertionError(path);
        }
    }

    private static void checkSolstice(String file) throws Exception {
        try(var zip=new ZipFile(file)){
            checkStorm(zip,"lib/lighting.glsl","program/gbuffers_skybasic.fsh","lib/cloud_view.glsl");
            for (String name : List.of("gbuffers_water.vsh", "program/gbuffers_water.vsh", "program/dh_water.vsh",
                    "program/gbuffers_water.fsh", "program/dh_water.fsh", "lib/lighting.glsl", "lib/screen_shadow.glsl")) {
                String path = "shaders/" + name;
                String raw = new String(zip.getInputStream(zip.getEntry(path)).readAllBytes(), StandardCharsets.UTF_8);
                String result = ShaderVariants.patch(Path.of(path), raw);
                if (result.equals(raw) || !ShaderVariants.patch(Path.of(path), raw+"//custom").equals(raw+"//custom"))
                    throw new AssertionError(path);
                if (name.startsWith("program/")) {
                    if (!result.contains("varying vec3 friendsWaterSlope;")) throw new AssertionError(path);
                    if (name.endsWith(".vsh")) {
                        boolean dh = name.contains("dh_water");
                        if (dh != result.contains("#define FRIENDS_DISTANT") || result.contains("pos.xz += inland")
                                || !result.contains("nearMask *= coastalAnchor * iceWeight;") || !result.contains("mix(1.0/3.0,1.0,value)")
                                || !result.contains("float surfaceGain=nearMask*waterGain;")
                                || !result.contains("friendsMoveSea("+(dh?"worldPos":"wp")+".xyz, lmcoord.y)")
                                || result.indexOf("friendsWaterSlope = vec3(friendsSeaSurface.xy, 0.0);") > result.indexOf("gl_Position ="))
                            throw new AssertionError(path);
                    } else if (!result.contains("friendsWaterSlope.xy + waves.yz") || !result.contains("friendsWaterSlope.z * shelter"))
                        throw new AssertionError(path);
                }
                if (result.contains("fract(jitter)") || result.contains("gl_FragCoord.xy, vec2(0.06711056"))
                    throw new AssertionError(path);
            }
            // Solstice has no radial cutout of its own.
            for (String fileName : List.of("shaders/program/dh_water.fsh", "shaders/program/dh_terrain.fsh")) {
                String raw = new String(zip.getInputStream(zip.getEntry(fileName)).readAllBytes(), StandardCharsets.UTF_8);
                String result = ShaderVariants.patch(Path.of(fileName), raw);
                if (result.contains("dh_fade_") || result.contains("viewLength < minDist")
                        || fileName.contains("water") && !result.contains("nativePosition.z >= viewPosV.z")
                        || fileName.contains("terrain") && !result.contains("friendsDhSectionReady("))
                    throw new AssertionError(fileName);
            }
            if (!ShaderVariants.active("Solstice-v3.1.zip")) throw new AssertionError("Solstice overlay");
            String source=new String(zip.getInputStream(zip.getEntry("shaders/shaders.properties")).readAllBytes(),
                    StandardCharsets.ISO_8859_1);
            Properties original=new Properties();
            original.load(new StringReader(source));
            original.remove("profile.POTATO");
            original.remove("profile.ULTRA");
            Properties selected=new Properties();
            selected.load(new StringReader(PackProfiles.select(source)));
            if(!selected.equals(original))throw new AssertionError("Solstice preset contents");
            Path ini=Path.of(file+".txt");
            Properties defaults=PackProfiles.fresh(ini);
            if(java.nio.file.Files.exists(ini)){
                if(!defaults.isEmpty())throw new AssertionError("Existing Solstice settings");
            }else if(!"1024".equals(defaults.getProperty("shadowMapResolution"))
                    || !"96.0".equals(defaults.getProperty("shadowDistance"))){
                throw new AssertionError("Solstice Medium");
            }
        }
    }
}
