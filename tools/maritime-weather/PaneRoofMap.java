package friends.maritime;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import com.mojang.blaze3d.platform.GlStateManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

/** Detail only for partial glass encountered by AW's existing roof scan; no extra world scan. */
public final class PaneRoofMap {
    private static final int SIZE=256, WIDTH=SIZE*5;
    private static FloatBuffer pixels;
    private static int texture;
    private static ClientLevel level;
    private static int x,z;
    private static float bottom,top;
    private static final ArrayList<AABB> rectangles=new ArrayList<>();
    private static boolean overflow;

    public static int textureId() { return texture; }
    public static void begin(ClientLevel world,int columnX,int columnZ) {
        if (pixels==null) pixels=MemoryUtil.memCallocFloat(WIDTH*SIZE*4);
        level=world; x=columnX; z=columnZ;
        rectangles.clear(); bottom=Float.POSITIVE_INFINITY; top=Float.NEGATIVE_INFINITY; overflow=false;
    }
    public static void capture(BlockState state,BlockPos pos) {
        if (!GlassSnow.glass(state)) return;
        captureBoxes(state.getShape(level,pos).toAabbs(),pos.getY());
    }
    private static void captureBoxes(java.util.List<AABB> boxes,int y) {
        if (boxes.isEmpty()) return;
        for(var box:boxes) if(box.minX<=0 && box.maxX>=1 && box.minZ<=0 && box.maxZ>=1) return;
        bottom=Math.min(bottom,y); top=Math.max(top,y+1);
        for(var box:boxes) {
            var rectangle=new AABB(box.minX,0,box.minZ,box.maxX,1,box.maxZ);
            if(rectangles.contains(rectangle)) continue;
            if(rectangles.size()==4) { overflow=true; return; }
            rectangles.add(rectangle);
        }
    }
    public static void finish() {
        boolean valid=!overflow && !rectangles.isEmpty();
        put(0,Math.floorDiv(x,SIZE),Math.floorDiv(z,SIZE),valid?bottom:0,valid?top:0);
        for(int i=0;i<4;i++) {
            if(valid && i<rectangles.size()) {
                var b=rectangles.get(i);
                put(i+1,(float)b.minX,(float)b.minZ,(float)b.maxX,(float)b.maxZ);
            } else put(i+1,0,0,0,0);
        }
        level=null;
    }
    private static void put(int layer,float a,float b,float c,float d) {
        int at=((z&255)*WIDTH+(x&255)+layer*SIZE)*4;
        pixels.put(at,a).put(at+1,b).put(at+2,c).put(at+3,d);
    }
    public static void upload(int first,int count) {
        if(pixels==null) pixels=MemoryUtil.memCallocFloat(WIDTH*SIZE*4);
        if(count==SIZE) for(int i=0;i<pixels.capacity();i++) pixels.put(i,0);
        int bound=GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        int pbo=GL11.glGetInteger(GL21.GL_PIXEL_UNPACK_BUFFER_BINDING);
        int[] names={GL11.GL_UNPACK_ROW_LENGTH,GL11.GL_UNPACK_SKIP_ROWS,GL11.GL_UNPACK_SKIP_PIXELS,GL11.GL_UNPACK_ALIGNMENT};
        int[] kept=new int[names.length];
        for(int i=0;i<names.length;i++) kept[i]=GL11.glGetInteger(names[i]);
        try {
            GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER,0);
            for(int i=0;i<names.length;i++) GlStateManager._pixelStore(names[i],i==3?4:0);
            if(texture==0) {
                texture=GL11.glGenTextures();
                GL11.glBindTexture(GL11.GL_TEXTURE_2D,texture);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MIN_FILTER,GL11.GL_NEAREST);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MAG_FILTER,GL11.GL_NEAREST);
                GL11.glTexImage2D(GL11.GL_TEXTURE_2D,0,GL30.GL_RGBA32F,WIDTH,SIZE,0,GL11.GL_RGBA,GL11.GL_FLOAT,(FloatBuffer)null);
            } else GL11.glBindTexture(GL11.GL_TEXTURE_2D,texture);
            pixels.position(first*WIDTH*4).limit((first+count)*WIDTH*4);
            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D,0,0,first,WIDTH,count,GL11.GL_RGBA,GL11.GL_FLOAT,pixels);
        } finally {
            pixels.clear();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D,bound);
            GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER,pbo);
            for(int i=0;i<names.length;i++) GlStateManager._pixelStore(names[i],kept[i]);
        }
    }
    public static void bind() {
        int active=GlStateManager._getActiveTexture();
        org.lwjgl.opengl.GL13.glActiveTexture(org.lwjgl.opengl.GL13.GL_TEXTURE0+14);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D,texture);
        org.lwjgl.opengl.GL13.glActiveTexture(active);
        net.antopfr.advancedweather.client.render.TerrainUniforms.setInt("AwPaneMap",14);
        net.antopfr.advancedweather.client.render.TerrainUniforms.set("AwPaneReady",texture==0?0f:1f);
    }
}
