public class SnowMaskCheck {
    static float fract(float x) { return x-(float)Math.floor(x); }
    static float hash(float x,float y,float z) {
        x=fract(x*.1031f); y=fract(y*.1031f); z=fract(z*.1031f);
        float dot=x*(z+31.32f)+y*(y+31.32f)+z*(x+31.32f);
        x+=dot; y+=dot; z+=dot;
        return fract((x+y)*z);
    }
    public static void main(String[] args) throws Exception {
        for (String name : new String[]{"friends-ground.glsl", "assets/advancedweather/pinwheel/shader_injection/frozen_ground_sodium_fragment.glsl", "assets/advancedweather/pinwheel/shader_injection/frozen_ground_vanilla_fragment.glsl"}) {
            String shader;
            try (var stream = SnowMaskCheck.class.getResourceAsStream("/"+name)) {
                shader = new String(stream.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);
            }
            if (!shader.contains("return amount > 0.0 ? step(grain, amount) : 0.0;")) throw new AssertionError("Missing zero guard: "+name);
            if (shader.contains("step(awFrostHash(") || shader.contains("step(awGrain, awCover)")) throw new AssertionError("Unguarded mask: "+name);
            if (shader.split("friendsCoverMask\\(",-1).length-1 != 14) throw new AssertionError("Incomplete mask patch: "+name);
        }
        System.out.println("PASS: all 13 coverage masks guarded in all 3 shipped snow shaders; offline float32 reproduction follows");
        int zero=0,total=0; String first="";
        for(int x=1024;x<1040;x++) for(int y=1024;y<1280;y++) {
            float grain=hash(x+37,y+37,1600+37);
            if(grain==0) { zero++; if(first.isEmpty()) first=x+","+y+",1600"; }
            total++;
        }
        System.out.println("float32 wall sample: zero hashes="+zero+" / "+total+" texels; first="+first);
        System.out.println("GLSL step(0,0)=1: zero coverage can still produce fully white grains.");
        if(zero==0) throw new AssertionError("No reproduction");
    }
}
