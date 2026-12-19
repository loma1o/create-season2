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
  if(m.endsWith(".LegacyArmorMixin")){
   guardLegacyArmor(c);
   return;
  }
  if(m.endsWith(".DirectBlockRead") || m.endsWith(".DirectItemRead")){
   boolean folded=DirectReadHooks.fold(c,m.endsWith(".DirectItemRead"));
   System.getLogger("Create Friends").log(System.Logger.Level.INFO,
      (folded?"Direct GNKinetics remap enabled for ":"Kept native owner getter for ")+t);
   return;
  }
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

 // Iceberg 1.3.2 probes two legacy AzureLib renderers per armor draw. AzureLib
 // 3.2.10 has neither class. Only guard this exact reflection-only callback.
 static void guardLegacyArmor(ClassNode c){
  for(MethodNode fn:c.methods){
   if(!fn.name.endsWith("$icebergStoreBufferSource") || !fn.desc.endsWith(")V")
      || fn.tryCatchBlocks.size()!=2)continue;
   var constants=new ArrayList<Object>();
   var calls=new ArrayList<String>();
   int ops=0;
   for(var op:fn.instructions){
    if(op.getOpcode()>=0)ops++;
    if(op instanceof LdcInsnNode x)constants.add(x.cst);
    if(op instanceof MethodInsnNode x)calls.add(x.owner+"."+x.name);
   }
   if(ops!=47 || !constants.equals(List.of(LegacyArmor.V2,"bufferSource",LegacyArmor.V3,"bufferSource")))continue;
   var reflection=List.of("java/lang/Class.forName","java/lang/Class.getDeclaredField",
      "java/lang/reflect/Field.setAccessible","java/lang/reflect/Field.set");
   if(calls.size()!=8 || !calls.subList(0,4).equals(reflection) || !calls.subList(4,8).equals(reflection))continue;
   // Keep the entire original handler when either legacy class is present.
   var start=new LabelNode();
   var guard=new InsnList();
   guard.add(new FieldInsnNode(Opcodes.GETSTATIC,"friends/nature/LegacyArmor","PRESENT","Z"));
   guard.add(new JumpInsnNode(Opcodes.IFNE,start));
   guard.add(new InsnNode(Opcodes.RETURN));
   guard.add(start);
   fn.instructions.insert(guard);
  }
 }
}
