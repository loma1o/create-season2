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

/** Execute the actual pinned CoreMods engine without launching FML/Minecraft. */
public final class CoremodCheck {
    @SuppressWarnings("unchecked") public static void main(String[] args) throws Exception {
        Path script=Path.of(args[0]), output=Path.of(args[2]);
        CoreModScriptingEngine engine=new CoreModScriptingEngine();
        engine.loadCoreMod(new ICoreModScriptSource() {
            public String getOwnerId(){return "friends_adventure";}
            public Reader readCoreMod()throws IOException{return Files.newBufferedReader(script);}
            public Reader getAdditionalFile(String name)throws IOException{throw new IOException("No additional files permitted");}
            public String getDebugSource(){return script.toString();}
        });
        List<ITransformer<?>> transformers=engine.initializeCoreMods();
        if(transformers.isEmpty())throw new AssertionError("Coremod failed to initialize");
        Map<String,ITransformer<ClassNode>> byName=new HashMap<>();
        for(ITransformer<?> t:transformers)for(ITransformer.Target<?> target:t.targets())
            byName.put(target.className().replace('.','/'),(ITransformer<ClassNode>)t);
        int transformed=0, policies=0,weather=0,loot=0,cooldown=0,noPity=0;
        List<String> inputs=new ArrayList<>();inputs.add(args[1]);inputs.addAll(Arrays.asList(args).subList(3,args.length));
        Set<String> written=new HashSet<>();
        try(ZipOutputStream out=new ZipOutputStream(Files.newOutputStream(output))) {
          for(String input:inputs)try(ZipFile jar=new ZipFile(input)) {
            for(ZipEntry entry:Collections.list(jar.entries())) {
                if(!input.equals(args[1]) && !entry.getName().endsWith(".class"))continue;
                if(!written.add(entry.getName()))continue;
                byte[] bytes=jar.getInputStream(entry).readAllBytes();
                if(entry.getName().endsWith(".class")) {
                    ClassNode node=new ClassNode();new ClassReader(bytes).accept(node,0);
                    ITransformer<ClassNode> transformer=byName.get(node.name);
                    if(transformer!=null){
                        node=transformer.transform(node,null);transformed++;
                        for(MethodNode method:node.methods)if((method.access&(Opcodes.ACC_ABSTRACT|Opcodes.ACC_NATIVE))==0)
                            new Analyzer<BasicValue>(new BasicVerifier()).analyze(node.name,method);
                    }
                    for(MethodNode method:node.methods) {
                      if(node.name.equals("net/sweenus/simplyswords/loot/PityLootManager") && method.name.equals("rollContainerLoot")) {
                        if(method.instructions.getFirst().getOpcode()!=Opcodes.ICONST_0 || !(method.instructions.getFirst().getNext() instanceof VarInsnNode var) || var.getOpcode()!=Opcodes.ISTORE || var.var!=3)
                          throw new AssertionError("Pity budget bypass not disabled");
                        noPity++;
                      }
                      for(AbstractInsnNode ins:method.instructions)if(ins instanceof MethodInsnNode call) {
                        if(call.owner.equals("dev/createfriends/adventure/AlchemyPolicy"))policies++;
                        if(call.owner.equals("dev/createfriends/adventure/WeatherRitual"))weather++;
                        if(call.owner.equals("dev/createfriends/adventure/LootPolicy")){if(call.name.equals("weaponCooldown"))cooldown++;else loot++;}
                      }
                    }
                    ClassWriter writer=new ClassWriter(0);
                    node.accept(new CheckClassAdapter(writer,false));bytes=writer.toByteArray();
                    if(new String(bytes,java.nio.charset.StandardCharsets.ISO_8859_1).contains("dev/obscuria/fragmentum/"))
                        throw new AssertionError("Unmapped old dependency in "+entry.getName());
                }
                out.putNextEntry(new ZipEntry(entry.getName()));out.write(bytes);out.closeEntry();
            }
          }
        }
        if(transformed!=byName.size() || policies<2)throw new AssertionError("Missing transformations "+transformed+"/"+byName.size()+" hooks="+policies);
        if(weather!=3 || loot<2 || cooldown!=1 || noPity!=1)throw new AssertionError("Missing balance sites: "+weather+"/"+loot+"/"+cooldown+"/"+noPity);
        System.out.println("Actual NeoForge CoreMods engine: "+transformed+" targets, "+policies+" policy sites, all classes ASM checked; no game launched");
    }
}
