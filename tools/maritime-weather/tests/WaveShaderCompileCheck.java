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
    private static Method geometry;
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
    private static float[][] exercise(int p,String name) {
        program=p;glUseProgram(p);glActiveTexture(GL_TEXTURE0);
        glUniform1i(glGetUniformLocation(p,"friendsShoreMap"),0);
        uniform("friendsSeaFrame",0,0,0,0);
        uniform("friendsSeaAppearance",0.35f,224,0,1);
        uniform("friendsSeaRegion",0,0,-512,-512);
        uniform("friendsSeaPattern",0,0,0,0);
        uniform("friendsWave0",0.1122f,0,0,1);
        for(int i=1;i<4;i++)uniform("friendsWave"+i,0,0,0,0);
        fill(255,255,255);
        float[] near=position(0,-0.11f,0);
        check(Math.abs(near[0])<0.00001f && Math.abs(near[2])<0.00001f,name+" no sideways motion");
        check(Math.abs(near[1]+0.11f)>0.01f,name+" visible near wave");
        fill(255,255,0);
        float[] inland=position(0,-0.11f,0);
        check(Math.abs(3*(inland[1]+0.11f)-(near[1]+0.11f))<0.0001f,name+" inland one third");
        fill(255,0,255);
        check(Math.abs(position(0,-0.11f,0)[1]+0.11f)<0.00001f,name+" obstacle pin");
        fill(0,255,255);
        check(Math.abs(position(0,-0.11f,0)[1]+0.11f)<0.00001f,name+" coast pin");
        fill(255,255,255);
        float[] distances={0,16,32,40,46,64,96,124,128,160,192,223,224,256,320,512,1024};
        float[][] result=new float[distances.length*2*6][];
        int sample=0;
        double[] wavelength={56,38,27,18},angle={15,205,75,140};
        for(float weather:new float[]{0.10f,0.65f,2.4f})for(int biome:new int[]{0,255}) {
            fill(255,255,biome);
            uniform("friendsSeaFrame",0,0,0,0.23f);
            for(int w=0;w<4;w++)uniform("friendsWave"+w,
                (float)(Math.cos(Math.toRadians(angle[w]))*2*Math.PI/wavelength[w]),
                (float)(Math.sin(Math.toRadians(angle[w]))*2*Math.PI/wavelength[w]),
                w*.37f,weather/(w+1));
            for(float d:distances) {
                glUniform1i(glGetUniformLocation(p,"testMode"),0);
                result[sample++]=position(d,-0.11f,d*0.25f);
                if(d>=224)check(result[sample-1][1]==-0.11f,name+" native plane at coarse LOD "+d);
                glUniform1i(glGetUniformLocation(p,"testMode"),1);
                result[sample++]=position(d,-0.11f,d*0.25f);
            }
        }
        glUseProgram(0);glDeleteProgram(p);
        return result;
    }

    private static void spectrumCheck() throws Exception {
        String v="#version 150 compatibility\n#define OVERWORLD\n#define VERTEX_SHADER\n"+source;
        int p=link(v+"\nuniform vec3 testInput; out vec4 testPosition;\nvoid main(){ testPosition=friendsSpectrum(testInput.xz,testInput.y); gl_Position=vec4(0,0,0,1); }",
            "#version 150 compatibility\nvoid main(){gl_FragColor=vec4(1);}", "spectrum",true);
        program=p;glUseProgram(p);
        double[] wavelengths={56,38,27,18};
        double[] angles={15,205,75,140};
        float[] kx=new float[4],kz=new float[4];
        float[] amplitude={1.0f,.65f,.45f,.34f};
        for(int i=0;i<4;i++){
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
            for(int w=0;w<4;w++)uniform("friendsWave"+w,kx[w],kz[w],
                (float)Math.IEEEremainder(w*.31+((double)kx[w])*cx+((double)kz[w])*cz,2*Math.PI),amplitude[w]);
            float[] shifted=position(x-cx,0,z-cz);
            for(int k=0;k<4;k++) check(Math.abs(a[k]-shifted[k])<.0005f,"world/camera rebasing");
            uniform("friendsSeaPattern",0,0,0,0);
            for(int w=0;w<4;w++)uniform("friendsWave"+w,kx[w],kz[w],w*.31f,amplitude[w]);
        }
        check(different>100,"64-block shift does not repeat the wave field");
        glUseProgram(0);glDeleteProgram(p);
    }
    public static void main(String[] args) throws Exception {
        try(InputStream in=WaveShaderCompileCheck.class.getResourceAsStream("/friends-sea.glsl")) {
            if(in==null)throw new IllegalStateException("Missing GLSL");
            source=new String(in.readAllBytes(),StandardCharsets.UTF_8);
        }
        geometry=ShaderVariants.class.getDeclaredMethod("geometry");
        geometry.setAccessible(true);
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
            for(String style:new String[]{"complementary","legacy","modern"}) {
                float[][] near=null;
                for(boolean dh:new boolean[]{false,true}) {
                    String version=style.equals("legacy")?"#version 130\n": "#version 150 compatibility\n";
                    String v,f;
                    if(style.equals("complementary")) {
                        v="#define OVERWORLD\n#define VERTEX_SHADER\n"+(dh?"#define DH_WATER\n":"")+source;
                        f="#define OVERWORLD\n#define FRAGMENT_SHADER\n"+(dh?"#define DH_WATER\n":"")+source+"\nvoid main(){ gl_FragColor=friendsSurfaceDetail(); }";
                    } else {
                        v=(dh?"#define FRIENDS_DISTANT\n":"")+(String)geometry.invoke(null);
                        f="void main(){gl_FragColor=vec4(1);}";
                    }
                    String label=style+(dh?" DH":" near");
                    int p=link(version+v+"\nuniform vec3 testInput; uniform int testMode; out vec4 testPosition;\nvoid main(){ vec3 p=testInput; friendsSeaSurface=vec4(0); friendsSeaBase=vec3(p.xz,0); friendsMoveSea(p,1.0); testPosition=testMode==0?vec4(p,friendsSeaSurface.w):friendsSeaSurface; gl_Position=vec4(0,0,0,1); }",version+f,label,true);
                    float[][] samples=exercise(p,label);
                    if(!dh)near=samples;
                    else for(int i=0;i<samples.length;i++)for(int k=0;k<4;k++)
                        check(Math.abs(samples[i][k]-near[i][k])<1e-5f, label+" identical height and slope at common world point "+i+" / "+k);
                }
            }
            spectrumCheck();
            System.out.println("PASS "+checks+" GLSL compile, link, transform-feedback, shoreline, LOD and amplitude checks; no Minecraft launch");
        } finally {
            if(window!=0)glfwDestroyWindow(window);
            glfwTerminate();
        }
    }
}
