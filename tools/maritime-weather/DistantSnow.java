package friends.maritime;

import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.concurrent.atomic.AtomicReferenceArray;
import net.antopfr.advancedweather.client.frost.GroundCover;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import com.mojang.blaze3d.platform.GlStateManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

/** Fixed-size metadata atlas populated by DH's existing render conversion workers.
 * No chunk access or database scan. Worker generations never cross world changes. */
public final class DistantSnow {
    public static final int SIZE=256, LAYERS=3, WIDTH=SIZE*LAYERS;
    public record Cell(int x,int z,int height,Holder<Biome> biome,int width,int score) {}
    public static final class Atlas {
        public final ClientLevel level;
        public final int[] scales;
        public final AtomicReferenceArray<Cell> cells=new AtomicReferenceArray<>(SIZE*SIZE*LAYERS);
        public volatile int centerX,centerZ;
        public Atlas(ClientLevel level,int outer) { this.level=level; scales=new int[]{16,64,outer}; }
        public void capture(int x,int z,int width,int height,Holder<Biome> biome) {
            for(int layer=0;layer<LAYERS;layer++) {
                int scale=scales[layer];
                // A coarse DH column represents an area, not just its lower corner.
                int minX=Math.floorDiv(x,scale),maxX=Math.floorDiv(x+width-1,scale);
                int minZ=Math.floorDiv(z,scale),maxZ=Math.floorDiv(z+width-1,scale);
                int cx=Math.floorDiv(centerX,scale),cz=Math.floorDiv(centerZ,scale);
                minX=Math.max(minX,cx-127); maxX=Math.min(maxX,cx+127);
                minZ=Math.max(minZ,cz-127); maxZ=Math.min(maxZ,cz+127);
                for(int gz=minZ;gz<=maxZ;gz++) for(int gx=minX;gx<=maxX;gx++) {
                    int at=index(layer,gx,gz);
                    int score=Math.abs(x+width/2-(gx*scale+scale/2))+Math.abs(z+width/2-(gz*scale+scale/2));
                    var next=new Cell(gx,gz,height,biome,width,score);
                    for(;;) {
                        var old=cells.get(at);
                        if(old!=null && old.x==gx && old.z==gz &&
                            (old.width<width || old.width==width && old.score<score)) break;
                        if(cells.compareAndSet(at,old,next)) break;
                    }
                }
            }
        }
    }
    public static volatile Atlas active;
    private static Atlas uploaded;
    private static FloatBuffer pixels;
    private static int texture;
    private static long lastUpload;
    public static int index(int layer,int x,int z) { return ((z&255)*WIDTH+layer*SIZE+(x&255)); }
    public static int textureId() { return texture; }
    public static boolean ready() { return active!=null && uploaded==active; }
    public static void register(net.irisshaders.iris.gl.uniform.UniformHolder holder) {
        var perFrame=net.irisshaders.iris.gl.uniform.UniformUpdateFrequency.PER_FRAME;
        holder.uniform1f(perFrame,"friendsDistantSnowReady",()->ready()?1f:0f);
        holder.uniform3f(perFrame,"friendsDistantSnowScale",()-> {
            var value=active; return value==null?new org.joml.Vector3f(16,64,256):
                new org.joml.Vector3f(value.scales[0],value.scales[1],value.scales[2]);
        });
    }
    public static void upload(float partial) {
        var atlas=active; if(atlas==null) return;
        long now=System.nanoTime();
        if(uploaded==atlas && now-lastUpload<1_000_000_000L) return;
        if(pixels==null) pixels=MemoryUtil.memAllocFloat(WIDTH*SIZE*4);
        var amounts=new HashMap<Holder<Biome>,Float>();
        float clock=GroundCover.snowClock(partial);
        for(int i=0;i<atlas.cells.length();i++) {
            var cell=atlas.cells.get(i); int at=i*4;
            if(cell==null) { pixels.put(at,Float.MAX_VALUE).put(at+1,Float.MAX_VALUE).put(at+2,0).put(at+3,0); continue; }
            float snow=amounts.computeIfAbsent(cell.biome,b->{ var glide=GroundCover.glideOf(b); return glide.base()+glide.pace()*clock; });
            pixels.put(at,cell.x).put(at+1,cell.z).put(at+2,Float.isFinite(snow)?Math.clamp(snow,0f,1f):0f).put(at+3,cell.height);
        }
        int bound=GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D),pbo=GL11.glGetInteger(GL21.GL_PIXEL_UNPACK_BUFFER_BINDING);
        int[] names={GL11.GL_UNPACK_ROW_LENGTH,GL11.GL_UNPACK_SKIP_ROWS,GL11.GL_UNPACK_SKIP_PIXELS,GL11.GL_UNPACK_ALIGNMENT};
        int[] kept=new int[names.length]; for(int i=0;i<names.length;i++) kept[i]=GL11.glGetInteger(names[i]);
        try {
            GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER,0);
            for(int i=0;i<names.length;i++) GlStateManager._pixelStore(names[i],i==3?4:0);
            if(texture==0) {
                texture=GL11.glGenTextures(); GL11.glBindTexture(GL11.GL_TEXTURE_2D,texture);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MIN_FILTER,GL11.GL_NEAREST);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MAG_FILTER,GL11.GL_NEAREST);
                GL11.glTexImage2D(GL11.GL_TEXTURE_2D,0,GL30.GL_RGBA32F,WIDTH,SIZE,0,GL11.GL_RGBA,GL11.GL_FLOAT,(FloatBuffer)null);
            } else GL11.glBindTexture(GL11.GL_TEXTURE_2D,texture);
            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D,0,0,0,WIDTH,SIZE,GL11.GL_RGBA,GL11.GL_FLOAT,pixels);
            uploaded=atlas; lastUpload=now;
        } finally {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D,bound); GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER,pbo);
            for(int i=0;i<names.length;i++) GlStateManager._pixelStore(names[i],kept[i]);
        }
    }
}
