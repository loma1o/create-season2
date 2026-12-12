import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import net.neoforged.coremod.*;
import cpw.mods.modlauncher.api.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import org.objectweb.asm.tree.analysis.*;
import org.objectweb.asm.util.CheckClassAdapter;
public final class CoremodCheck {
 @SuppressWarnings("unchecked") public static void main(String[] args)throws Exception {
  Path script=Path.of(args[0]);var engine=new CoreModScriptingEngine();
  engine.loadCoreMod(new ICoreModScriptSource(){
   public String getOwnerId(){return "friends_enchantment_rules";}
   public Reader readCoreMod()throws IOException{return Files.newBufferedReader(script);}
   public Reader getAdditionalFile(String name)throws IOException{throw new IOException(name);}
   public String getDebugSource(){return script.toString();}
  });
  var transformers=engine.initializeCoreMods();var hooks=new TreeMap<String,Integer>();int classes=0;
  try(var out=new ZipOutputStream(Files.newOutputStream(Path.of(args[1])))) {
   for(var raw:transformers)for(var target:raw.targets()) {
    String name=target.className().replace('.','/');var stream=CoremodCheck.class.getClassLoader().getResourceAsStream(name+".class");
    if(stream==null)throw new AssertionError("Missing pinned target "+name);
    var node=new ClassNode();new ClassReader(stream).accept(node,0);
    node=((ITransformer<ClassNode>)raw).transform(node,null);
    for(var method:node.methods) {
     if((method.access&0x0500)==0)new Analyzer<BasicValue>(new BasicVerifier()).analyze(node.name,method);
     for(var ins:method.instructions)if(ins instanceof MethodInsnNode call && call.owner.startsWith("friends/enchant/"))hooks.merge(call.name,1,Integer::sum);
    }
    var writer=new ClassWriter(0);node.accept(new CheckClassAdapter(writer,false));out.putNextEntry(new ZipEntry(name+".class"));out.write(writer.toByteArray());out.closeEntry();classes++;
   }
  }
  if(classes!=10)throw new AssertionError("Expected ten pinned targets, got "+classes);
  for(String hook:List.of("printable","deniedPrint","automatic","template","forgeAllowed","forgeCost","forgePreview","anvil","deposit","canExtract","authorizeExtraction","save","load","natural","allowBiomeExpansion","biomeRewrite"))
   if(!hooks.containsKey(hook))throw new AssertionError("Missing hook "+hook);
  if(hooks.get("authorizeExtraction")!=1)throw new AssertionError("Extraction must debit only once inside actual mutation");
  System.out.println("PASS: actual NeoForge engine transformed "+classes+" pinned classes; stack flow and all rule hooks checked: "+hooks+"; no game started");
 }
}
