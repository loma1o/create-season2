// Offline ASM 9 check. Arguments are the Boatload JAR followed by caller JARs including Caverns & Chasms.
import java.io.*;
import java.util.*;
import java.util.zip.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

public class BoatLinks {
 static final String prefix="com/teamabnormals/boatload/";
 static Map<String,ClassNode> types=new HashMap<>();
 static Set<String> missing=new TreeSet<>(),links=new TreeSet<>();
 static boolean found(String owner,String name,String desc,boolean method){
  var c=types.get(owner);
  if(c==null)return false;
  if(method?c.methods.stream().anyMatch(x->x.name.equals(name)&&x.desc.equals(desc)):c.fields.stream().anyMatch(x->x.name.equals(name)&&x.desc.equals(desc)))return true;
  return found(c.superName,name,desc,method)||c.interfaces.stream().anyMatch(i->found(i,name,desc,method));
 }
 static void link(String caller,String owner,String name,String desc,boolean method){
  if(!owner.startsWith(prefix))return;
  String id=caller+" -> "+owner+"."+name+desc;
  links.add(id);
  if(!found(owner,name,desc,method))missing.add(id);
 }
 public static void main(String[] args)throws Exception{
  for(int i=0;i<args.length;i++)try(var jar=new ZipFile(args[i])){
   int before=links.size();
   for(var it=jar.entries();it.hasMoreElements();){
    var e=it.nextElement();if(!e.getName().endsWith(".class"))continue;
    byte[] b=jar.getInputStream(e).readAllBytes();
    if(i>0&&!new String(b,java.nio.charset.StandardCharsets.ISO_8859_1).contains(prefix))continue;
    ClassNode c=new ClassNode();new ClassReader(b).accept(c,ClassReader.SKIP_FRAMES|ClassReader.SKIP_DEBUG);
    if(i==0){types.put(c.name,c);continue;}
    for(var m:c.methods)for(var ins:m.instructions){
     if(ins instanceof MethodInsnNode x)link(c.name,x.owner,x.name,x.desc,true);
     if(ins instanceof FieldInsnNode x)link(c.name,x.owner,x.name,x.desc,false);
     if(ins instanceof InvokeDynamicInsnNode x)for(Object a:x.bsmArgs)if(a instanceof Handle h)link(c.name,h.getOwner(),h.getName(),h.getDesc(),h.getTag()>4);
    }
   }
   if(links.size()>before)System.out.println(new File(args[i]).getName()+" "+(links.size()-before));
  }
  System.out.println("References "+links.size()+", unresolved "+missing.size());
  missing.forEach(System.out::println);
  if(!missing.isEmpty()||links.stream().noneMatch(s->s.contains("CCBoatTypes ->")&&s.contains("BoatloadBoatType.create")))System.exit(1);
 }
}
