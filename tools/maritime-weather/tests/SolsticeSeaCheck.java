import friends.maritime.ShaderVariants;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import org.lwjgl.opengl.GL;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL33C.*;

public final class SolsticeSeaCheck {
    private static void check(boolean ok,String label) { if(!ok)throw new AssertionError(label); }
    private static String patch(Path root,String key) throws Exception {
        Path p=root.resolve(key);return ShaderVariants.patch(p,Files.readString(p));
    }
    private static Properties profile(Properties profiles,String quality) {
        Properties result=new Properties();
        if(quality.equals("default"))return result;
        for(String word:profiles.getProperty("profile."+quality).strip().split("\\s+")) {
            if(word.startsWith("!"))result.setProperty(word.substring(1),"false");
            else if(word.contains("=")){String[] parts=word.split("=",2);result.setProperty(parts[0],parts[1]);}
            else result.setProperty(word,"true");
        }
        return result;
    }
    private static String options(String source,Properties opts) {
        for(String name:opts.stringPropertyNames()) {
            String value=opts.getProperty(name),key=Pattern.quote(name);
            if(value.equals("false"))source=source.replaceAll("(?m)^\\s*#define\\s+"+key+"\\s*(?://[^\\n]*)?$", "");
            else if(value.equals("true"))source=source.replaceAll("(?m)^\\s*//\\s*#define\\s+"+key+"\\s*(?://[^\\n]*)?$", "#define "+name);
            else {source=source.replaceAll("(?m)^(?<prefix>\\s*#define\\s+"+key+"\\s+)[^\\s/]+","${prefix}"+Matcher.quoteReplacement(value));
                source=source.replaceAll("(?m)^(?<prefix>\\s*const\\s+\\w+\\s+"+key+"\\s*=\\s*)[^;]+","${prefix}"+Matcher.quoteReplacement(value));}
        }
        return source;
    }
    public static void main(String[] args) throws Exception {
        try(var zip=FileSystems.newFileSystem(Path.of(args[0]))) {
            Path root=zip.getPath("/shaders");
            check(patch(root,"gbuffers_water.vsh").contains("#version 150 compatibility")&&patch(root,"gbuffers_water.fsh").contains("#version 150 compatibility"),"paired stage version upgrade");
            String nearV=patch(root,"program/gbuffers_water.vsh"),nearF=patch(root,"program/gbuffers_water.fsh"),dhV=patch(root,"program/dh_water.vsh"),dhF=patch(root,"program/dh_water.fsh");
            check(nearV.contains("friendsMoveSea(wp.xyz,lmcoord.y)")&&nearF.contains("friendsSolsticeNormal(worldPos-cameraPosition,true,unresolvedVariance)"),"near relief and optical normals");
            check(dhV.equals(Files.readString(root.resolve("program/dh_water.vsh")).replace("\r\n","\n"))&&dhF.contains("friendsSolsticeNormal(worldPosV,false,unresolvedVariance)"),"flat distant mesh and projected optics");
            check(nearF.contains("friendsSolsticeNormal(worldPos-cameraPosition,true,undersideVariance)")&&dhF.contains("friendsSolsticeNormal(worldPosV,false,waveVariance)"),"matched underwater normal");
            check(dhF.contains("friendsDhSectionReady(worldPosV+cameraPosition)")&&dhF.contains("nativePosition.z >= viewPosV.z")&&!dhF.contains("viewLength < minDist"),"ready-section and native depth, no radial cut");
            check(nearF.contains("friendsSolsticeReflectionRay")&&dhF.contains("friendsSolsticeReflectionRay")&&ShaderVariants.active("Solstice-v3.1.zip"),"reflection safe ray and adapter readiness");
            Properties profiles=new Properties();try(var stream=Files.newInputStream(root.resolve("shaders.properties"))){profiles.load(stream);}
            check(glfwInit(),"GLFW init");glfwWindowHint(GLFW_VISIBLE,GLFW_FALSE);glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR,4);glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR,0);glfwWindowHint(GLFW_OPENGL_PROFILE,GLFW_OPENGL_COMPAT_PROFILE);
            long window=glfwCreateWindow(16,16,"offline Solstice QA",0,0);check(window!=0,"OpenGL context");glfwMakeContextCurrent(window);GL.createCapabilities();
            int linked=0;
            try {
                for(String dim:new String[]{"","world-1/","world1/"})for(String program:new String[]{"gbuffers_water","dh_water"}) {
                    boolean distant=program.startsWith("dh");
                    String vertex=PinnedWaveProgramsCheck.addMacros(PinnedWaveProgramsCheck.expand(root,root.resolve(dim+program+".vsh"),true,new HashSet<>()),true,distant);
                    String fragment=PinnedWaveProgramsCheck.addMacros(PinnedWaveProgramsCheck.expand(root,root.resolve(dim+program+".fsh"),true,new HashSet<>()),false,distant);
                    for(String quality:dim.isEmpty()?new String[]{"default","POTATO","LOW","MEDIUM","HIGH","ULTRA"}:new String[]{"default"}) {
                        String label=dim+program+" "+quality;Properties settings=profile(profiles,quality);
                        int vs=PinnedWaveProgramsCheck.compile(options(vertex,settings),true,label+" VSH");
                        int fs=PinnedWaveProgramsCheck.compile(options(fragment,settings),false,label+" FSH");
                        check(vs!=0&&fs!=0,label+" compile");int id=glCreateProgram();glAttachShader(id,vs);glAttachShader(id,fs);glLinkProgram(id);
                        check(glGetProgrami(id,GL_LINK_STATUS)==GL_TRUE,label+" "+glGetProgramInfoLog(id));glDeleteProgram(id);glDeleteShader(vs);glDeleteShader(fs);linked++;
                        System.out.println(label+" PASS");
                    }
                }
            } finally {glfwDestroyWindow(window);glfwTerminate();}
            check(linked==16,"all Solstice program links");
        }
        System.out.println("PASS Solstice source checks + 16 program links");
    }
}
