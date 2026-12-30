import friends.maritime.*;
import java.util.*;
import java.nio.file.*;
import java.util.regex.*;
import org.lwjgl.opengl.GL;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL33C.*;
public class PinnedWaveProgramsCheck {
 static int linked;
 static Pattern includes=Pattern.compile("(?m)^\\s*#include\\s+\"([^\"]+)\"[^\\r\\n]*");
 static String patched(Path p, boolean patch)throws Exception {
  String raw=Files.readString(p);
  if(!patch)return raw;
  String v=ShaderVariants.patch(p,raw);
  if(v!=raw)return v;
  String n=p.toString();
  if(n.endsWith("/lib/materials/specificMaterials/translucents/water.glsl"))return SeaShaderSource.patchWaterMaterial(raw);
   if(n.endsWith("/lib/materials/materialMethods/reflections.glsl"))return SeaShaderSource.patchReflections(raw);
  if(n.endsWith("/program/gbuffers_water.glsl"))return SeaShaderSource.patch(raw);
  if(n.endsWith("/program/dh_water.glsl"))return SeaShaderSource.patchDistant(raw);
  if(n.endsWith("/program/gbuffers_terrain.glsl"))return SeaShaderSource.patchTerrain(raw);
  if(n.endsWith("/lib/common.glsl"))return SeaShaderSource.patchClouds(raw);
  if(n.endsWith("/lib/atmospherics/clouds/cloudCoord.glsl")||n.endsWith("/lib/atmospherics/clouds/unboundClouds.glsl")||n.endsWith("/lib/lighting/cloudShadows.glsl"))return SeaShaderSource.patchWind(raw);
  return raw;
 }
 static String expand(Path root,Path p,boolean patch, Set<Path> stack)throws Exception {
  if(!Files.exists(p))return "#error Missing include "+p+"\n";
  if(!stack.add(p))return "";
  String raw=patched(p,patch);Matcher m=includes.matcher(raw);StringBuilder out=new StringBuilder();
  int last=0;
  while(m.find()){
    out.append(raw,last,m.start());
    String n=m.group(1);Path f=n.startsWith("/")?root.resolve(n.substring(1)):p.getParent().resolve(n).normalize();
    out.append("\n").append(expand(root,f,patch,stack)).append("\n");last=m.end();
  }
  out.append(raw.substring(last));stack.remove(p);return out.toString();
 }
 static String addMacros(String s,boolean vert,boolean dh) {
  int index=s.indexOf('\n');String pre=s.substring(0,index+1);
  String defs="#define MC_VERSION 12101\n#define MC_GL_VERSION 460\n#define MC_GLSL_VERSION 460\n#define MC_OS_WINDOWS\n#define MC_GL_VENDOR_NVIDIA\n#define MC_GL_RENDERER_GEFORCE\n#define IS_IRIS\n#define DISTANT_HORIZONS\n#define MC_RENDER_QUALITY 1.0\n#define MC_SHADOW_QUALITY 1.0\n#define MC_HAND_DEPTH 0.125\n";
  if(dh && vert && !s.matches("(?s).*\\b(?:attribute|in)\\s+\\w+\\s+dhMaterialId\\s*;.*"))defs+="in int dhMaterialId;\n";
  Matcher m=Pattern.compile("\\bDH_BLOCK_[A-Z_]+\\b").matcher(s);Set<String> ids=new TreeSet<>();
  while(m.find())ids.add(m.group());
  int id=1;for(String n:ids)if(!s.contains("#define "+n))defs+="#define "+n+" "+id++ +"\n";
  return pre+defs+s.substring(index+1);
 }
 static int compile(String code, boolean v,String desc) {
  int shader=glCreateShader(v?GL_VERTEX_SHADER:GL_FRAGMENT_SHADER);
  glShaderSource(shader,code);glCompileShader(shader);
  if(glGetShaderi(shader,GL_COMPILE_STATUS)!=GL_TRUE){
   String error=glGetShaderInfoLog(shader);System.out.println(desc+" "+error.lines().filter(line->line.contains("error")).limit(12).reduce("",(a,b)->a+" "+b));glDeleteShader(shader);return 0;
  }
  return shader;
 }
 static String options(String source,Properties options) {
  for(String name:options.stringPropertyNames()) {
   String value=options.getProperty(name);
   String key=Pattern.quote(name);
   source=source.replaceAll("(?m)^(?<prefix>\\s*#define\\s+"+key+"\\s+)[^\\s/]+", "${prefix}"+Matcher.quoteReplacement(value));
   source=source.replaceAll("(?m)^(?<prefix>\\s*const\\s+\\w+\\s+"+key+"\\s*=\\s*)[^;]+", "${prefix}"+Matcher.quoteReplacement(value));
  }
  return source;
 }
 static void pair(Path root,String name,String pack,boolean patch,boolean dh,Path output,Properties options,String profile)throws Exception {
   Path vp=root.resolve("world0/"+name+".vsh"),fp=root.resolve("world0/"+name+".fsh");
   if(!Files.exists(vp)){vp=root.resolve(name+".vsh");fp=root.resolve(name+".fsh");}
   if(!Files.exists(vp)||!Files.exists(fp)){System.out.println("Missing "+pack+" "+name);return;}
   String vs=addMacros(expand(root,vp,patch,new HashSet<>()),true,dh),fs=addMacros(expand(root,fp,patch,new HashSet<>()),false,dh);
   vs=options(vs,options);fs=options(fs,options);
   String label=pack+" "+name+" "+profile+(patch?" patched":" baseline");
   if(patch&&pack.equals("MakeUp-UltraFast-9.6b.zip")){
    if(!vs.contains("friendsWavelets")||!fs.contains("friendsMakeupSurface")||!fs.contains("friendsMakeupSafeRay(normalizedReflectWaterVector,upVector)")||!fs.contains("friendsMakeupBelowPlane(pos.xy"))
     throw new AssertionError("Missing new MakeUp source adapter: "+label);
   }
   Files.writeString(output.resolve(pack.replaceAll("[^A-Za-z0-9]","_")+"_"+profile+"_"+name+(patch?"_patched":"_base")+".vsh"),vs);
   Files.writeString(output.resolve(pack.replaceAll("[^A-Za-z0-9]","_")+"_"+profile+"_"+name+(patch?"_patched":"_base")+".fsh"),fs);
   int a=compile(vs,true,label+" VSH"),b=compile(fs,false,label+" FSH");
   if(a!=0&&b!=0){int p=glCreateProgram();glAttachShader(p,a);glAttachShader(p,b);glLinkProgram(p);boolean ok=glGetProgrami(p,GL_LINK_STATUS)==GL_TRUE;System.out.println(label+" "+(ok?"LINK PASS":"LINK ERROR "+glGetProgramInfoLog(p)));glDeleteProgram(p);if(patch){if(!ok)throw new AssertionError(label);linked++;}} else if(patch)throw new AssertionError(label);
   if(a!=0)glDeleteShader(a);if(b!=0)glDeleteShader(b);
 }
 public static void main(String[] args)throws Exception{
  glfwInit();glfwWindowHint(GLFW_VISIBLE,GLFW_FALSE);glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR,4);glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR,0);glfwWindowHint(GLFW_OPENGL_PROFILE,GLFW_OPENGL_COMPAT_PROFILE);
  long w=glfwCreateWindow(16,16,"offline shader QA",0,0);if(w==0)throw new IllegalStateException();glfwMakeContextCurrent(w);GL.createCapabilities();
  Path out=Paths.get(args[0]);Files.createDirectories(out);
  for(int i=1;i<args.length;i++){Path pack=Paths.get(args[i]);try(var fs=FileSystems.newFileSystem(pack)){Path root=fs.getPath("/shaders");for(String name:pack.getFileName().toString().startsWith("photon")?new String[]{"gbuffers_water","dh_water","composite1"}:new String[]{"gbuffers_water","dh_water"}) {String filename=pack.getFileName().toString();
     pair(root,name,filename,true,name.startsWith("dh"),out,new Properties(),"default");
     if(filename.equals(SeaShaderSource.PACK)) {
      for(int style:new int[]{1,2,3}) {
       Properties opts=new Properties();opts.setProperty("SHADER_STYLE","4");opts.setProperty("WATER_STYLE_DEFINE",Integer.toString(style));
       pair(root,name,filename,true,name.startsWith("dh"),out,opts,"style"+style);
      }
      for(int quality:new int[]{-1,0,1,2}) {
       Properties opts=new Properties();opts.setProperty("SHADER_STYLE","4");opts.setProperty("WATER_STYLE_DEFINE","3");opts.setProperty("WATER_REFLECT_QUALITY",Integer.toString(quality));
       pair(root,name,filename,true,name.startsWith("dh"),out,opts,"reflection"+quality);
      }
      for(boolean high:new boolean[]{false,true}){
       Properties opts=new Properties();opts.setProperty("SHADER_STYLE","4");opts.setProperty("WATER_STYLE_DEFINE","3");
       opts.setProperty("WATER_BUMPINESS",high?"2.50":"0.05");opts.setProperty("WATER_BUMP_MED",high?"5.00":"0.05");
       opts.setProperty("WATER_BUMP_SMALL",high?"5.00":"0.05");opts.setProperty("WATER_BUMP_BIG",high?"5.00":"0.05");
       opts.setProperty("WATER_SIZE_MULT",high?"300":"25");opts.setProperty("WATER_SPEED_MULT",high?"5.00":"0.00");
       pair(root,name,filename,true,name.startsWith("dh"),out,opts,high?"nativeHigh":"nativeLow");
      }
      Path settings=pack.resolveSibling(filename+".txt");
      if(Files.exists(settings)) {
       Properties opts=new Properties();try(var in=Files.newInputStream(settings)){opts.load(in);}
       pair(root,name,filename,true,name.startsWith("dh"),out,opts,"local");
      }
     }
     if(filename.equals("MakeUp-UltraFast-9.6b.zip")){
      for(int quality:new int[]{0,1,2}){
       Properties opts=new Properties();opts.setProperty("REFLECTION_SLIDER",Integer.toString(quality));opts.setProperty("WATER_TURBULENCE",quality==0?"7.0":quality==1?"0.9":"0.5");
       pair(root,name,filename,true,name.startsWith("dh"),out,opts,"makeup"+quality);
      }
      Path settings=pack.resolveSibling(filename+".txt");
      if(Files.exists(settings)){
       Properties opts=new Properties();try(var in=Files.newInputStream(settings)){opts.load(in);}
       pair(root,name,filename,true,name.startsWith("dh"),out,opts,"local");
      }
     }
    }}}
  if(java.util.Arrays.stream(args).anyMatch(p->p.endsWith("MakeUp-UltraFast-9.6b.zip"))&&!ShaderVariants.active("MakeUp-UltraFast-9.6b.zip"))throw new AssertionError("Incomplete MakeUp source coverage");
  glfwDestroyWindow(w);glfwTerminate();if(linked<17)throw new AssertionError("Expected at least 17 pinned program links: "+linked);System.out.println("PASS "+linked+" pinned shader program links");
 }
}
