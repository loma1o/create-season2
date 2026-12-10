import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Pinned bytecode contract only; does not initialize game classes or start a world. */
public class RainHookCheck {
    static ClassNode read(String name) throws Exception {
        var node=new ClassNode();
        try(var stream=ClassLoader.getSystemResourceAsStream(name+".class")) {
            if(stream==null) throw new AssertionError(name);
            new ClassReader(stream).accept(node,0);
        }
        return node;
    }
    static MethodNode method(String owner,String name,String desc) throws Exception {
        return read(owner).methods.stream().filter(m->m.name.equals(name)&&(desc==null||m.desc.equals(desc)))
            .findFirst().orElseThrow(()->new AssertionError(owner+"."+name));
    }
    public static void main(String[] args) throws Exception {
        String argsDesc="Lnet/minecraft/core/particles/ParticleOptions;DDDDDD";
        var target=method("net/minecraft/client/multiplayer/ClientLevel","addParticle","("+argsDesc+")V");
        var hook=method("friends/maritime/mixin/DryRainMixin","friends$dryRain",null);
        if(!hook.desc.equals("("+argsDesc+"Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V")) throw new AssertionError("callback descriptor");
        if((target.access&Opcodes.ACC_STATIC)!=(hook.access&Opcodes.ACC_STATIC)) throw new AssertionError("callback staticness");
        int exact=0,cancels=0;
        for(var instruction:hook.instructions) if(instruction instanceof MethodInsnNode call) {
            if(call.name.equals("isInSealedExact")) exact++;
            if(call.name.equals("cancel")) cancels++;
        }
        if(exact!=1 || cancels!=2) throw new AssertionError("ordinary impacts suppression plus freezing-rain dry-compartment gate");
        var lookup=method("com/maxenonyme/createsubmarine/submarine/compartment/CompartmentTracker","findSealedSublevelExact",null);
        boolean wetCheck=false;
        for(var instruction:lookup.instructions) if(instruction instanceof MethodInsnNode call && call.name.equals("plotFluidAt")) wetCheck=true;
        if(!wetCheck) throw new AssertionError("pinned exact lookup no longer distinguishes actual compartment water");
        System.out.println("PASS: rain callback descriptor/staticness and pinned exact dry-versus-wet lookup; no game initialized");
    }
}
