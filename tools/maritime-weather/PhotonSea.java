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

final class PhotonSea {
    static final String PACK = "photon_v1.4.zip";
    private static final Set<String> ready = ConcurrentHashMap.newKeySet();
    private static final Map<String,String> pinned = Map.of(
        "program/gbuffers_all_translucent.vsh","a885964d5c9a71071b0e0e8a3be995a07b8de5bf23999205013e58bcedb01977",
        "program/gbuffers_all_translucent.fsh","97751405d481eb0e4b0275fe7dd535fd8e471999cf6f0ac25a44fa4e122ff6d4",
        "program/dh_water.vsh","0d9b11f0e709d19aba6e714da5adcf8aec370d9020c22ee49e7b7615491cdf68",
        "program/dh_water.fsh","7d1e19c8d95675e0af22a24f1a1ad1a313bf130c57d6f5a549651b4a818e3724",
        "include/misc/distant_water.glsl","713eb0f857fecbcaf92e999f9db9cbfeec000631cae96bc2e52c826a45381853"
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
            case "program/gbuffers_all_translucent.vsh" -> nearVertex(text);
            case "program/gbuffers_all_translucent.fsh" -> nearFragment(text);
            case "include/misc/distant_water.glsl" -> distantFragment(text);
            // Photon packs LOD water into a deferred gbuffer. Keep the native flat mesh.
            case "program/dh_water.vsh" -> text;
            case "program/dh_water.fsh" -> distantGbuffer(text);
            default -> text;
        };
        if(!result.equals(text)||key.equals("program/dh_water.vsh"))ready.add(key);
        return result;
    }

    private static String header(boolean vertex,boolean deferred) throws IOException {
        String shared=SeaShaderSource.resource("friends-sea-projected.glsl");
        if(deferred)shared=shared.replace("in vec4 friendsSeaSurface;","vec4 friendsSeaSurface;")
            .replace("in vec3 friendsSeaBase;","vec3 friendsSeaBase;")
            .replace("in float friendsIceDamping;","float friendsIceDamping;");
        String text="\n#define FRIENDS_PHOTON\n#define OVERWORLD\n#define "+(vertex?"VERTEX_SHADER":"FRAGMENT_SHADER")+"\n"+shared;
        if(!vertex)text+="""

            vec3 friendsPhotonNormal(vec3 rasterPosition,vec3 flatNormal,bool nearMesh) {
                vec2 p=nearMesh?friendsMaterialPoint(rasterPosition):friendsPlanePoint(rasterPosition);
                float detailFootprint=max(0.02,max(length(dFdx(p)),length(dFdy(p))));
                float gain=friendsProjectedGain(p);
                vec2 slope=friendsProjectedHeight(p,max(1.0,detailFootprint)).yz*gain;
                #ifdef WATER_WAVES
                slope+=(friendsFineRipple(p,max(1.0,detailFootprint))*gain+
                    friendsOpticalRipple(p,detailFootprint,gain))*WATER_WAVE_STRENGTH;
                #endif
                vec3 normal=normalize(vec3(-slope.x,1.0,-slope.y));
                return flatNormal.y<0.0?-normal:normal;
            }

            vec3 friendsPhotonReflectionNormal(vec3 normal,vec3 ray) {
                vec3 reflected=normalize(reflect(ray,normal));
                float d=reflected.y-0.025;
                float above=0.025+0.5*(d+sqrt(d*d+0.0016));
                reflected=normalize(reflected+vec3(0.0,above-reflected.y,0.0));
                return normalize(reflected-ray);
            }
            """;
        return text+"\n";
    }

    private static String nearHeader(String text,boolean vertex) throws IOException {
        return text.replace("#include \"/include/global.glsl\"", "#include \"/include/global.glsl\"\n"
            +"#if defined WORLD_OVERWORLD && defined PROGRAM_GBUFFERS_WATER\n"
            +header(vertex,false)+"#endif\n");
    }

    private static String nearVertex(String text) throws IOException {
        return nearHeader(text,true)
            .replace("position_scene = position_scene + cameraPosition;", """
                #ifdef FRIENDS_PHOTON
                friendsSeaBase=vec3(position_scene.xz,0.0);
                friendsSeaSurface=vec4(0.0);
                friendsIceDamping=1.0;
                bool friendsMoved=material_mask==MATERIAL_WATER&&friendsMoveSea(position_scene,light_levels.y);
                if(abs(tbn[2].y)<0.9)friendsSeaBase.z=0.0;
                #endif
                position_scene = position_scene + cameraPosition;""")
            .replace("position_scene = animate_vertex(", """
                #ifdef FRIENDS_PHOTON
                if(!friendsMoved)
                #endif
                position_scene = animate_vertex(""");
    }

    private static String nearFragment(String text) throws IOException {
        return nearHeader(text,false)
            .replace("#ifdef WATER_WAVES\n        if (true) {", """
                #ifdef FRIENDS_PHOTON
                if(friendsSeaBase.z>0.5&&abs(tbn[2].y)>0.9) {
                    normal=friendsPhotonNormal(position_scene,tbn[2],true);
                    normal_tangent=normal*tbn;
                }
                #endif
                #ifdef WATER_WAVES
                #ifdef FRIENDS_PHOTON
                else
                #endif
                {""")
            .replace("mat3 new_tbn = get_tbn_matrix(normal);", """
                vec3 friendsReflection=normal;
                #ifdef FRIENDS_PHOTON
                if(is_water&&friendsSeaBase.z>0.5&&isEyeInWater!=1)
                    friendsReflection=friendsPhotonReflectionNormal(normal,direction_world);
                #endif
                mat3 new_tbn = get_tbn_matrix(friendsReflection);""")
            .replace("world_pos,\n            normal,\n            tbn[2],", "world_pos,\n            friendsReflection,\n            tbn[2],");
    }


    private static String distantGbuffer(String text) {
        int start=text.indexOf("// Overdraw fade"),end=text.indexOf("// Encode gbuffer data",start);
        int depthStart=text.indexOf("// Prevent water behind terrain"),depthEnd=text.indexOf("vec3 world_pos",depthStart);
        if(start<0||end<0||depthStart<0||depthEnd<0)return text;
        String depthCheck=text.substring(depthStart,depthEnd);
        String depthRead="float back_depth_mc = texelFetch(depthtex0, ivec2(gl_FragCoord.xy), 0).x;";
        text=text.substring(0,depthStart)+text.substring(depthEnd);
        text=text.replace(depthRead,"");
        return text.substring(0,start)+depthRead+"\n    "+depthCheck+text.substring(end);
    }
    private static String distantFragment(String text) throws IOException {
        return text.replace("#include \"/include/surface/water_normal.glsl\"",
                "#include \"/include/surface/water_normal.glsl\"\n#ifdef WORLD_OVERWORLD\n"+header(false,true)+"#endif\n")
            .replace("#ifdef WATER_WAVES\n    if (flat_normal.y > eps) {", """
                #ifdef FRIENDS_PHOTON
                vec3 friendsScene=water_surface_pos-cameraPosition;
                bool friendsManaged=flat_normal.y>0.9&&abs(friendsScene.y-friendsSeaFrame.y+0.11)<1.15;
                if(light_levels.y<0.9) {
                    float range=max(abs(friendsScene.x),abs(friendsScene.z));
                    if(range>=46.0)friendsManaged=false;
                    else {
                        vec3 edge=friendsProjectedShoreData(friendsScene.xz);
                        float exposed=mix(smoothstep(0.75,1.0,edge.r)*smoothstep(0.0,0.40,edge.b),1.0,smoothstep(32.0,46.0,range));
                        friendsManaged=friendsManaged&&exposed>=0.95;
                    }
                }
                if(friendsManaged) {
                    friendsSeaBase=vec3(friendsScene.xz,1.0);
                    normal=friendsPhotonNormal(position_world-cameraPosition,flat_normal,false);
                }
                #endif
                #ifdef WATER_WAVES
                #ifdef FRIENDS_PHOTON
                else
                #endif
                if (flat_normal.y > eps) {""")
            .replace("mat3 new_tbn = get_tbn_matrix(normal);", """
                vec3 friendsReflection=normal;
                #ifdef FRIENDS_PHOTON
                if(friendsManaged&&isEyeInWater!=1)
                    friendsReflection=friendsPhotonReflectionNormal(normal,direction_world);
                #endif
                mat3 new_tbn = get_tbn_matrix(friendsReflection);""")
            .replace("position_world,\n               normal,\n               flat_normal,", "position_world,\n               friendsReflection,\n               flat_normal,");
    }
}
