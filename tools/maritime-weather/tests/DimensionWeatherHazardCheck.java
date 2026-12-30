import friends.maritime.DimensionWeatherHazard;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.function.IntPredicate;

public class DimensionWeatherHazardCheck {
    private static final String TARGET = "net/antopfr/advancedweather/weather/effect/types/lava_rain/LavaRainBurn";
    private static final String MIXIN = "friends/maritime/mixin/DimensionWeatherHazardMixin";

    private static MethodNode method(String owner,String name) throws Exception {
        var node = new ClassNode();
        try(var bytes = ClassLoader.getSystemResourceAsStream(owner+".class")) {
            if(bytes==null)throw new AssertionError(owner);
            new ClassReader(bytes).accept(node,0);
        }
        return node.methods.stream().filter(m -> m.name.equals(name)).findFirst().orElseThrow();
    }
    private static long constant(MethodNode node,float value) {
        return Arrays.stream(node.instructions.toArray()).filter(i -> i instanceof LdcInsnNode c && Float.valueOf(value).equals(c.cst)).count();
    }
    private static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);}
    private static boolean roof(double head,int min,int max,int roofY){return DimensionWeatherHazard.roofWithinReach(head,min,max,y -> y==roofY);}
    private static Set<String> calls(MethodNode n){
        var names=new HashSet<String>();
        for(var i:n.instructions)if(i instanceof MethodInsnNode m)names.add(m.name);
        return names;
    }
    public static void main(String[] args) throws Exception {
        var event=method(TARGET,"onLevelTick");
        check(Arrays.stream(event.instructions.toArray()).anyMatch(i->i instanceof FieldInsnNode f && f.name.equals("LAVA_RAIN")),"lava rain only");
        check(Arrays.stream(event.instructions.toArray()).anyMatch(i->i instanceof LdcInsnNode c && Long.valueOf(20L).equals(c.cst)),"native once per second");
        var gate=method(TARGET,"lambda$onLevelTick$0");
        var burn=method(TARGET,"lambda$onLevelTick$1");
        check(constant(gate,0.35f)==1&&calls(gate).containsAll(Set.of("canBurn","isExposed","nextFloat")),"native chance and safety gates");
        check(constant(burn,3.0f)==1&&calls(burn).contains("igniteForSeconds"),"native ignition effect");
        check(calls(method(TARGET,"canBurn")).containsAll(Set.of("fireImmune","hasEffect","isAlive","getItemBySlot","isCreative","isSpectator")),"native immunities");
        check(calls(method(TARGET,"isExposed")).containsAll(Set.of("below","roof")),"native cavern exposure retained");
        check(constant(method(MIXIN,"friends$burnChance"),0.25f)==1,"lower ignition chance");
        check(Arrays.stream(method(MIXIN,"friends$burnDuration").instructions.toArray()).anyMatch(i->i.getOpcode()==Opcodes.FCONST_2),"shorter ignition duration");
        var roofHook=method(MIXIN,"friends$roof");
        check(calls(roofHook).containsAll(Set.of("roofWithinReach","getMinBuildHeight","getMaxBuildHeight","setReturnValue")),"bounded server roof interception");
        check((roofHook.invisibleAnnotations!=null && roofHook.invisibleAnnotations.stream().anyMatch(a->a.desc.endsWith("/Inject;"))) || (roofHook.visibleAnnotations!=null && roofHook.visibleAnnotations.stream().anyMatch(a->a.desc.endsWith("/Inject;"))),"actual Mixin injection");

        check(roof(64.0,0,384,64),"roof touching head");
        check(roof(64.0,0,384,114),"roof at exactly 50");
        check(!roof(64.0,0,384,115),"roof beyond 50");
        check(roof(65.8,0,384,115),"fractional head below 50");
        check(!roof(65.2,0,384,116),"fractional above 50");
        check(!roof(65.8,0,384,65),"lower block isn't above head");
        check(roof(370.0,0,384,383),"roof near extended Nether ceiling");
        check(!roof(370.0,0,384,384),"outside physical height excluded");
        check(roof(-30.3,-64,320,19),"negative height roof");
        check(!roof(-30.3,-64,320,20),"negative height limit");
        int[] queries={0};
        IntPredicate open=y->{queries[0]++;check(y>=100&&y<=150,"bounded probe");return false;};
        check(!DimensionWeatherHazard.roofWithinReach(100,0,384,open)&&queries[0]==51,"bounded scan");
        check(DimensionWeatherHazard.BURN_CHANCE==0.25f&&DimensionWeatherHazard.BURN_SECONDS==2.0f,"balance values");
        System.out.println("PASS: native lava-only burn gates and immunity retained; 25% chance/sec, 2 s ignition, inclusive 50-block roof reach");
    }
}
