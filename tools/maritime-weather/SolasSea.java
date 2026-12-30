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

final class SolasSea {
    static final String PACK = "Solas Shader V3.9.zip";
    private static final Set<String> ready = ConcurrentHashMap.newKeySet();
    private static final Map<String,String> pinned = Map.of(
        "programs/gbuffers_water.glsl", "4b4d8f7b7d5da334dfc88c8236a2d9095520aa2e2e84cc0ffa027e7d4786ebbf",
        "programs/dh_water.glsl", "bd14e5142ca580ba26225031b1704de764252c9391b0935a79ccbff8029159a1"
    );
    static boolean active() { return ready.containsAll(pinned.keySet()); }
    private static boolean matches(String text,String expected) throws NoSuchAlgorithmException {
        return expected.equals(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
            .digest(text.replace("\r\n","\n").strip().getBytes(StandardCharsets.UTF_8))));
    }
    static String patch(Path path,String key,String original) throws IOException, NoSuchAlgorithmException {
        String expected=pinned.get(key);
        if(expected==null||!matches(original,expected))return null;
        for(var entry:pinned.entrySet()) {
            Path file=path.getParent().getParent().resolve(entry.getKey());
            if(!Files.isRegularFile(file)||!matches(Files.readString(file),entry.getValue())) { ready.clear(); return original; }
        }
        boolean dh=key.endsWith("/dh_water.glsl");
        String text=original.replace("\r\n","\n");
        int split=text.indexOf("#ifdef VSH");
        if(split<0)return original;
        String result=fragment(text.substring(0,split),dh)+vertex(text.substring(split),dh);
        ready.add(key);
        return result;
    }
    private static String header(boolean vertex) throws IOException {
        return "\n#if defined OVERWORLD && !defined GBUFFERS_WATER_COLORWHEEL\n#define FRIENDS_SOLAS\n#define "+
            (vertex?"VERTEX_SHADER":"FRAGMENT_SHADER")+"\n"+
            SeaShaderSource.resource("friends-sea-projected.glsl")+"\n#endif\n";
    }
    private static String vertex(String text,boolean dh) throws IOException {
        String body=dh?"friendsSeaBase=vec3(position.xz,0.0); friendsSeaSurface=vec4(0.0);": """
            friendsSeaBase=vec3(position.xz,0.0); friendsSeaSurface=vec4(0.0); friendsIceDamping=1.0;
            if(mat==10001) friendsMoveSea(position.xyz,lmCoord.y);
            if(abs((mat3(gbufferModelViewInverse)*normal).y)<0.9)friendsSeaBase.z=0.0;
            """;
        return text.replace("// Main //",header(true)+"\n// Main //")
            .replace("gl_Position = gl_ProjectionMatrix * gbufferModelView * position;", "\n#ifdef FRIENDS_SOLAS\n"+body+
                "\n#endif\ngl_Position = gl_ProjectionMatrix * gbufferModelView * position;");
    }
    private static String fragment(String text,boolean dh) throws IOException {
        String optics="""
            #ifdef FRIENDS_SOLAS
            vec3 friendsSolasNormal(vec3 pos,vec3 flatNormal,bool nearMesh) {
                vec2 p=nearMesh?friendsMaterialPoint(pos):friendsPlanePoint(pos);
                float footprint=max(0.02,max(length(dFdx(p)),length(dFdy(p))));
                float gain=friendsProjectedGain(p);
                vec2 slope=friendsProjectedHeight(p,max(1.0,footprint)).yz*gain;
                #if WATER_NORMALS > 0
                float detail=clamp(WATER_NORMAL_BUMP*2.0,0.0,1.8);
                slope+=(friendsFineRipple(p,max(1.0,footprint))*gain+friendsOpticalRipple(p,footprint,gain))*detail;
                #endif
                vec3 n=normalize(vec3(-slope.x,1.0,-slope.y));
                return normalize(mat3(gbufferModelView)*(flatNormal.y<0.0?-n:n));
            }
            vec3 friendsSolasReflection(vec3 n,vec3 ray) {
                vec3 worldRay=normalize(mat3(gbufferModelViewInverse)*ray);
                vec3 worldN=normalize(mat3(gbufferModelViewInverse)*n);
                vec3 reflected=normalize(reflect(worldRay,worldN));
                float d=reflected.y-0.025;
                float above=0.025+0.5*(d+sqrt(d*d+0.0016));
                reflected=normalize(reflected+vec3(0.0,above-reflected.y,0.0));
                return normalize(mat3(gbufferModelView)*normalize(reflected-worldRay));
            }
            #endif
            """;
        if(dh) {
            text=text.replace("uniform sampler2D texture, noisetex;","uniform sampler2D gtexture, noisetex;")
                .replace("mat4 gbufferProjectionInverse = dhProjectionInverse;", """
                    uniform mat4 gbufferProjectionInverse;
                    float friendsSolasNativeZ(vec3 pos) {
                        vec4 p=gbufferProjectionInverse*vec4(pos*2.0-1.0,1.0);
                        return -p.z/p.w;
                    }
                    #define gbufferProjectionInverse dhProjectionInverse
                    """)
                .replace("if (opaqueDepth < 1.0) {", "if (opaqueDepth < 1.0 && friendsSolasNativeZ(vec3(screenPos.xy,opaqueDepth)) < -ToNDC(screenPos).z) {");
            int start=text.indexOf("float dither = Bayer8(gl_FragCoord.xy);"),end=text.indexOf("//Volumetric Clouds Blending",start);
            if(start<0||end<0)throw new IOException("Solas DH boundary");
            text=text.substring(0,start)+text.substring(end);
            text=DhTerrainMaskSource.insert(text,"//Volumetric Clouds Blending","worldPos+cameraPosition");
        }
        String eligible=dh?"""
            bool friendsManaged=water>0.5&&friendsFlat.y>0.9&&abs(worldPos.y-friendsSeaFrame.y+0.11)<1.15;
            if(friendsManaged&&lightmap.y<0.9) {
                float range=max(abs(worldPos.x),abs(worldPos.z));
                if(range>=46.0)friendsManaged=false;
                else {
                    vec3 edge=friendsProjectedShoreData(worldPos.xz);
                    float exposed=mix(smoothstep(0.75,1.0,edge.r)*smoothstep(0.0,0.40,edge.b),1.0,smoothstep(32.0,46.0,range));
                    friendsManaged=exposed>=0.95;
                }
            }
            """:"bool friendsManaged=water>0.5&&friendsSeaBase.z>0.5&&abs(friendsFlat.y)>0.9;";
        String normal="""
            #ifdef FRIENDS_SOLAS
            vec3 friendsFlat=normalize(mat3(gbufferModelViewInverse)*normal);
            """+eligible+"\nif(friendsManaged)newNormal=friendsSolasNormal(worldPos,friendsFlat,"+(!dh)+");\n#endif\n";
        String anchor="//Water Normals";
        text=text.replace(dh?"//Program//":"// Main //",header(false)+optics+"\n"+(dh?"//Program//":"// Main //"))
            .replace(anchor,anchor+"\n"+normal)
            .replace("getWaterNormal(newNormal, worldPos, viewVector, viewDistance, fresnel, normal, binormal, tangent);", """
                #ifdef FRIENDS_SOLAS
                if(!friendsManaged)
                #endif
                getWaterNormal(newNormal, worldPos, viewVector, viewDistance, fresnel, normal, binormal, tangent);
                """)
            .replace("getReflection(albedo, viewPos, newNormal, fresnel, lightmap.y);", """
                vec3 friendsReflection=newNormal;
                #ifdef FRIENDS_SOLAS
                if(friendsManaged&&isEyeInWater!=1)friendsReflection=friendsSolasReflection(newNormal,nViewPos);
                #endif
                getReflection(albedo, viewPos, friendsReflection, fresnel, lightmap.y);
                """);
        return text;
    }
}
