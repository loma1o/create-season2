package friends.maritime;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

final class MakeupSea {
    static final String PACK = "MakeUp-UltraFast-9.6b.zip";
    private static final Set<String> ready = ConcurrentHashMap.newKeySet();
    private static final Map<String,String> pinned = Map.ofEntries(
        Map.entry("world0/gbuffers_water.vsh","905e3c821d0bdbe7e323cc6d1ee93e19df5c71746898ea9593b57164f77f4e55"),
        Map.entry("world0/dh_water.vsh","5f88c5a8dfda31ca95a315d4c98fd2e2de001a665fcf95f5783c1996c47c7306"),
        Map.entry("world0/gbuffers_water.fsh","6fcdb4c6540ef2c3a03e20ce4be0f92de0ed01e18b23497433bb7194159c9240"),
        Map.entry("world0/dh_water.fsh","ea212102baab41955359261e4b82a3817a0ee5797ba4cc9da3c8c631aec3d62c"),
        Map.entry("common/water_blocks_fragment.glsl","8855726eaf7719a54d80d7149eee38f83b830c04974e60688c9cd7dac82484f4"),
        Map.entry("common/solid_dh_water_fragment.glsl","2a16365e8d080dc2a80aa15792729710db3075ca8448a161656138ddd27a7f25"),
        Map.entry("common/solid_dh_water_vertex.glsl","793f58b6637b5b2c094e311b29ad1148f299d2f9f3069cd179a613fde4cdfe57"),
        Map.entry("src/position_vertex_water.glsl","def2ef5e6943a7719f2d24e0f5d94e2378a62633378f288db27dde3e5a209eb4"),
        Map.entry("src/position_vertex_dh.glsl","1df8327a2b4184a05e55e67691fd32e26a49e4a6c1b7895e1d446a079c9b18b3"),
        Map.entry("lib/water.glsl","5eb5ce3095ad3ef4db0b501af7818de64ae7cf782a0dd6641817308321e7ee8d"),
        Map.entry("lib/water_dh.glsl","7e689bc3691c8c505b3ddeb828bb1edfff0950b0a6bf971d5ebd133bb3705a9d")
    );

    static boolean active() { return ready.containsAll(pinned.keySet()); }

    static String patch(String key,String original) throws IOException, NoSuchAlgorithmException {
        String expected=pinned.get(key);
        if(expected==null)return null;
        String text=original.replace("\r\n","\n");
        String digest=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.strip().getBytes(StandardCharsets.UTF_8)));
        if(!expected.equals(digest))return null;
        String result=switch(key) {
            case "world0/gbuffers_water.vsh","world0/dh_water.vsh" -> entry(text,true);
            case "world0/gbuffers_water.fsh","world0/dh_water.fsh" -> entry(text,false);
            case "src/position_vertex_water.glsl" -> nearVertex(text);
            case "src/position_vertex_dh.glsl" -> distantVertex(text);
            case "common/solid_dh_water_vertex.glsl" -> text.replace("vec4 viewSpacePos4D = gl_ModelViewMatrix * gl_Vertex;", """
                vec4 viewSpacePos4D = gl_ModelViewMatrix * gl_Vertex;
                #ifdef FRIENDS_MAKEUP
                if(dhMaterialId == DH_BLOCK_WATER)viewSpacePos4D=gbufferModelView*position;
                #endif
                """);
            case "common/water_blocks_fragment.glsl" -> material(text,false);
            case "common/solid_dh_water_fragment.glsl" -> material(text,true);
            case "lib/water.glsl" -> text.replace("return vec4(texture2D(gaux1, pos.xy).rgb, border);", """
                #ifdef FRIENDS_MAKEUP
                if(friendsSeaBase.z>0.5&&isEyeInWater!=1&&border>0.0
                    &&friendsMakeupBelowPlane(pos.xy,texture2D(depthtex1,pos.xy).r,gbufferProjectionInverse,gbufferModelViewInverse)) {
                    border=0.0;infinite=1.0;
                }
                #endif
                return vec4(texture2D(gaux1, pos.xy).rgb, border);
                """);
            case "lib/water_dh.glsl" -> text.replace("return final_reflex;", """
                #ifdef FRIENDS_MAKEUP
                if(friendsSeaBase.z>0.5&&isEyeInWater!=1&&border>0.0
                    &&friendsMakeupBelowPlane(pos.xy,texture2D(dhDepthTex1,pos.xy).r,dhProjectionInverse,gbufferModelViewInverse))
                    final_reflex=vec4(infinite_color,border);
                #endif
                return final_reflex;
                """);
            default -> text;
        };
        if(!result.equals(text))ready.add(key);
        return result;
    }

    private static String entry(String text,boolean vertex) throws IOException {
        String header="\n#define FRIENDS_MAKEUP\n#define OVERWORLD\n#define "+(vertex?"VERTEX_SHADER":"FRAGMENT_SHADER")+"\n";
        header+=SeaShaderSource.resource("friends-sea-projected.glsl");
        if(!vertex)header+="\n"+SeaShaderSource.resource("friends-makeup-water.glsl");
        return text.replace("#version 120","#version 130").replace("#include ",header+"\n#include ");
    }
    private static String nearVertex(String text) {
        return text.replace("worldposition = position +", """
            #ifdef FRIENDS_MAKEUP
            friendsSeaSurface=vec4(0.0);friendsSeaBase=vec3(position.xz,0.0);friendsIceDamping=1.0;
            if(mc_Entity.x == ENTITY_WATER && friendsMoveSea(position.xyz,lmcoord.y)) {
                viewSpacePos4D=gbufferModelView*position;
                fragposition=viewSpacePos4D.xyz;
            }
            if(gl_Normal.y<0.9)friendsSeaBase.z=0.0;
            #endif
            worldposition = position +""")
            .replace("gl_Position = gl_ModelViewProjectionMatrix * gl_Vertex;", """
                #ifdef FRIENDS_MAKEUP
                gl_Position=gl_ProjectionMatrix*viewSpacePos4D;
                #else
                gl_Position = gl_ModelViewProjectionMatrix * gl_Vertex;
                #endif""");
    }
    private static String distantVertex(String text) {
        return text.replace("if(dhMaterialId == DH_BLOCK_WATER) {", """
            #ifdef FRIENDS_MAKEUP
            friendsSeaSurface=vec4(0.0);friendsSeaBase=vec3(position.xz,0.0);
            #endif
            if(dhMaterialId == DH_BLOCK_WATER) {""")
            .replace("position.y -= 0.125;", """
                position.y -= 0.125;
                #ifdef FRIENDS_MAKEUP
                friendsMoveSea(position.xyz,lmcoord.y);
                if(gl_Normal.y<0.9)friendsSeaBase.z=0.0;
                #endif""");
    }
    private static String material(String text,boolean dh) {
        if(dh) {
            text=text.replace("uniform vec3 cameraPosition;", """
                uniform vec3 cameraPosition;
                #ifdef FRIENDS_MAKEUP
                uniform mat4 gbufferModelView,gbufferModelViewInverse,dhProjectionInverse;
                #endif""");
            int start=text.indexOf("// Avoid render unnecessary DH"),end=text.indexOf("float d = texture2DLod(",start);
            text=text.substring(0,start)+text.substring(end)
                .replace("linearDepth < 0.9999 || visibleDistance < dhNearPlane + inf","linearDepth < 0.9999");
        } else {
            text=text.replace("#if defined CLOUD_REFLECTION && (V_CLOUDS != 0 && !defined UNKNOWN_DIM) && !defined NETHER\n    uniform mat4 gbufferModelViewInverse;",
                "#if defined FRIENDS_MAKEUP || (defined CLOUD_REFLECTION && (V_CLOUDS != 0 && !defined UNKNOWN_DIM) && !defined NETHER)\n    uniform mat4 gbufferModelViewInverse;")
                .replace("#if defined THE_END || (SHADOW_LOCK > 0 && defined SHADOW_CASTING && !defined NETHER)\n    uniform mat4 gbufferModelView;",
                "#if defined FRIENDS_MAKEUP || defined THE_END || (SHADOW_LOCK > 0 && defined SHADOW_CASTING && !defined NETHER)\n    uniform mat4 gbufferModelView;");
        }
        int first=text.indexOf("#ifdef VANILLA_WATER",text.indexOf("void main()"));
        int end=text.indexOf("float normalDotEye = dot(surfaceNormal, normalize(fragposition));",first);
        if(first<0||end<0)return text;
        String original=text.substring(first,end);
        String fallback=original.replace("vec3 waterNormalBase =","waterNormalBase =").replace("vec3 surfaceNormal;","");
        String position=dh?"position.xyz":"worldposition.xyz-cameraPosition";
        String water=dh?"abs(blockType-float(DH_BLOCK_WATER))<0.5":"blockType>2.5";
        String managed="""
            #ifdef FRIENDS_MAKEUP
            vec2 friendsPoint;float friendsFootprint;
            vec4 friendsShape=friendsMakeupSurface(%s,friendsPoint,friendsFootprint);
            bool friendsManaged=(%s)&&friendsShape.w>0.5;
            vec3 waterNormalBase,surfaceNormal,friendsMacroNormal;
            if(friendsManaged) {
                vec2 detail=vec2(0.0);
                #ifndef VANILLA_WATER
                detail=friendsMakeupRipple(noisetex,friendsPoint+cameraPosition.xz,
                    friendsSeaFrame.y+cameraPosition.y-0.11,friendsFootprint,length(friendsSeaBase.xy),
                    frameTimeCounter*0.025,WATER_TURBULENCE*(1.0-0.6*rainStrength*visibleSky),friendsShape.z);
                #endif
                waterNormalBase=vec3(detail,1.0);
                friendsMacroNormal=normalize(mat3(gbufferModelView)*vec3(-friendsShape.x,1.0,-friendsShape.y));
                surfaceNormal=normalize(mat3(gbufferModelView)*vec3(-friendsShape.x-detail.x,1.0,-friendsShape.y-detail.y));
                if(dot(friendsMacroNormal,fragposition)>0.0)friendsMacroNormal=-friendsMacroNormal;
                if(dot(surfaceNormal,fragposition)>0.0)surfaceNormal=-surfaceNormal;
            } else {
                %s
                friendsMacroNormal=surfaceNormal;
            }
            float normalDotEye=dot(friendsMacroNormal,normalize(fragposition));
            #else
            %s
            float normalDotEye = dot(surfaceNormal, normalize(fragposition));
            #endif
            """.formatted(position,water,fallback,original);
        text=text.substring(0,first)+managed+text.substring(end+"float normalDotEye = dot(surfaceNormal, normalize(fragposition));".length());
        text=text.replace("vec3 normalizedReflectWaterVector = normalize(reflectWaterVector);", """
            vec3 normalizedReflectWaterVector = normalize(reflectWaterVector);
            #ifdef FRIENDS_MAKEUP
            if(friendsManaged&&isEyeInWater!=1) {
                normalizedReflectWaterVector=friendsMakeupSafeRay(normalizedReflectWaterVector,upVector);
                reflectWaterVector=normalizedReflectWaterVector*length(fragposition);
            }
            #endif""");
        if(!dh)text=text.replace("if(draw_umbral > dither) {", """
            #ifdef FRIENDS_MAKEUP
            if(draw_umbral>dither&&!friendsManaged) {
            #else
            if(draw_umbral > dither) {
            #endif""");
        return text;
    }
}
