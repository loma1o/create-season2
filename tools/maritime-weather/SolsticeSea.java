package friends.maritime;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

final class SolsticeSea {
    static final String PACK = "Solstice-v3.1.zip";
    private static final Set<String> ready = ConcurrentHashMap.newKeySet();
    private static final Map<String,String> pinned = Map.of(
        "gbuffers_water.vsh","d651a09cd013063473b414dfa601052463d668326f825869d5e4a2477cbffb4f",
        "gbuffers_water.fsh","be5668510f294e854a030c2590b536cbfb2082a706f9960ab1c55e3f0b9c9d3d",
        "program/gbuffers_water.vsh","1567b153bbd430ce3651627e818caf64dc139c534b26565fe804005b90f52d2e",
        "program/gbuffers_water.fsh","7a2416232a42682bbaad042cfaac90af52355c93008c6d91bb22903f91eeb3f3",
        "program/dh_water.vsh","63b707ed8301fc1e372d53b5578ce578e7728624947946e42f7c447444f50399",
        "program/dh_water.fsh","ffdd79d8236b11d480d5182e10171e1e610925fea799f7fa1b8222d9dac549c5"
    );
    static boolean active() { return ready.containsAll(pinned.keySet()); }
    private static boolean matches(String text,String expected) throws NoSuchAlgorithmException {
        return expected.equals(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
            .digest(text.replace("\r\n","\n").strip().getBytes(StandardCharsets.UTF_8))));
    }
    static String patch(Path path,String key,String original) throws IOException, NoSuchAlgorithmException {
        String expected=pinned.get(key);
        if(expected==null||!matches(original,expected))return null;
        Path root=path;
        for(int i=0;i<key.split("/").length;i++)root=root.getParent();
        for(var entry:pinned.entrySet()) {
            Path file=root.resolve(entry.getKey());
            if(!Files.isRegularFile(file)||!matches(Files.readString(file),entry.getValue())) { ready.clear(); return original; }
        }
        String text=original.replace("\r\n","\n");
        String result=switch(key) {
            case "gbuffers_water.vsh","gbuffers_water.fsh" -> text.replace("#version 120","#version 150 compatibility");
            case "program/gbuffers_water.vsh" -> nearVertex(text);
            case "program/gbuffers_water.fsh" -> nearFragment(text);
            case "program/dh_water.vsh" -> text;
            case "program/dh_water.fsh" -> distantFragment(text);
            default -> text;
        };
        ready.add(key);
        return result;
    }
    private static String header(boolean vertex,boolean dh) throws IOException {
        String shared=SeaShaderSource.resource("friends-sea-projected.glsl");
        if(dh)shared=shared.replace("in vec4 friendsSeaSurface;","vec4 friendsSeaSurface;")
            .replace("in vec3 friendsSeaBase;","vec3 friendsSeaBase;")
            .replace("in float friendsIceDamping;","float friendsIceDamping;");
        String text="\n#if !defined WORLD_NETHER && !defined WORLD_END\n#define FRIENDS_SOLSTICE\n#define OVERWORLD\n#define "+
            (vertex?"VERTEX_SHADER":"FRAGMENT_SHADER")+"\n"+shared;
        if(!vertex)text+="""

            vec3 friendsSolsticeNormal(vec3 pos,bool nearMesh,out float variance) {
                vec2 p=nearMesh?friendsMaterialPoint(pos):friendsPlanePoint(pos);
                float footprint=max(0.02,max(length(dFdx(p)),length(dFdy(p))));
                float gain=friendsProjectedGain(p);
                vec2 slope=friendsProjectedHeight(p,max(1.0,footprint)).yz*gain;
                variance=0.0;
                #ifdef WATER_WAVES
                slope+=(friendsFineRipple(p,max(1.0,footprint))*gain+friendsOpticalRipple(p,footprint,gain))*WAVE_STRENGTH;
                variance=solsticeWaterWaveVariance(gain)*smoothstep(0.08,1.0,footprint);
                #endif
                return normalize(vec3(-slope.x,1.0,-slope.y));
            }
            vec3 friendsSolsticeReflectionRay(vec3 incident,vec3 n) {
                vec3 ray=normalize(reflect(incident,n));
                float d=ray.y-0.025;
                float above=0.025+0.5*(d+sqrt(d*d+0.0016));
                return normalize(ray+vec3(0.0,above-ray.y,0.0));
            }
            """;
        return text+"\n#undef OVERWORLD\n#undef "+(vertex?"VERTEX_SHADER":"FRAGMENT_SHADER")+"\n#endif\n";
    }
    private static String nearVertex(String text) throws IOException {
        return text.replace("void main() {",header(true,false)+"\n#ifdef FRIENDS_SOLSTICE\nuniform mat4 gbufferModelView;\n#endif\nvoid main() {")
            .replace("worldPos = wp.xyz + cameraPosition;", """
                #ifdef FRIENDS_SOLSTICE
                friendsSeaBase=vec3(wp.xz,0.0); friendsSeaSurface=vec4(0.0); friendsIceDamping=1.0;
                if(isWater>0.5&&friendsMoveSea(wp.xyz,lmcoord.y))vp=gbufferModelView*wp;
                if(abs((mat3(gbufferModelViewInverse)*viewNormal).y)<0.9)friendsSeaBase.z=0.0;
                #endif
                worldPos = wp.xyz + cameraPosition;
                """);
    }
    private static String nearFragment(String text) throws IOException {
        return text.replace("#ifdef WATER_WAVES\nvec2 hash22",header(false,false)+"\n#ifdef WATER_WAVES\nvec2 hash22")
            .replace("gl_FragData[2] = vec4(0.0);", """
                gl_FragData[2] = vec4(0.0);
                #ifdef FRIENDS_SOLSTICE
                bool friendsManaged=isWater>0.5&&friendsSeaBase.z>0.5&&abs((mat3(gbufferModelViewInverse)*viewNormal).y)>0.9;
                #endif
                """)
            .replace("float waveVariance = 0.0;", """
                float waveVariance = 0.0;
                #ifdef FRIENDS_SOLSTICE
                if(friendsManaged) {
                    vec3 wave=normalize(mat3(gbufferModelView)*friendsSolsticeNormal(worldPos-cameraPosition,true,undersideVariance));
                    undersideNormal=normalize(mix(undersideNormal,undersideUp<0.0?-wave:wave,horizontalWeight));
                    undersideVariance*=horizontalWeight;
                    waveVariance=undersideVariance;
                }
                #endif
                """)
            .replace("float undersideShelter = 0.35", """
                #ifdef FRIENDS_SOLSTICE
                if(!friendsManaged)
                #endif
                {
                float undersideShelter = 0.35""")
            .replace("* solsticeWaterWaveVariance(undersideShelter * (1.0 + rainStrength * 0.6));", "* solsticeWaterWaveVariance(undersideShelter * (1.0 + rainStrength * 0.6));\n}\n")
            .replace("float waveWeight = horizontalWeight;", """
                float waveWeight = horizontalWeight;
                #ifdef FRIENDS_SOLSTICE
                if(friendsManaged) {
                    vec3 wave=friendsSolsticeNormal(worldPos-cameraPosition,true,unresolvedVariance);
                    nWorld=normalize(mix(nWorld,wave,waveWeight));
                    unresolvedVariance*=waveWeight;
                }
                #endif
                """)
            .replace("float shelter = 0.35 + 0.65 * smoothstep(0.4, 0.95, lmcoord.y);", """
                #ifdef FRIENDS_SOLSTICE
                if(!friendsManaged)
                #endif
                {
                float shelter = 0.35 + 0.65 * smoothstep(0.4, 0.95, lmcoord.y);""")
            .replace("unresolvedVariance *= waveWeight;", "unresolvedVariance *= waveWeight;\n}\n")
            .replace("vec3 reflection = solsticeWaterReflectionRadiance(viewPos, nView,", """
                #ifdef FRIENDS_SOLSTICE
                if(friendsManaged)reflectedWorld=friendsSolsticeReflectionRay(mat3(gbufferModelViewInverse)*-viewDir,mat3(gbufferModelViewInverse)*nView);
                #endif
                vec3 reflection = solsticeWaterReflectionRadiance(viewPos, nView,""");
    }
    private static String distantFragment(String text) throws IOException {
        text=text.replace("void main() {",header(false,true)+"\nvoid main() {")
            .replace("float nativeDepth = texture2D(depthtex1, screenUV).r;", """
                #ifdef FRIENDS_SOLSTICE
                bool friendsManaged=isWater>0.5&&worldNormalV.y>0.9&&abs(worldPosV.y-friendsSeaFrame.y+0.11)<1.15;
                if(friendsManaged&&lmcoord.y<0.9) {
                    float range=max(abs(worldPosV.x),abs(worldPosV.z));
                    if(range>=46.0)friendsManaged=false;
                    else {
                        vec3 edge=friendsProjectedShoreData(worldPosV.xz);
                        float exposed=mix(smoothstep(0.75,1.0,edge.r)*smoothstep(0.0,0.40,edge.b),1.0,smoothstep(32.0,46.0,range));
                        friendsManaged=exposed>=0.95;
                    }
                }
                #endif
                float nativeDepth = texture2D(depthtex1, screenUV).r;
                """)
            .replace("color = solsticeWaterUndersideRadiance(viewPosV, normalView, normalView, 0.0, 0.0, background,", """
                vec3 undersideNormal=normalView;
                float waveVariance=0.0;
                #ifdef FRIENDS_SOLSTICE
                if(friendsManaged) {
                    undersideNormal=normalize(mat3(gbufferModelView)*friendsSolsticeNormal(worldPosV,false,waveVariance));
                    if(dot(undersideNormal,viewPosV)>0.0)undersideNormal=-undersideNormal;
                }
                #endif
                color = solsticeWaterUndersideRadiance(viewPosV, normalView, undersideNormal, waveVariance, waveVariance, background,
                """)
            .replace("float unresolvedVariance = 0.0;", """
                float unresolvedVariance = 0.0;
                #ifdef FRIENDS_SOLSTICE
                if(friendsManaged)normal=normalize(mix(normal,friendsSolsticeNormal(worldPosV,false,unresolvedVariance),horizontalWeight));
                #endif
                """)
            .replace("vec3 waves = solsticeWaterWaves(absolutePosition.xz, frameTimeCounter, unresolvedVariance);", """
                #ifdef FRIENDS_SOLSTICE
                if(!friendsManaged)
                #endif
                {
                vec3 waves = solsticeWaterWaves(absolutePosition.xz, frameTimeCounter, unresolvedVariance);""")
            .replace("unresolvedVariance *= slopeScale * slopeScale * waveWeight;", "unresolvedVariance *= slopeScale * slopeScale * waveWeight;\n}\n")
            .replace("vec3 reflectionDirection = solsticeWaterReflection(viewDirection, normal);", """
                vec3 reflectionDirection = solsticeWaterReflection(viewDirection, normal);
                #ifdef FRIENDS_SOLSTICE
                if(friendsManaged)reflectionDirection=friendsSolsticeReflectionRay(viewDirection,normal);
                #endif
                """);
        return DhTerrainMaskSource.insert(text,"vec2 screenUV = gl_FragCoord.xy / vec2(viewWidth, viewHeight);","worldPosV+cameraPosition");
    }
}
