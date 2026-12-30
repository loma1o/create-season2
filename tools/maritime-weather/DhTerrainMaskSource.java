package friends.maritime;

public final class DhTerrainMaskSource {
    private DhTerrainMaskSource() {}

    private static final String MASK="""
        uniform sampler2D friendsDhReadyMap;
        uniform float friendsDhReadyActive;
        bool friendsDhReadySection(vec3 sec) {
            vec3 center = floor(cameraPosition / 16.0);
            if (abs(sec.x-center.x)>32.0 || abs(sec.z-center.z)>32.0 || sec.y< -32.0 || sec.y>=96.0) return false;
            float y=sec.y+32.0;
            vec2 uv=(vec2(mod(sec.x,65.0),mod(sec.z,65.0)+65.0*floor(y/32.0))+0.5)/vec2(65.0,260.0);
            vec4 encoded=texture2D(friendsDhReadyMap,uv);
            float channel=mod(floor(y/8.0),4.0);
            float b=channel<0.5?encoded.r:channel<1.5?encoded.g:channel<2.5?encoded.b:encoded.a;
            return mod(floor(floor(b*255.0+0.5)/exp2(mod(y,8.0))),2.0)>0.5;
        }
        bool friendsDhSectionReady(vec3 worldPos) {
            if(friendsDhReadyActive<0.5)return false;
            vec3 section=floor(worldPos/16.0);
            if(!friendsDhReadySection(section))return false;
            vec3 edge=fract(worldPos/16.0);
            if(edge.x<0.0005 && !friendsDhReadySection(section-vec3(1,0,0)))return false;
            if(edge.y<0.0005 && !friendsDhReadySection(section-vec3(0,1,0)))return false;
            if(edge.z<0.0005 && !friendsDhReadySection(section-vec3(0,0,1)))return false;
            if(edge.x>0.9995 && !friendsDhReadySection(section+vec3(1,0,0)))return false;
            if(edge.y>0.9995 && !friendsDhReadySection(section+vec3(0,1,0)))return false;
            if(edge.z>0.9995 && !friendsDhReadySection(section+vec3(0,0,1)))return false;
            return true;
        }
        """;
    public static String insert(String source,String anchor,String absoluteWorldExpression) {
        int at=source.indexOf(anchor),main=source.lastIndexOf("void main",at);
        if(at<0 || main<0)return source;
        String code=MASK;
        if(source.contains("in vec3 scene_pos;"))code=code.replace("texture2D(","texture(");
        return source.substring(0,main)+code+"\n"+source.substring(main,at)
                +"\n    if (friendsDhSectionReady("+absoluteWorldExpression+")) discard;\n    "+source.substring(at);
    }
}
