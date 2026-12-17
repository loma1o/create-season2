package friends.nature;
import java.util.*;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;
import org.spongepowered.asm.mixin.extensibility.*;

// Animal Husbandry 0.8.0 adds its checks inside a mixin on Animal.
// Only change the two cow comparisons. Never change the actual type of an entity.
public final class FlowerHooks implements IMixinConfigPlugin {
 public void onLoad(String p){}
 public String getRefMapperConfig(){return null;}
 public boolean shouldApplyMixin(String t,String m){return true;}
 public void acceptTargets(Set<String> a,Set<String> b){}
 public List<String> getMixins(){return null;}
 public void preApply(String t,ClassNode c,String m,IMixinInfo i){}
 public void postApply(String t,ClassNode c,String m,IMixinInfo info){
  if(!m.endsWith(".FlowerAnimalMixin"))return;
  int count=0;
  for(MethodNode fn:c.methods){
   boolean managed=fn.name.contains("isManagedByMod");
   boolean pregnancy=false;
   for(var op:fn.instructions)if(op instanceof FieldInsnNode f && f.name.equals("gestationTicksCow")&&f.owner.startsWith("org/athisworkshop/animalhusbandry/"))pregnancy=true;
   if(!managed&&!pregnancy)continue;
   for(var op:fn.instructions.toArray())if(op instanceof MethodInsnNode call && call.name.equals("getType") && call.desc.equals("()Lnet/minecraft/world/entity/EntityType;")){
    if(pregnancy && (!(call.getNext() instanceof FieldInsnNode next)||!next.name.equals("COW")))continue;
    if(managed && call.getNext().getOpcode()!=Opcodes.ASTORE)continue;
    fn.instructions.set(call,new MethodInsnNode(Opcodes.INVOKESTATIC,"friends/nature/FarmCare","careType","(Lnet/minecraft/world/entity/animal/Animal;)Lnet/minecraft/world/entity/EntityType;",false));
    count++;
   }
  }
  if(count!=2)throw new IllegalStateException("Animal Husbandry 0.8.0 cow checks: "+count);
 }
}