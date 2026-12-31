import friends.maritime.ShaderSea;
import java.lang.reflect.Proxy;import java.util.*;
import net.irisshaders.iris.gl.uniform.UniformHolder;
import org.objectweb.asm.*;import org.objectweb.asm.tree.*;
public class SeaRegionContractCheck {
 public static void main(String[] args)throws Exception {
  ClassNode node=new ClassNode();try(var stream=ClassLoader.getSystemResourceAsStream("friends/maritime/SeaRegions.class")){new ClassReader(stream).accept(node,0);}
  int queries=0;boolean biome=false;
  for(var m:node.methods)for(var i:m.instructions)if(i instanceof MethodInsnNode call){
   if(call.name.equals("getChunk")){var previous=i.getPrevious();while(previous!=null&&previous.getOpcode()<0)previous=previous.getPrevious();
    if(previous==null||previous.getOpcode()!=Opcodes.ICONST_0)throw new AssertionError("Forced loading permitted");queries++;}
   if(call.name.equals("getNoiseBiome"))biome=true;
   if(call.name.equals("getBlockState")||call.name.equals("getFluidState"))throw new AssertionError("Fine block scan leaked into regional map");
  }
  if(queries!=1||!biome)throw new AssertionError("Expected bounded loaded-biome path");
  Set<String> names=new HashSet<>();
  var holder=(UniformHolder)Proxy.newProxyInstance(UniformHolder.class.getClassLoader(),new Class[]{UniformHolder.class},(proxy,method,values)->{
   if(values!=null&&values.length==3&&values[1] instanceof String name){
    if(!method.getName().equals("uniform4f"))throw new AssertionError("Sea uniform type");names.add(name);
   }
   return proxy;
  });ShaderSea.register(holder);
  if(!names.equals(Set.of("friendsSeaFrame","friendsSeaAppearance","friendsSeaRegion","friendsSeaPattern","friendsSeaDetail","friendsWaveClock","friendsWave0","friendsWave1","friendsWave2","friendsWave3")))throw new AssertionError(names);
  try(var stream=ClassLoader.getSystemResourceAsStream("friends-sea-projected.glsl")){
   if(stream==null || !new String(stream.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).contains("uniform vec4 friendsSeaDetail;"))
    throw new AssertionError("Missing surface-detail input");
  }
  System.out.println("PASS loaded-only chunk query, biome-only scan and ten vec4 sea uniform bindings");
 }
}
