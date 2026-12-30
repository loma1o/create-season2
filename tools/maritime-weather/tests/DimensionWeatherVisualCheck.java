import friends.maritime.DimensionWeatherVisual;
import java.nio.file.Path;
import java.util.Random;
import java.util.zip.ZipFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.FieldInsnNode;

public class DimensionWeatherVisualCheck {
    private static void check(boolean value,String name) {
        if(!value)throw new AssertionError(name);
    }

    private static MethodNode method(ZipFile jar,String type,String name) throws Exception {
        String path="net/antopfr/advancedweather/weather/effect/types/"+type.replace('.','/')+".class";
        ClassNode node=new ClassNode();
        new ClassReader(jar.getInputStream(jar.getEntry(path))).accept(node,0);
        return node.methods.stream().filter(m->m.name.equals(name)).findFirst().orElseThrow();
    }

    private static long constant(MethodNode m,Object value) {
        int count=0;
        for(AbstractInsnNode insn:m.instructions) {
            if(insn instanceof LdcInsnNode ldc && ldc.cst.equals(value))count++;
            if(insn instanceof IntInsnNode integer && value.equals(integer.operand))count++;
        }
        return count;
    }

    private static long invokes(MethodNode m,String owner,String name,String descriptor) {
        int count=0;
        for(AbstractInsnNode insn:m.instructions)
            if(insn instanceof MethodInsnNode call && call.owner.equals(owner)&&call.name.equals(name)&&call.desc.equals(descriptor))count++;
        return count;
    }

    private static void rain(ZipFile jar,String type,boolean lava) throws Exception {
        String prefix="net/antopfr/advancedweather/weather/effect/types/";
        String typePath=type.replace('.','/');
        MethodNode storms=method(jar,type,"onClientTick"),streaks=method(jar,type,"fallAsStreaks");
        check(invokes(storms,prefix+typePath,"fallAsStreaks",
            "(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/world/phys/Vec3;FZ)"+(lava?"I":"V"))==1,"native streak hook");
        check(constant(streaks,lava?18.0:20.0)==2,"radius constants");
        check(constant(streaks,lava?26.0:14.0)==1,"height constant");
        check(constant(streaks,lava?36.0f:30.0f)==1,"base attempt constant");
        check(lava||constant(streaks,10.0)==1,"void rain height spread");
        check(invokes(streaks,"java/lang/Math","round","(F)I")==1,"budget hook");
        check(invokes(streaks,"net/minecraft/client/multiplayer/ClientLevel","addParticle",
            "(Lnet/minecraft/core/particles/ParticleOptions;ZDDDDDD)V")==1,"emitter hook");
        if(lava)check(invokes(streaks,prefix+"lava_rain/LavaRainSky","below",
            "(Lnet/minecraft/world/level/Level;IDI)L"+prefix+"lava_rain/LavaRainSky$Opening;")==1,"native cavity check retained");
        else check(invokes(streaks,"net/minecraft/client/multiplayer/ClientLevel","getHeight",
            "(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I")==1,"native roof check retained");
    }

    private static void overlay(ZipFile jar,String type,String first,String second) throws Exception {
        MethodNode method=method(jar,type,"onClientTick");
        String label=null;
        int n=0;
        for(AbstractInsnNode insn:method.instructions) {
            if(insn instanceof LdcInsnNode ldc&&ldc.cst instanceof String text)label=text;
            if(insn instanceof MethodInsnNode call&&call.owner.equals("foundry/veil/api/client/render/shader/uniform/ShaderUniformAccess")
                &&call.name.equals("setFloat")&&call.desc.equals("(F)V")) {
                check((n++==0?first:second).equals(label),type+" uniform order");
            }
        }
        check(n==2,type+" uniform count");
    }

    private static double localDensity(boolean lava,double wind,double roof,boolean improved) {
        Random random=new Random(4129);
        double radius=lava?(improved?23:18):(improved?26:20);
        double source=lava?(improved?22:26):(improved?16:19);
        double count=lava?(improved?60:36):(improved?51:30);
        double reference=(lava?Math.min(roof-0.3,source):source)-1.6;
        double shift=improved?wind*DimensionWeatherVisual.compensationScale(wind,0,reference,lava):0;
        int inside=0,n=100_000;
        for(int i=0;i<n;i++) {
            double x=(random.nextDouble()*2-1)*radius-shift;
            double z=(random.nextDouble()*2-1)*radius;
            double velocity=(lava?0.6:0.7)+0.3*random.nextDouble();
            x+=wind*DimensionWeatherVisual.driftTicks(reference,velocity,lava?1.2:1.0);
            if(Math.abs(x)<8&&Math.abs(z)<8)inside++;
        }
        return count*inside/n;
    }

    public static void main(String[] args) throws Exception {
        try(var jar=new ZipFile(Path.of(args[0]).toFile())) {
            rain(jar,"lava_rain.LavaRainHandler",true);
            rain(jar,"void_rain.VoidRainHandler",false);
            check(constant(method(jar,"ash_particles.AshParticleHandler","onClientTick"),96)==1,"ash hook");
            MethodNode brim=method(jar,"brimstone_particles.BrimstoneParticleHandler","onClientTick");
            int fields=0;
            for(AbstractInsnNode insn:brim.instructions)
                if(insn instanceof FieldInsnNode f&&f.getOpcode()==Opcodes.GETFIELD&&f.name.equals("brimstoneCount")&&f.desc.equals("I"))fields++;
            check(fields==1,"brimstone count field hook");
            check(constant(method(jar,"void_storm.VoidStormHandler","spawnMotes"),28.0f)==1,"motes hook");
            MethodNode petals=method(jar,"chorus_petals.ChorusPetalHandler","onClientTick");
            check(constant(petals,10.0f)==1&&invokes(petals,"java/lang/Math","round","(F)I")==1,"petal peak hook");
            check(invokes(petals,"net/minecraft/client/multiplayer/ClientLevel","addParticle","(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V")==1,"petals are client particles");
            overlay(jar,"ash_particles.AshOverlay","AWTime","Intensity");
            overlay(jar,"brimstone_particles.BrimstoneOverlay","AWTime","Intensity");
            overlay(jar,"void_storm.VoidStormOverlay","Intensity","Surge");
            MethodNode mist=method(jar,"ground_fog.GroundFogParticle","tick");
            int baseAlpha=0;
            for(AbstractInsnNode insn:mist.instructions)
                if(insn instanceof FieldInsnNode f&&f.getOpcode()==Opcodes.GETFIELD&&f.name.equals("baseAlpha")&&f.desc.equals("F"))baseAlpha++;
            check(baseAlpha==1,"End ground fog alpha hook");
        }
        for(boolean lava:new boolean[]{true,false})for(double wind:new double[]{0,0.5,1.4,2.4})
            for(double roof:lava?new double[]{8,14,1000}:new double[]{1000}) {
                double old=localDensity(lava,wind,roof,false),updated=localDensity(lava,wind,roof,true);
                check(updated>=old*0.97,"local density "+lava+"/"+wind+"/"+roof+" "+old+" -> "+updated);
                System.out.printf("%s wind %.1f roof %.0f: %.3f -> %.3f nearby expected drops%n",lava?"lava":"void",wind,roof,old,updated);
            }
        check(DimensionWeatherVisual.budget(900,false,108)==108,"bounded lava storm");
        check(DimensionWeatherVisual.budget(75,true,96)==50,"reduced particle budget");
        check(DimensionWeatherVisual.brimstoneCount(48)==60&&DimensionWeatherVisual.ashCount(96)==120,"bounded ash and brimstone");
        check(DimensionWeatherVisual.overlay(1.0f)==0.55f&&DimensionWeatherVisual.voidOverlay(1.0f)==0.7f,"overlay strengths");
        check(Math.abs(DimensionWeatherVisual.endMistAlpha(0.35f,true)-0.42f)<1e-6f,"End mist alpha raised 20 percent");
        check(DimensionWeatherVisual.endMistAlpha(0.35f,false)==0.35f&&DimensionWeatherVisual.endMistAlpha(0.0f,true)==0.0f,"other dimensions and zero unchanged");
        check(DimensionWeatherVisual.endMistAlpha(0.8f,true)==0.85f&&DimensionWeatherVisual.endMistAlpha(0.9f,true)==0.9f,"bounded and preserves high custom values");
        check(DimensionWeatherVisual.compensationScale(100,0,22,true)*100<=36.00001,"offset cap");
        System.out.println("PASS: pinned hooks, density model, reduced and bounded budgets");
    }
}
