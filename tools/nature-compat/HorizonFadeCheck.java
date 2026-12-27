package friends.nature;

/** Mirror DH 3.3.3's overdraw and vanilla fade equations, not the shader-pack pass. */
public class HorizonFadeCheck {
    public static void main(String[] args) {
        double f=Math.tan(Math.toRadians(35));
        for (int chunks=2; chunks<=32; chunks++) {
            for (double aspect:new double[]{4./3,16./9,21./9,32./9}) {
                for (double movement:new double[]{.2,.6,1}) {
                    float clip=(float)(Math.max(1,chunks*16*.12*movement)/Math.sqrt(1+f*f*(aspect*aspect+1)));
                    float adjusted=HorizonPolicy.fadeClip(clip,chunks);
                    float start=(adjusted+16)*1.5f, end=(adjusted+16)*1.9f;
                    if(adjusted<clip || start+0.001f<(chunks-1)*16 || end<=start)throw new AssertionError();
                    if(chunks==10){
                        for(int y=73;y<=130;y++)for(int xz:new int[]{55,69,128})
                            if (Math.hypot(xz,y-104)>start)throw new AssertionError("Marker replaced by LOD");
                    }
                }
            }
        }
        if(HorizonPolicy.fadeClip(400,10)!=400)throw new AssertionError("High-altitude override");
        System.out.println("PASS: terrain markers, 2..32 chunks, four aspect ratios and three speeds");
    }
}
