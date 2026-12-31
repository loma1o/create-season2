import friends.maritime.IceEdges;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL33C.*;

/** Tests projected water using two raster positions on each identical camera ray. */
public final class ProjectedSeaCheck {
    private static final int WIDTH=960, HEIGHT=540;
    private static int program,shore,fbo,output,vao;
    private static int checks;
    private static float lastShore;
    private static void require(boolean passed,String label){if(!passed)throw new AssertionError(label);checks++;}
    private static int compile(int type,String source){int shader=glCreateShader(type);glShaderSource(shader,source);glCompileShader(shader);if(glGetShaderi(shader,GL_COMPILE_STATUS)!=GL_TRUE)throw new AssertionError(glGetShaderInfoLog(shader));return shader;}
    private static void uniform(String name,float x,float y,float z,float w){glUniform4f(glGetUniformLocation(program,name),x,y,z,w);}
    private static void value(String name,int i){glUniform1i(glGetUniformLocation(program,name),i);}
    private static void setup(float amplitude,int region){
        glUseProgram(program);glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D,shore);
        fill(255,255,region);
        value("friendsShoreMap",0);uniform("friendsSeaFrame",0,-9,0,0);uniform("friendsSeaAppearance",.35f,224,0,region==0?1f/3:1);
        uniform("friendsSeaRegion",0,0,-512,-512);uniform("friendsSeaPattern",0,0,0,0);uniform("friendsWaveClock",1.1f,2.2f,.37f,1.4f);
        uniform("friendsSeaDetail",0,0,0,0);
        double[] wavelength={56,38,27,18},angle={15,205,75,140};
        for(int i=0;i<4;i++)uniform("friendsWave"+i,(float)(Math.cos(Math.toRadians(angle[i]))*2*Math.PI/wavelength[i]),(float)(Math.sin(Math.toRadians(angle[i]))*2*Math.PI/wavelength[i]),0,amplitude/(i+1));
    }
    private static void fill(int red,int blue,int region){
        ByteBuffer pixels=BufferUtils.createByteBuffer(128*128*4);
        for(int i=0;i<128*128;i++)pixels.put((byte)red).put((byte)red).put((byte)blue).put((byte)region);
        pixels.flip();glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,128,128,0,GL_RGBA,GL_UNSIGNED_BYTE,pixels);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_NEAREST);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_NEAREST);
    }
    private static void coast(int layout){coast(layout,255);}
    private static void coast(int layout,int region){
        boolean[] blocked=new boolean[128*128];byte[] distance=new byte[128*128];
        for(int z=-64;z<64;z++)for(int x=-64;x<64;x++){
            boolean dry=layout==0?x<0:layout==1?x==0&&z==0:layout==2?x+z<0:x<0||x>=3;
            blocked[(z&127)*128+(x&127)]=dry;
        }
        IceEdges.distances(blocked,distance,-64,-64);
        ByteBuffer pixels=BufferUtils.createByteBuffer(128*128*4);
        for(int z=0;z<128;z++)for(int x=0;x<128;x++){
            int d=distance[((z+64)&127)*128+((x+64)&127)];
            pixels.put((byte)(blocked[z*128+x]?0:255)).put((byte)(d*255/IceEdges.REACH)).put((byte)255).put((byte)region);
        }
        pixels.flip();glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,128,128,0,GL_RGBA,GL_UNSIGNED_BYTE,pixels);
    }
    private static FloatBuffer render(int mode,int mesh,int width,int height){
        glBindFramebuffer(GL_FRAMEBUFFER,fbo);glViewport(0,0,width,height);value("mode",mode);value("mesh",mesh);
        int grid=(mode==0||mode==3||mode==4||mode==7||mode==9||mode==12)?(mesh==0?64:8):1;value("grid",grid);
        glDrawArrays(GL_TRIANGLES,0,grid*grid*6);FloatBuffer pixels=BufferUtils.createFloatBuffer(width*height*4);
        glReadPixels(0,0,width,height,GL_RGBA,GL_FLOAT,pixels);return pixels;
    }
    private static float[] field(float x,float z){glUniform2f(glGetUniformLocation(program,"point"),x,z);FloatBuffer buffer=render(2,0,1,1);return new float[]{buffer.get(0),buffer.get(1),buffer.get(2),buffer.get(3)};}
    private static void preview(Path path,float amplitude,int region)throws Exception{
        setup(amplitude,region);FloatBuffer pixels=render(1,2,WIDTH,HEIGHT);BufferedImage image=new BufferedImage(WIDTH,HEIGHT,BufferedImage.TYPE_INT_RGB);
        for(int y=0;y<HEIGHT;y++)for(int x=0;x<WIDTH;x++){int i=(y*WIDTH+x)*4;int r=channel(pixels.get(i)),g=channel(pixels.get(i+1)),b=channel(pixels.get(i+2));image.setRGB(x,HEIGHT-1-y,(r<<16)|(g<<8)|b);}
        ImageIO.write(image,"png",path.toFile());
    }
    private static float displaced(int buffer,float x,float y,float z){
        glUniform3f(glGetUniformLocation(program,"testInput"),x,y,z);
        glBindBufferBase(GL_TRANSFORM_FEEDBACK_BUFFER,0,buffer);
        glEnable(GL_RASTERIZER_DISCARD);glBeginTransformFeedback(GL_POINTS);glDrawArrays(GL_POINTS,0,1);glEndTransformFeedback();glDisable(GL_RASTERIZER_DISCARD);
        FloatBuffer pixels=BufferUtils.createFloatBuffer(4);glBindBuffer(GL_TRANSFORM_FEEDBACK_BUFFER,buffer);glGetBufferSubData(GL_TRANSFORM_FEEDBACK_BUFFER,0,pixels);
        lastShore=pixels.get(3);
        require(Math.abs(pixels.get(0)-x)<.00001f&&Math.abs(pixels.get(2)-z)<.00001f,"no sideways mesh motion");return pixels.get(1)-y;
    }
    private static void meshCheck(String shared){
        int original=program;
        int buffer=glGenBuffers();glBindBuffer(GL_TRANSFORM_FEEDBACK_BUFFER,buffer);glBufferData(GL_TRANSFORM_FEEDBACK_BUFFER,16L,GL_DYNAMIC_COPY);
        float[] near=null;
        for(boolean dh:new boolean[]{false,true}){
            String v="#version 150 compatibility\n#define OVERWORLD\n#define VERTEX_SHADER\n"+(dh?"#define DH_WATER\n":"")+shared+"\nuniform vec3 testInput;out vec4 testPosition;void main(){vec3 p=testInput;friendsMoveSea(p,1.0);testPosition=vec4(p,friendsProjectedShore(p.xz));gl_Position=vec4(0,0,0,1);}";
            int vertex=compile(GL_VERTEX_SHADER,v),fragment=compile(GL_FRAGMENT_SHADER,"#version 150 compatibility\nvoid main(){gl_FragColor=vec4(1);}");
            program=glCreateProgram();glAttachShader(program,vertex);glAttachShader(program,fragment);glTransformFeedbackVaryings(program,new CharSequence[]{"testPosition"},GL_INTERLEAVED_ATTRIBS);glLinkProgram(program);require(glGetProgrami(program,GL_LINK_STATUS)==GL_TRUE,glGetProgramInfoLog(program));glDeleteShader(vertex);glDeleteShader(fragment);
            setup(1.5f,255);float[] d={0,4,8,16,24,32,39,40,64,256,512};float[] values=new float[d.length];
            for(int i=0;i<d.length;i++){values[i]=displaced(buffer,d[i],-9.11f,d[i]*.25f);if(d[i]>=40)require(values[i]==0,"flat coarse geometry");}
            require(Math.abs(values[0])>.01f,"visible near geometry");
            if(!dh)near=values;else for(int i=0;i<d.length;i++)require(Math.abs(near[i]-values[i])<.00001f,"matched near/DH geometry");
            fill(255,255,0);require(Math.abs(displaced(buffer,0,-9.11f,0)*3-values[0])<.00001f,"inland height ratio");
            fill(0,255,255);require(displaced(buffer,0,-9.11f,0)==0,"land anchor");
            fill(255,0,255);require(displaced(buffer,0,-9.11f,0)==0,"obstacle/ice anchor");
            setup(2.4f,255);
            float[] open=new float[13];for(int i=0;i<open.length;i++)open[i]=displaced(buffer,i,-9.11f,0);
            uniform("friendsSeaAppearance",.35f,224,3,1);coast(0);float previous=0;
            for(int i=0;i<open.length;i++){
                float height=displaced(buffer,i,-9.11f,0);
                require(lastShore>=previous-.0001f&&lastShore-previous<.17f,"gradual coast gain");
                require(Math.abs(height-open[i]*lastShore)<.00003f,"coast scales displacement");
                if(i==0)require(lastShore==0&&height==0,"straight shore pinned");
                if(i==1)require(lastShore<.04f,"first wet block nearly flat");
                if(i==5)require(lastShore>.25f&&lastShore<.65f,"halfway shore gain");
                if(i>=11)require(lastShore>.999f,"open sea unchanged after shore fade");
                previous=lastShore;
            }
            coast(1);for(int x=0;x<=1;x++)for(int z=0;z<=1;z++)require(displaced(buffer,x,-9.11f,z)==0,"single block corners pinned");
            coast(2);for(int i=-5;i<=5;i++)require(displaced(buffer,i,-9.11f,-i)==0,"diagonal shore pinned");
            coast(3);for(int i=0;i<=3;i++){displaced(buffer,i,-9.11f,0);require(lastShore<.10f,"narrow channel remains quiet");}
            glDeleteProgram(program);
        }
        glDeleteBuffers(buffer);program=original;glUseProgram(program);
    }
    private static void meshBaselineCheck(String candidate,String baseline){
        int original=program;
        int buffer=glGenBuffers();glBindBuffer(GL_TRANSFORM_FEEDBACK_BUFFER,buffer);glBufferData(GL_TRANSFORM_FEEDBACK_BUFFER,16L,GL_DYNAMIC_COPY);
        for(boolean dh:new boolean[]{false,true}){
            java.util.List<Float> previous=new java.util.ArrayList<>();
            for(String shared:new String[]{baseline,candidate}){
                String v="#version 150 compatibility\n#define OVERWORLD\n#define VERTEX_SHADER\n"+(dh?"#define DH_WATER\n":"")+shared+"\nuniform vec3 testInput;uniform float testSky;out vec4 testPosition;void main(){vec3 p=testInput;friendsMoveSea(p,testSky);testPosition=vec4(p,friendsSeaBase.z);gl_Position=vec4(0,0,0,1);}";
                int vertex=compile(GL_VERTEX_SHADER,v),fragment=compile(GL_FRAGMENT_SHADER,"#version 150 compatibility\nvoid main(){gl_FragColor=vec4(1);}");
                program=glCreateProgram();glAttachShader(program,vertex);glAttachShader(program,fragment);glTransformFeedbackVaryings(program,new CharSequence[]{"testPosition"},GL_INTERLEAVED_ATTRIBS);glLinkProgram(program);require(glGetProgrami(program,GL_LINK_STATUS)==GL_TRUE,glGetProgramInfoLog(program));glDeleteShader(vertex);glDeleteShader(fragment);
                int i=0;
                for(int region:new int[]{0,255})for(int layout:new int[]{-1,0,1,2,3}){
                    setup(2.4f,region);if(layout>=0)coast(layout,region);uniform("friendsSeaAppearance",.35f,224,2,region==0?1f/3:1);
                    for(float sky:new float[]{.4f,.89f,1}){
                        glUniform1f(glGetUniformLocation(program,"testSky"),sky);
                        for(float x:new float[]{-3,-1,0,1,2,5,11,24,39,40,47}){
                            float y=displaced(buffer,x,-9.11f,0);
                            if(shared==baseline){previous.add(y);previous.add(lastShore);}else{require(Math.abs(previous.get(i)-y)<.00001f,"baseline vertex height");require(previous.get(i+1)==lastShore,"baseline water eligibility");}
                            i+=2;
                        }
                    }
                }
                glDeleteProgram(program);
            }
        }
        glDeleteBuffers(buffer);program=original;glUseProgram(program);
    }
    private static int channel(float c){return Math.max(0,Math.min(255,Math.round(c*255)));}
    public static void main(String[] args)throws Exception{
        String shared;
        try(InputStream in=ProjectedSeaCheck.class.getResourceAsStream("/friends-sea-projected.glsl")){if(in==null)throw new AssertionError("missing shader");shared=new String(in.readAllBytes(),StandardCharsets.UTF_8);}
        String makeup;
        try(InputStream in=ProjectedSeaCheck.class.getResourceAsStream("/friends-makeup-water.glsl")){if(in==null)throw new AssertionError("missing MakeUp adapter");makeup="\n#define FRIENDS_MAKEUP\n"+new String(in.readAllBytes(),StandardCharsets.UTF_8);}
        if(!glfwInit())throw new AssertionError("GLFW");glfwWindowHint(GLFW_VISIBLE,GLFW_FALSE);glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR,3);glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR,3);glfwWindowHint(GLFW_OPENGL_PROFILE,GLFW_OPENGL_COMPAT_PROFILE);
        long window=glfwCreateWindow(16,16,"Projected sea offline QA",0,0);if(window==0)throw new AssertionError("OpenGL context");
        try{
            glfwMakeContextCurrent(window);GL.createCapabilities();System.out.println(glGetString(GL_VERSION));
            String vertex="""
                #version 150 compatibility
                noperspective out vec2 uv;
                out vec3 rasterPosition;
                out vec4 friendsSeaSurface;
                out vec3 friendsSeaBase;
                out float friendsIceDamping;
                uniform int mode,mesh,grid;
                uniform vec4 friendsSeaFrame;
                void main(){
                    int cell=gl_VertexID/6,corner=gl_VertexID%6;
                    ivec2 offset=corner==0?ivec2(0,0):corner==1||corner==4?ivec2(1,0):corner==2||corner==3?ivec2(0,1):ivec2(1,1);
                    // Triangle order is 00, 10, 01 and 01, 10, 11.
                    uv=vec2(ivec2(cell%grid,cell/grid)+offset)/float(grid);
                    vec2 ndc=uv*2.0-1.0;
                    vec3 ray=normalize(vec3((uv.x-.5)*1.72,-.04-uv.y*.78,1));
                    float t=(friendsSeaFrame.y-.11)/ray.y;
                    float fine=1.0+.06*cos(uv.x*57.0)*sin(uv.y*43.0);
                    float coarse=1.0+.14*cos(uv.x*9.0)*sin(uv.y*7.0);
                    rasterPosition=ray*t*(mesh==0?fine:coarse);
                    float w=(mode==0||mode==3||mode==4||mode==7||mode==9||mode==12)?rasterPosition.z:1.0;
                    friendsSeaSurface=vec4(0,0,0,1);friendsSeaBase=vec3((mode==4||mode==7||mode==9||mode==12)?vec2(100):(mode==5||mode==10)?vec2(7,9):vec2(0),1);friendsIceDamping=1;
                    if(mode==14)friendsSeaBase.xy=ndc*60.0;
                    gl_Position=vec4(ndc*w,(mesh==0?.3:.8)*w,w);
                }
                """;
            // Compare against the original unconditional sample across the *whole*
            // transition. The two constant-position checks only cover its endpoints.
            String blendTest="""
                    if(mode==14){
                        vec2 p=friendsSeaBase.xy,detail,farDetail;
                        float fp=max(0.02,max(length(dFdx(p)),length(dFdy(p))));
                        vec2 actual=friendsGeometrySurface(rasterPosition,detail).xy;
                        vec2 projected=friendsProjectedSurface(rasterPosition,farDetail).xy;
                        float gain=friendsProjectedGain(p);
                        float weight=1.0-smoothstep(22.0,40.0,max(abs(p.x),abs(p.y)));
                        vec2 slope=friendsProjectedHeight(p,max(1.0,fp)).yz+friendsFineRipple(p,max(1.0,fp));
                        result=vec4(actual-mix(projected,slope*gain,weight),
                                    detail-mix(farDetail,friendsOpticalRipple(p,fp,gain),weight));
                        return;
                    }
                """;
            String fragment="#version 150 compatibility\n#define OVERWORLD\n#define FRAGMENT_SHADER\n"+shared+makeup+"""
                noperspective in vec2 uv;
                in vec3 rasterPosition;
                uniform int mode,mesh;
                uniform vec2 point;
                uniform sampler2D nativeTexture;
                uniform vec4 nativeBump;
                out vec4 result;
                void main(){
                """+blendTest+"""
                    if(mode==2){result=friendsProjectedHeight(point,1.0);return;}
                    if(mode==3){vec2 ripple;vec4 macro=friendsProjectedSurface(rasterPosition,ripple);result=vec4(ripple,macro.xy);return;}
                    if(mode==4){vec2 ripple;vec4 macro=friendsGeometrySurface(rasterPosition,ripple);result=vec4(ripple,macro.xy);return;}
                    if(mode==5){vec2 ripple;vec4 macro=friendsGeometrySurface(rasterPosition,ripple);vec2 p=friendsSeaBase.xy;float gain=friendsProjectedGain(p);vec2 expected=(friendsProjectedHeight(p,1.0).yz+friendsFineRipple(p,1.0))*gain;result=vec4(macro.xy-expected,ripple-friendsOpticalRipple(p,0.02,gain));return;}
                    if(mode==6){result=vec4(friendsRainRipple(point,0.02),friendsRainRipple(point,0.5));return;}
                    if(mode==7){vec2 p=friendsMaterialPoint(rasterPosition);float fp=max(0.02,max(length(dFdx(p)),length(dFdy(p))));result=vec4(friendsNativeWaterDetail(nativeTexture,p*0.096,vec2(.1,.2),fp,nativeBump,friendsProjectedGain(p),0.4),0,1);return;}
                    if(mode==8){result=vec4(friendsNativeWaterDetail(nativeTexture,point,vec2(.1,.2),.02,nativeBump,1.0,.4),friendsNativeWaterDetail(nativeTexture,point,vec2(.1,.2),6.0,nativeBump,1.0,.4));return;}
                    if(mode==9){vec2 p;float fp;result=friendsMakeupSurface(rasterPosition,p,fp);return;}
                    if(mode==10){vec2 p;float fp;vec4 shape=friendsMakeupSurface(rasterPosition,p,fp);vec2 expected=friendsProjectedHeight(friendsSeaBase.xy,max(1.0,fp)).yz*friendsProjectedGain(friendsSeaBase.xy);result=vec4(shape.xy-expected,p-friendsSeaBase.xy);return;}
                    if(mode==11){vec3 ray=friendsMakeupSafeRay(vec3(point.x,point.y,1),vec3(0,1,0));result=vec4(ray.y,length(ray),float(friendsMakeupBelowPlane(vec2(.5,.2),.5,mat4(1),mat4(1))),float(friendsMakeupBelowPlane(vec2(.5,.8),.5,mat4(1),mat4(1))));return;}
                    if(mode==12){vec2 p;float fp;vec4 shape=friendsMakeupSurface(rasterPosition,p,fp);result=vec4(friendsMakeupRipple(nativeTexture,p,144.0,fp,length(friendsSeaBase.xy),.2,nativeBump.x,shape.z),0,1);return;}
                    if(mode==13){result=vec4(friendsMakeupRipple(nativeTexture,point,144,.02,0,.2,nativeBump.x,1),friendsMakeupRipple(nativeTexture,point,144,6,0,.2,nativeBump.x,1));return;}
                    if(mode==0){result=friendsProjectedSurface(rasterPosition);return;}
                    float elevation=mode==0?-0.04-uv.y*0.78:uv.y*0.60-0.44;
                    vec3 ray=normalize(vec3((uv.x-0.5)*1.72,elevation,1));
                    if(ray.y>=0.0){float sky=pow(max(ray.y,0.0),0.5);result=vec4(mix(vec3(.48,.60,.69),vec3(.11,.28,.48),sky),1);return;}
                    float t=(friendsSeaFrame.y-0.11)/ray.y;
                    float fine=1.0+0.06*cos(uv.x*57.0)*sin(uv.y*43.0);
                    float coarse=1.0+0.14*cos(floor(uv.x*9.0))*sin(floor(uv.y*7.0));
                    float displacement=mesh==0?fine:mesh==1?coarse:uv.x<0.5?fine:coarse;
                    vec4 shape=friendsProjectedSurface(ray*t*displacement);

                    vec3 n=normalize(vec3(-shape.x,1,-shape.y));
                    vec3 reflected=reflect(ray,n);
                    float fresnel=0.025+0.975*pow(1.0-clamp(dot(-ray,n),0,1),5.0);
                    vec3 sky=mix(vec3(.56,.69,.79),vec3(.16,.36,.55),sqrt(clamp(reflected.y,0,1)));
                    float glint=pow(max(0.0,dot(reflected,normalize(vec3(-0.4,.45,.8)))),90.0);
                    vec3 water=vec3(.035,.145,.19)*(0.65+0.35*max(0.0,dot(n,normalize(vec3(-.4,.7,-.3)))));
                    vec3 color=mix(water,sky,fresnel)+vec3(1,.83,.56)*glint*0.33;
                    color=mix(color,vec3(.82,.87,.90),shape.z);
                    color=mix(color,vec3(.48,.60,.69),1.0-exp(-t/630.0));
                    result=vec4(color,1);
                }
                """;
            int v=compile(GL_VERTEX_SHADER,vertex),f=compile(GL_FRAGMENT_SHADER,fragment);program=glCreateProgram();glAttachShader(program,v);glAttachShader(program,f);glLinkProgram(program);require(glGetProgrami(program,GL_LINK_STATUS)==GL_TRUE,glGetProgramInfoLog(program));glDeleteShader(v);glDeleteShader(f);
            vao=glGenVertexArrays();glBindVertexArray(vao);shore=glGenTextures();output=glGenTextures();glBindTexture(GL_TEXTURE_2D,output);glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA32F,WIDTH,HEIGHT,0,GL_RGBA,GL_FLOAT,(ByteBuffer)null);fbo=glGenFramebuffers();glBindFramebuffer(GL_FRAMEBUFFER,fbo);glFramebufferTexture2D(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,output,0);require(glCheckFramebufferStatus(GL_FRAMEBUFFER)==GL_FRAMEBUFFER_COMPLETE,"framebuffer");
            int candidate=program;
            String old;
            try(var jar=new java.util.zip.ZipFile(args.length>1?args[1]:"artifacts/friends-maritime-weather-1.4.6.jar");var in=jar.getInputStream(jar.getEntry("friends-sea-projected.glsl"))){old=new String(in.readAllBytes(),StandardCharsets.UTF_8);}
            String oldFragment=fragment.replace(blendTest,"").replace(shared,old).replace(makeup,"").replace("if(mode==3){vec2 ripple;vec4 macro=friendsProjectedSurface(rasterPosition,ripple);result=vec4(ripple,macro.xy);return;}","").replaceAll("(?m)^\\s*if\\(mode==(?:[456789]|1[0-3])\\).*\\R","");
            v=compile(GL_VERTEX_SHADER,vertex);f=compile(GL_FRAGMENT_SHADER,oldFragment);int baseline=glCreateProgram();glAttachShader(baseline,v);glAttachShader(baseline,f);glLinkProgram(baseline);require(glGetProgrami(baseline,GL_LINK_STATUS)==GL_TRUE,glGetProgramInfoLog(baseline));glDeleteShader(v);glDeleteShader(f);
            for(float amp:new float[]{.12f,.8f,2.4f})for(int region:new int[]{0,255})for(boolean hasCoast:new boolean[]{false,true}){
                program=baseline;setup(amp,region);if(hasCoast)coast(0,region);FloatBuffer oldPixels=render(0,0,WIDTH,HEIGHT);
                program=candidate;setup(amp,region);if(hasCoast)coast(0,region);uniform("friendsSeaAppearance",.35f,224,2,region==0?1f/3:1);
                FloatBuffer newPixels=render(0,0,WIDTH,HEIGHT),dhPixels=render(0,1,WIDTH,HEIGHT);
                float diff=0,dhDiff=0;
                for(int i=0;i<newPixels.capacity();i++){diff=Math.max(diff,Math.abs(oldPixels.get(i)-newPixels.get(i)));dhDiff=Math.max(dhDiff,Math.abs(newPixels.get(i)-dhPixels.get(i)));}
                require(diff<.00001f,"accepted macro surface regression "+diff);require(dhDiff<.002f,"near/DH macro difference "+dhDiff);
                FloatBuffer ripple=render(3,0,WIDTH,HEIGHT),rippleDh=render(3,1,WIDTH,HEIGHT);float max=0,rippleDiff=0;double sum=0;int count=0;
                for(int i=0;i<ripple.capacity();i++)rippleDiff=Math.max(rippleDiff,Math.abs(ripple.get(i)-rippleDh.get(i)));
                require(rippleDiff<.002f,"near/DH detail difference "+rippleDiff);
                FloatBuffer far=render(4,1,WIDTH,HEIGHT),near=render(5,0,1,1);float farDiff=0;
                for(int i=0;i<far.capacity();i++)farDiff=Math.max(farDiff,Math.abs(far.get(i)-rippleDh.get(i)));
                require(farDiff<.00001f,"far geometry blend changed projection "+farDiff);
                for(int i=0;i<4;i++)require(Math.abs(near.get(i))<.00001f,"near base-position slope or ripple mismatch");
                for(int i=0;i<ripple.capacity();i+=4){float mag=(float)Math.hypot(ripple.get(i),ripple.get(i+1));max=Math.max(max,mag);if(mag>.01){sum+=mag*mag;count++;}}
                require(max<=.221f&&max>.02f&&count>1000,"visible bounded ripple");
                System.out.printf("Macro delta %.8f DH %.8f ripple max %.4f rms %.4f pixels %d%n",diff,dhDiff,max,Math.sqrt(sum/count),count);
                uniform("friendsSeaAppearance",.35f,224,0,region==0?1f/3:1);FloatBuffer off=render(3,0,WIDTH,HEIGHT);for(int i=0;i<off.capacity();i+=4)if(off.get(i)!=0||off.get(i+1)!=0)throw new AssertionError("ripple off");
            }
            glDeleteProgram(baseline);program=candidate;meshBaselineCheck(shared,old);
            setup(1.4f,255);uniform("friendsSeaAppearance",.35f,224,3,1);
            uniform("friendsSeaDetail",1,12.25f,0,0);
            FloatBuffer wet=render(3,0,WIDTH,HEIGHT),wetDh=render(3,1,WIDTH,HEIGHT);float rainDiff=0;
            for(int i=0;i<wet.capacity();i++)rainDiff=Math.max(rainDiff,Math.abs(wet.get(i)-wetDh.get(i)));
            require(rainDiff<.002f,"rain detail near/DH mismatch "+rainDiff);
            int visibleDrops=0;
            for(int i=0;i<240;i++){
                float x=(i%20)*.093f,z=(i/20)*.177f;
                glUniform2f(glGetUniformLocation(program,"point"),x,z);
                uniform("friendsSeaDetail",1,12.25f,0,0);
                FloatBuffer rain=render(6,0,1,1);
                float magnitude=(float)Math.hypot(rain.get(0),rain.get(1));
                require(magnitude<=.131f&&rain.get(2)==0&&rain.get(3)==0,"bounded antialiased rainfall");
                if(magnitude>.01f)visibleDrops++;
                uniform("friendsSeaDetail",0,12.25f,0,0);
                FloatBuffer dry=render(6,0,1,1);
                require(dry.get(0)==0&&dry.get(1)==0,"no rings in dry weather");
                uniform("friendsSeaDetail",1,268.25f,0,0);
                FloatBuffer wrapped=render(6,0,1,1);
                require(Math.abs(wrapped.get(0)-rain.get(0))<.00001f&&Math.abs(wrapped.get(1)-rain.get(1))<.00001f,"rain clock wraps cleanly");
            }
            require(visibleDrops>5,"visible rain ring slopes");
            if(args.length>2){
                BufferedImage normalTexture;
                try(var pack=new java.util.zip.ZipFile(args[2]);var input=pack.getInputStream(pack.getEntry("shaders/lib/textures/cloud-water.png"))){normalTexture=ImageIO.read(input);}
                ByteBuffer texels=BufferUtils.createByteBuffer(normalTexture.getWidth()*normalTexture.getHeight()*4);
                for(int y=0;y<normalTexture.getHeight();y++)for(int x=0;x<normalTexture.getWidth();x++){int rgba=normalTexture.getRGB(x,y);texels.put((byte)(rgba>>16)).put((byte)(rgba>>8)).put((byte)rgba).put((byte)(rgba>>24));}
                texels.flip();glActiveTexture(GL_TEXTURE1);int texture=glGenTextures();glBindTexture(GL_TEXTURE_2D,texture);
                glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,normalTexture.getWidth(),normalTexture.getHeight(),0,GL_RGBA,GL_UNSIGNED_BYTE,texels);
                glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
                setup(2.4f,255);value("nativeTexture",1);uniform("nativeBump",1.4f,1.4f,2,1.5f);
                FloatBuffer nativeNear=render(7,0,WIDTH,HEIGHT),nativeDh=render(7,1,WIDTH,HEIGHT);
                float difference=0,max=0;double sum=0;
                for(int i=0;i<nativeNear.capacity();i+=4){
                    for(int j=0;j<2;j++)difference=Math.max(difference,Math.abs(nativeNear.get(i+j)-nativeDh.get(i+j)));
                    float slope=(float)Math.hypot(nativeNear.get(i),nativeNear.get(i+1));
                    max=Math.max(max,slope);sum+=slope*slope;
                }
                require(difference<.002f,"native normal detail agrees on DH projection");
                require(max<=.221f&&max>.05f,"native texture detail is visible and bounded");
                uniform("nativeBump",.05f,.05f,.05f,.05f);FloatBuffer low=render(7,0,WIDTH,HEIGHT);
                double lowSum=0;
                for(int i=0;i<low.capacity();i+=4)lowSum+=low.get(i)*low.get(i)+low.get(i+1)*low.get(i+1);
                require(sum>lowSum*100,"native bump settings control detail");
                uniform("nativeBump",5,5,5,2.5f);
                for(int i=0;i<120;i++){
                    glUniform2f(glGetUniformLocation(program,"point"),i*.037f,i*.071f);
                    FloatBuffer detail=render(8,0,1,1);
                    require(Math.hypot(detail.get(0),detail.get(1))<=.221&&detail.get(2)==0&&detail.get(3)==0,"native extreme settings remain bounded, distant texture fades");
                }
                System.out.printf("Native detail max %.4f, RMS %.4f, near/DH delta %.8f%n",max,Math.sqrt(sum/(WIDTH*HEIGHT)),difference);
                glDeleteTextures(texture);
            }
            if(args.length>3){
                BufferedImage normalTexture;
                try(var pack=new java.util.zip.ZipFile(args[3]);var input=pack.getInputStream(pack.getEntry("shaders/textures/water_256_RG_8bit.png"))){normalTexture=ImageIO.read(input);}
                ByteBuffer texels=BufferUtils.createByteBuffer(normalTexture.getWidth()*normalTexture.getHeight()*4);
                for(int y=0;y<normalTexture.getHeight();y++)for(int x=0;x<normalTexture.getWidth();x++){int rgba=normalTexture.getRGB(x,y);texels.put((byte)(rgba>>16)).put((byte)(rgba>>8)).put((byte)rgba).put((byte)(rgba>>24));}
                texels.flip();glActiveTexture(GL_TEXTURE1);int texture=glGenTextures();glBindTexture(GL_TEXTURE_2D,texture);
                glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,normalTexture.getWidth(),normalTexture.getHeight(),0,GL_RGBA,GL_UNSIGNED_BYTE,texels);
                glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
                for(float amp:new float[]{.12f,1.2f,2.4f})for(int region:new int[]{0,255}){
                    setup(amp,region);uniform("friendsSeaAppearance",.35f,224,3,region==0?1f/3:1);
                    FloatBuffer a=render(9,0,WIDTH,HEIGHT),b=render(9,1,WIDTH,HEIGHT);float delta=0;
                    for(int i=0;i<a.capacity();i++)delta=Math.max(delta,Math.abs(a.get(i)-b.get(i)));
                    require(delta<.002f,"MakeUp projected DH surface agreement "+delta);
                    FloatBuffer base=render(10,0,1,1);
                    for(int i=0;i<4;i++)require(Math.abs(base.get(i))<.00001f,"MakeUp near base geometry");
                }
                setup(2.4f,255);uniform("friendsSeaAppearance",.35f,224,3,1);value("nativeTexture",1);uniform("nativeBump",.9f,0,0,0);
                FloatBuffer a=render(12,0,WIDTH,HEIGHT),b=render(12,1,WIDTH,HEIGHT);float max=0,delta=0;double sum=0;
                for(int i=0;i<a.capacity();i+=4){float slope=(float)Math.hypot(a.get(i),a.get(i+1));max=Math.max(max,slope);sum+=slope*slope;for(int j=0;j<2;j++)delta=Math.max(delta,Math.abs(a.get(i+j)-b.get(i+j)));}
                require(delta<.002f&&max<=.181f&&max>.02f,"MakeUp native detail agreement and cap");
                uniform("nativeBump",7,0,0,0);FloatBuffer calm=render(12,0,WIDTH,HEIGHT);double calmSum=0;
                for(int i=0;i<calm.capacity();i+=4)calmSum+=calm.get(i)*calm.get(i)+calm.get(i+1)*calm.get(i+1);
                require(sum>calmSum*3,"MakeUp turbulence slider controls native optics");
                uniform("nativeBump",.5f,0,0,0);uniform("friendsSeaFrame",0,0,0,0);
                for(int i=0;i<120;i++){
                    glUniform2f(glGetUniformLocation(program,"point"),i*.037f,i*.071f-4.0f);
                    FloatBuffer detail=render(13,0,1,1);require(Math.hypot(detail.get(0),detail.get(1))<=.181&&detail.get(2)==0&&detail.get(3)==0,"MakeUp detail bound/footprint fade");
                    FloatBuffer ray=render(11,0,1,1);require(ray.get(0)>.02f&&Math.abs(ray.get(1)-1)<.00001f&&ray.get(2)==1&&ray.get(3)==0,"MakeUp reflection hemisphere and below-plane depth rejection");
                }
                System.out.printf("MakeUp native max %.4f, RMS %.4f, near/DH delta %.8f%n",max,Math.sqrt(sum/(WIDTH*HEIGHT)),delta);
                glDeleteTextures(texture);
            }
            for(int layout : new int[]{0,1,3})for(int rain=0;rain<=1;rain++){
                setup(.8f,255);coast(layout);
                uniform("friendsSeaAppearance",.35f,224,3,1);
                uniform("friendsSeaDetail",rain,12.25f,0,0);
                FloatBuffer delta=render(14,0,WIDTH,HEIGHT);
                float worst=0;
                for(int i=0;i<delta.capacity();i++)worst=Math.max(worst,Math.abs(delta.get(i)));
                require(worst<.00005f,"near/projected blend: "+layout+"/"+rain+" delta "+worst);
            }
            setup(1.4f,255);java.util.Random rng=new java.util.Random(43);
            for(int i=0;i<185;i++){float x=rng.nextFloat()*400-200,z=rng.nextFloat()*400-200;float[] a=field(x,z);float dx=(field(x+.02f,z)[0]-field(x-.02f,z)[0])/.04f;float dz=(field(x,z+.02f)[0]-field(x,z-.02f)[0])/.04f;require(Math.abs(dx-a[1])<.003f&&Math.abs(dz-a[2])<.003f,"wavelet derivative");}
            for(int i=-4;i<=4;i++){float[] a=field(i*32-.001f,15.1f),b=field(i*32+.001f,15.1f);require(Math.abs(a[0]-b[0])<.003f&&Math.abs(a[1]-b[1])<.003f&&Math.abs(a[2]-b[2])<.003f,"cell boundary");}
            int changes=0;for(int i=0;i<100;i++){float x=rng.nextFloat()*200,z=rng.nextFloat()*200;if(Math.abs(field(x,z)[0]-field(x+64,z)[0])>.05f)changes++;}require(changes>80,"non-repeating cells");
            meshCheck(shared);
            if(args.length>0){Path out=Path.of(args[0]);preview(out.resolve("projected-storm.png"),2.4f,255);preview(out.resolve("projected-calm.png"),.65f,255);}
            System.out.println("PASS "+checks+" rendered near/DH, finite pixel, derivative, continuity and packet tests; synthetic preview only");
        }finally{glfwDestroyWindow(window);glfwTerminate();}
    }
}
