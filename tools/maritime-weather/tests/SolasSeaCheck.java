import friends.maritime.ShaderVariants;
import friends.maritime.PackProfiles;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import org.lwjgl.opengl.GL;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL33C.*;

public final class SolasSeaCheck {
    private static void check(boolean ok,String label) { if(!ok)throw new AssertionError(label); }
    private static String patch(Path root,String key) throws Exception {
        Path p=root.resolve(key);return ShaderVariants.patch(p,Files.readString(p));
    }
    private static Properties profile(Properties profiles,String quality) {
        Properties result=new Properties();
        if(quality.equals("default"))return result;
        for(String word:profiles.getProperty("profile."+quality).strip().split("\\s+")) {
            if(word.startsWith("profile."))result.putAll(profile(profiles,word.substring(8)));
            else if(word.startsWith("!"))result.setProperty(word.substring(1),"false");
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
            String near=patch(root,"programs/gbuffers_water.glsl"),dh=patch(root,"programs/dh_water.glsl");
            check(near.contains("friendsMoveSea(position.xyz,lmCoord.y)")&&near.contains("friendsSolasNormal(worldPos,friendsFlat,true)"),"near relief and optical normals");
            check(!dh.contains("friendsMoveSea(position.xyz")&&dh.contains("friendsSolasNormal(worldPos,friendsFlat,false)"),"flat distant mesh and projected normals");
            check(dh.contains("friendsDhSectionReady(worldPos+cameraPosition)")&&!dh.contains("viewLength < minDist"),"ready-section occlusion, no radial cut");
            check(dh.contains("friendsSolasNativeZ")&&dh.contains("< -ToNDC(screenPos).z"),"true native depth test");
            check(near.contains("#if WATER_NORMALS > 0")&&near.contains("friendsSolasReflection")&&ShaderVariants.active("Solas Shader V3.9.zip"),"native quality option and adapter readiness");
            String properties=Files.readString(root.resolve("shaders.properties"),StandardCharsets.ISO_8859_1);
            Properties profiles=new Properties(),packProfiles=new Properties();
            profiles.load(new StringReader(properties));packProfiles.load(new StringReader(PackProfiles.select(properties)));
            check(glfwInit(),"GLFW init");glfwWindowHint(GLFW_VISIBLE,GLFW_FALSE);glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR,4);glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR,0);glfwWindowHint(GLFW_OPENGL_PROFILE,GLFW_OPENGL_COMPAT_PROFILE);
            long window=glfwCreateWindow(16,16,"offline Solas QA",0,0);check(window!=0,"OpenGL context");glfwMakeContextCurrent(window);GL.createCapabilities();
            int linked=0;
            try {
                for(String dim:new String[]{"","world-1/","world1/"})for(String program:new String[]{"gbuffers_water","dh_water"}) {
                    boolean distant=program.startsWith("dh");
                    String vertex=PinnedWaveProgramsCheck.addMacros(PinnedWaveProgramsCheck.expand(root,root.resolve(dim+program+".vsh"),true,new HashSet<>()),true,distant);
                    String fragment=PinnedWaveProgramsCheck.addMacros(PinnedWaveProgramsCheck.expand(root,root.resolve(dim+program+".fsh"),true,new HashSet<>()),false,distant);
                    for(String quality:dim.isEmpty()?new String[]{"default","LOW","MEDIUM","HIGH","ULTRA","pack:LOW","pack:MEDIUM","pack:High_UltraFog"}:new String[]{"default"}) {
                        String label=dim+program+" "+quality;Properties settings=quality.startsWith("pack:")?profile(packProfiles,quality.substring(5)):profile(profiles,quality);
                        int vs=PinnedWaveProgramsCheck.compile(options(vertex,settings),true,label+" VSH");
                        int fs=PinnedWaveProgramsCheck.compile(options(fragment,settings),false,label+" FSH");
                        check(vs!=0&&fs!=0,label+" compile");int id=glCreateProgram();glAttachShader(id,vs);glAttachShader(id,fs);glLinkProgram(id);
                        check(glGetProgrami(id,GL_LINK_STATUS)==GL_TRUE,label+" "+glGetProgramInfoLog(id));glDeleteProgram(id);glDeleteShader(vs);glDeleteShader(fs);linked++;
                        System.out.println(label+" PASS");
                    }
                }
            } finally {glfwDestroyWindow(window);glfwTerminate();}
            check(linked==20,"all Solas program links");
        }
        System.out.println("PASS Solas source checks + 20 program links");
    }
}
