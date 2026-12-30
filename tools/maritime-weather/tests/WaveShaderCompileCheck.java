import friends.maritime.ShaderVariants;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL33C.*;

/** Compiles the shipped GLSL on the installed driver without launching Minecraft. */
public final class WaveShaderCompileCheck {
    private static String source;
    private static Method geometry, optics;
    private static int texture, program, buffer, vao;
    private static int checks;
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
        checks++;
    }

    private static int compile(int stage,String code,String name) {
        int shader=glCreateShader(stage);
        glShaderSource(shader,code);
        glCompileShader(shader);
        if(glGetShaderi(shader,GL_COMPILE_STATUS)!=GL_TRUE)
            throw new AssertionError(name+": "+glGetShaderInfoLog(shader));
        return shader;
    }

    private static int link(String vertex,String fragment,String name,boolean feedback) {
        int vs=compile(GL_VERTEX_SHADER,vertex,name+" VSH"),fs=compile(GL_FRAGMENT_SHADER,fragment,name+" FSH");
        int p=glCreateProgram();
        glAttachShader(p,vs);glAttachShader(p,fs);
        if(feedback) glTransformFeedbackVaryings(p,new CharSequence[]{"testPosition"},GL_INTERLEAVED_ATTRIBS);
        glLinkProgram(p);
        if(glGetProgrami(p,GL_LINK_STATUS)!=GL_TRUE)throw new AssertionError(name+" link: "+glGetProgramInfoLog(p));
        glDeleteShader(vs);glDeleteShader(fs);
        checks+=3;
        return p;
    }

    private static void uniform(String name,float x,float y,float z,float w) {
        glUniform4f(glGetUniformLocation(program,name),x,y,z,w);
    }
    private static void fill(int red,int blue,int alpha) {
        ByteBuffer pixels=BufferUtils.createByteBuffer(128*128*4);
        for(int i=0;i<128*128;i++)pixels.put((byte)red).put((byte)0).put((byte)blue).put((byte)alpha);
        pixels.flip();
        glBindTexture(GL_TEXTURE_2D,texture);
        glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,128,128,0,GL_RGBA,GL_UNSIGNED_BYTE,pixels);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_NEAREST);
    }
    private static float[] position(float x,float y,float z) {
        glUniform3f(glGetUniformLocation(program,"testInput"),x,y,z);
        glBindBufferBase(GL_TRANSFORM_FEEDBACK_BUFFER,0,buffer);
        glEnable(GL_RASTERIZER_DISCARD);
        glBeginTransformFeedback(GL_POINTS);
        glDrawArrays(GL_POINTS,0,1);
        glEndTransformFeedback();
        glDisable(GL_RASTERIZER_DISCARD);
        FloatBuffer result=BufferUtils.createFloatBuffer(4);
        glBindBuffer(GL_TRANSFORM_FEEDBACK_BUFFER,buffer);
        glGetBufferSubData(GL_TRANSFORM_FEEDBACK_BUFFER,0,result);
        return new float[]{result.get(0),result.get(1),result.get(2),result.get(3)};
    }
    private static void exercise(int p,boolean dh,String name) {
        program=p;glUseProgram(p);glActiveTexture(GL_TEXTURE0);
        glUniform1i(glGetUniformLocation(p,"friendsShoreMap"),0);
        uniform("friendsSeaFrame",0,0,0,0);
        uniform("friendsSeaAppearance",0.35f,44,0,1);
        uniform("friendsSeaRegion",0,0,-512,-512);
        uniform("friendsSeaPattern",0,0,0,0);
        uniform("friendsWave0",0.1122f,0,0,1);
        for(int i=1;i<8;i++)uniform("friendsWave"+i,0,0,0,0);
        fill(255,255,255);
        float[] near=position(0,-0.11f,0),far=position(50,-0.11f,0);
        check(Math.abs(near[0])<0.00001f && Math.abs(near[2])<0.00001f,name+" no sideways motion");
        check(Math.abs(far[1]+0.11f)<0.00001f,name+" far vertex native");
        check(near[3]>0.99f&&far[3]>0.99f,name+" optical coverage retained");
        if(dh) {
            check(Math.abs(near[1]+0.11f)<0.00001f,name+" DH never moves");
        } else {
            check(Math.abs(near[1]+0.11f)>0.01f,name+" near wave");
            fill(255,255,0);
            float[] inland=position(0,-0.11f,0);
            check(Math.abs(3*(inland[1]+0.11f)-(near[1]+0.11f))<0.0001f,name+" inland one third");
            fill(255,0,255);
            check(Math.abs(position(0,-0.11f,0)[1]+0.11f)<0.00001f,name+" obstacle pin");
            fill(0,255,255);
            check(Math.abs(position(0,-0.11f,0)[1]+0.11f)<0.00001f,name+" coast pin");
            fill(255,255,255);
            check(Math.abs(position(44,-0.11f,0)[1]+0.11f)<0.00001f,name+" fade before LOD");
        }
        glUseProgram(0);glDeleteProgram(p);
    }

    private static void spectrumCheck() throws Exception {
        String v="#version 150 compatibility\n#define OVERWORLD\n#define VERTEX_SHADER\n"+source;
        int p=link(v+"\nuniform vec3 testInput; out vec4 testPosition;\nvoid main(){ testPosition=friendsSpectrum(testInput.xz,testInput.y); gl_Position=vec4(0,0,0,1); }",
            "#version 150 compatibility\nvoid main(){gl_FragColor=vec4(1);}", "spectrum",true);
        program=p;glUseProgram(p);
        double[] wavelengths={56,38,27,18,12,8,5.5,3.5};
        double[] angles={15,205,75,140,320,250,40,110};
        float[] kx=new float[8],kz=new float[8];
        float[] amplitude={1.0f,.65f,.45f,.34f,.23f,.16f,.12f,.09f};
        for(int i=0;i<8;i++){
            kx[i]=(float)(Math.cos(Math.toRadians(angles[i]))*2*Math.PI/wavelengths[i]);
            kz[i]=(float)(Math.sin(Math.toRadians(angles[i]))*2*Math.PI/wavelengths[i]);
            uniform("friendsWave"+i,kx[i],kz[i],i*.31f,amplitude[i]);
        }
        uniform("friendsSeaPattern",0,0,0,0);
        java.util.Random rng=new java.util.Random(730);
        int different=0;
        for(int i=0;i<120;i++){
            float x=rng.nextFloat()*200-100,z=rng.nextFloat()*200-100;
            float[] a=position(x,0,z),xp=position(x+.025f,0,z),xm=position(x-.025f,0,z);
            float[] zp=position(x,0,z+.025f),zm=position(x,0,z-.025f);
            check(Math.abs((xp[0]-xm[0])/.05f-a[1])<.006f,"analytic dH/dx");
            check(Math.abs((zp[0]-zm[0])/.05f-a[2])<.006f,"analytic dH/dz");
            if(Math.abs(position(x+64,0,z)[0]-a[0])>.08)different++;
            float[] far=position(x,42,z);
            check(far[0]==0&&far[1]==0&&far[2]==0,"subpixel spectrum vanishes");
            int cx=129,cz=-67;
            uniform("friendsSeaPattern",Math.floorDiv(cx,64),Math.floorDiv(cz,64),Math.floorMod(cx,64),Math.floorMod(cz,64));
            for(int w=0;w<8;w++)uniform("friendsWave"+w,kx[w],kz[w],
                (float)Math.IEEEremainder(w*.31+((double)kx[w])*cx+((double)kz[w])*cz,2*Math.PI),amplitude[w]);
            float[] shifted=position(x-cx,0,z-cz);
            for(int k=0;k<4;k++) check(Math.abs(a[k]-shifted[k])<.0005f,"world/camera rebasing");
            uniform("friendsSeaPattern",0,0,0,0);
            for(int w=0;w<8;w++)uniform("friendsWave"+w,kx[w],kz[w],w*.31f,amplitude[w]);
        }
        check(different>100,"64-block shift does not repeat the wave field");
        glUseProgram(0);glDeleteProgram(p);
    }
    public static void main(String[] args) throws Exception {
        try(InputStream in=WaveShaderCompileCheck.class.getResourceAsStream("/friends-sea.glsl")) {
            if(in==null)throw new IllegalStateException("Missing GLSL");
            source=new String(in.readAllBytes(),StandardCharsets.UTF_8);
        }
        geometry=ShaderVariants.class.getDeclaredMethod("geometry",String.class);
        optics=ShaderVariants.class.getDeclaredMethod("optics",String.class,boolean.class);
        geometry.setAccessible(true);optics.setAccessible(true);
        if(!glfwInit())throw new IllegalStateException("GLFW unavailable");
        long window=0;
        try {
            glfwDefaultWindowHints();glfwWindowHint(GLFW_VISIBLE,GLFW_FALSE);
            glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR,3);glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR,3);
            glfwWindowHint(GLFW_OPENGL_PROFILE,GLFW_OPENGL_COMPAT_PROFILE);
            window=glfwCreateWindow(16,16,"Wave shader offline QA",0,0);
            if(window==0)throw new IllegalStateException("Compatibility GL context unavailable");
            glfwMakeContextCurrent(window);GL.createCapabilities();
            System.out.println("GL "+glGetString(GL_VERSION));
            vao=glGenVertexArrays();glBindVertexArray(vao);
            texture=glGenTextures();buffer=glGenBuffers();
            glBindBuffer(GL_TRANSFORM_FEEDBACK_BUFFER,buffer);glBufferData(GL_TRANSFORM_FEEDBACK_BUFFER,16L,GL_DYNAMIC_COPY);
            for(String style:new String[]{"complementary","modern","legacy","solstice"})for(boolean dh:new boolean[]{false,true}) {
                String version=style.equals("legacy")?"#version 130\n": "#version 150 compatibility\n";
                String v,f;
                if(style.equals("complementary")) {
                    v="#define OVERWORLD\n#define VERTEX_SHADER\n"+(dh?"#define DH_WATER\n":"")+source;
                    f="#define OVERWORLD\n#define FRAGMENT_SHADER\n"+(dh?"#define DH_WATER\n":"")+source;
                } else {
                    boolean legacy=style.equals("legacy")||style.equals("solstice");
                    String prefix=dh?"#define FRIENDS_DISTANT\n":"";
                    v=prefix+(String)geometry.invoke(null,legacy?"varying ":"out ");
                    f=prefix+(String)optics.invoke(null,legacy?"varying ":"in ",false);
                }
                String label=style+(dh?" DH":" near");
                int p=link(version+v+"\nuniform vec3 testInput; out vec4 testPosition;\nvoid main(){ vec3 p=testInput; friendsMoveSea(p,1.0); testPosition=vec4(p,friendsSeaSurface.w); gl_Position=vec4(0,0,0,1); }",
                    version+f+"\nvoid main(){ gl_FragColor=friendsSurfaceDetail(); }",label,true);
                exercise(p,dh,label);
            }
            spectrumCheck();
            String standalone=(String)optics.invoke(null,"",true);
            int p=link("#version 150 compatibility\nvoid main(){gl_Position=vec4(0,0,0,1);}",
                "#version 150 compatibility\n"+standalone+"\nvoid main(){gl_FragColor=friendsOpticalSurface(gl_FragCoord.xy,1.0);}",
                "Photon deferred",false);
            glDeleteProgram(p);
            System.out.println("PASS "+checks+" GLSL compile, link, transform-feedback, shoreline, LOD and amplitude checks; no Minecraft launch");
        } finally {
            if(window!=0)glfwDestroyWindow(window);
            glfwTerminate();
        }
    }
}
