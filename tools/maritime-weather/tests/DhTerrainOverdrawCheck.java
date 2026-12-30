import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.ZipFile;
import friends.maritime.ShaderVariants;

public class DhTerrainOverdrawCheck {
    public static void main(String[] args) throws Exception {
        if(args.length!=5)throw new IllegalArgumentException("Expected 5 shader ZIPs");
        Map<String,String> terrain=Map.of(
                "ComplementaryReimagined_r5.10.zip","shaders/program/dh_terrain.glsl",
                "MakeUp-UltraFast-9.6b.zip","shaders/common/solid_dh_blocks_fragment.glsl",
                "photon_v1.4.zip","shaders/program/dh_terrain.fsh",
                "Solas Shader V3.9.zip","shaders/programs/dh_terrain.glsl",
                "Solstice-v3.1.zip","shaders/program/dh_terrain.fsh");
        for(String arg:args)try(var zip=new ZipFile(arg)){
            String pack=Path.of(arg).getFileName().toString();
            String path=terrain.get(pack);
            String raw=new String(zip.getInputStream(zip.getEntry(path)).readAllBytes(),StandardCharsets.UTF_8);
            String patched=ShaderVariants.patch(Path.of(path),raw);
            if(!patched.contains("friendsDhReadyMap")||!patched.contains("if (friendsDhSectionReady(")
                    || patched.contains("visibleDistance < dhNearPlane")||patched.contains("if (viewLength < minDist)")
                    || patched.contains("dh_fade_end_distance")||patched.contains("smoothstep(far * 0.4, far * 0.6, lengthCylinder)"))
                throw new AssertionError(pack);
            if(!ShaderVariants.patch(Path.of(path),raw+"//custom").equals(raw+"//custom"))
                throw new AssertionError("unrecognized terrain source changed: "+pack);
        }
        System.out.println("PASS: all five DH opaque programs use section readiness, no radial cutoff, unrecognized sources untouched");
    }
}
