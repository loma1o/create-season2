import friends.maritime.ShaderVariants;
import java.nio.file.Files;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.lwjgl.opengl.GL;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL33C.*;

public final class PhotonSeaCheck {
    private static void check(boolean value,String name) {
        if(!value)throw new AssertionError(name);
    }

    private static String patch(Path root,String key) throws Exception {
        Path path=root.resolve(key);
        return ShaderVariants.patch(path,Files.readString(path));
    }

    private static void sources(Path root) throws Exception {
        String vertex=patch(root,"program/gbuffers_all_translucent.vsh");
        String fragment=patch(root,"program/gbuffers_all_translucent.fsh");
        String dhVertex=patch(root,"program/dh_water.vsh");
        String dhFragment=patch(root,"program/dh_water.fsh");
        String optics=patch(root,"include/misc/distant_water.glsl");
        check(vertex.contains("friendsMoveSea(position_scene")&&vertex.contains("if(!friendsMoved)"),"near physical wave and exclusive native fallback");
        check(fragment.contains("friendsPhotonNormal(position_scene,tbn[2],true)")&&fragment.contains("friendsProjectedHeight"),"near projected optics");
        check(!dhVertex.contains("friendsMoveSea"),"flat DH mesh");
        check(dhFragment.contains("mc_depth_linear < dh_depth_linear")&&
            dhFragment.indexOf("mc_depth_linear < dh_depth_linear")<dhFragment.indexOf("// Encode gbuffer data"),
            "native depth occlusion before gbuffer write");
        check(!dhFragment.contains("// Overdraw fade")&&!dhFragment.contains("back_depth_mc < 1.0"),"no radial or blanket depth rejection");
        check(optics.contains("friendsPhotonNormal(position_world-cameraPosition,flat_normal,false)")&&
            optics.contains("friendsPhotonReflectionNormal"),"deferred LOD optics share raster ray");
        check(ShaderVariants.active("photon_v1.4.zip"),"adapter ready for pinned sources");
    }

    private static String options(String source,Properties opts) {
        for(String name:opts.stringPropertyNames()) {
            String value=opts.getProperty(name),key=Pattern.quote(name);
            if(value.equals("false")) {
                source=source.replaceAll("(?m)^\\s*#define\\s+"+key+"\\s*(?://[^\\n]*)?$","");
            } else if(value.equals("true")) {
                source=source.replaceAll("(?m)^\\s*//\\s*#define\\s+"+key+"\\s*(?://[^\\n]*)?$","#define "+name);
            } else {
                source=source.replaceAll("(?m)^(?<prefix>\\s*#define\\s+"+key+"\\s+)[^\\s/]+","${prefix}"+Matcher.quoteReplacement(value));
                source=source.replaceAll("(?m)^(?<prefix>\\s*const\\s+\\w+\\s+"+key+"\\s*=\\s*)[^;]+","${prefix}"+Matcher.quoteReplacement(value));
            }
        }
        return source;
    }

    private static Properties profile(Properties profiles,String quality) {
        Properties p=new Properties();
        for(String token:profiles.getProperty("profile."+quality).strip().split("\\s+")) {
            String[] parts=token.split("=");
            if(parts.length==2)p.setProperty(parts[0],parts[1]);
            else if(token.startsWith("!"))p.setProperty(token.substring(1),"false");
            else p.setProperty(token,"true");
        }
        switch(quality) {
            case "low" -> {
                p.setProperty("WATER_WAVES","false");
                p.setProperty("WATER_TEXTURE","WATER_TEXTURE_VANILLA");
            }
            case "medium" -> p.setProperty("WATER_TEXTURE","WATER_TEXTURE_HIGHLIGHT");
            case "high" -> p.setProperty("WATER_TEXTURE","WATER_TEXTURE_OFF");
        }
        return p;
    }

    private static void gpu(Path root) throws Exception {
        check(glfwInit(),"GLFW init");
        glfwWindowHint(GLFW_VISIBLE,GLFW_FALSE);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR,4);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR,0);
        glfwWindowHint(GLFW_OPENGL_PROFILE,GLFW_OPENGL_COMPAT_PROFILE);
        long window=glfwCreateWindow(16,16,"offline Photon QA",0,0);
        check(window!=0,"OpenGL context");
        glfwMakeContextCurrent(window);
        GL.createCapabilities();
        Properties profiles=new Properties();
        try(var stream=Files.newInputStream(root.resolve("shaders.properties"))) { profiles.load(stream); }
        int linked=0;
        try {
            for(String program:new String[]{"gbuffers_water","dh_water","composite1"}) {
                boolean dh=program.startsWith("dh");
                String vertex=PinnedWaveProgramsCheck.addMacros(PinnedWaveProgramsCheck.expand(root,
                    root.resolve("world0/"+program+".vsh"),true,new HashSet<>()),true,dh);
                String fragment=PinnedWaveProgramsCheck.addMacros(PinnedWaveProgramsCheck.expand(root,
                    root.resolve("world0/"+program+".fsh"),true,new HashSet<>()),false,dh);
                for(String quality:new String[]{"default","low","medium","high","ultra"}) {
                    Properties settings=quality.equals("default")?new Properties():profile(profiles,quality);
                    String label=program+" "+quality;
                    int vs=PinnedWaveProgramsCheck.compile(options(vertex,settings),true,label+" VSH");
                    int fs=PinnedWaveProgramsCheck.compile(options(fragment,settings),false,label+" FSH");
                    check(vs!=0&&fs!=0,label+" compile");
                    int shader=glCreateProgram();glAttachShader(shader,vs);glAttachShader(shader,fs);
                    glLinkProgram(shader);
                    check(glGetProgrami(shader,GL_LINK_STATUS)==GL_TRUE,label+" "+glGetProgramInfoLog(shader));
                    glDeleteProgram(shader);glDeleteShader(vs);glDeleteShader(fs);
                    linked++;
                    System.out.println(label+" PASS");
                }
            }
        } finally {
            glfwDestroyWindow(window);glfwTerminate();
        }
        check(linked==15,"all Photon quality programs");
    }

    public static void main(String[] args) throws Exception {
        try(var zip=FileSystems.newFileSystem(Path.of(args[0]))) {
            Path root=zip.getPath("/shaders");
            sources(root);
            gpu(root);
        }
        System.out.println("PASS Photon source checks + 15 shader program links");
    }
}
