package friends.maritime;

import com.mojang.blaze3d.vertex.*;
import net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Sable Waves 3.0 draws position, optional UV, then RGBA for each quad corner. */
public final class WaveBatch implements VertexConsumer {
    private static final int CAPACITY=1024;
    private final ByteBuffer bytes=ByteBuffer.allocateDirect(CAPACITY*24).order(ByteOrder.nativeOrder());
    private final Vector3f point=new Vector3f();
    private VertexBufferWriter writer;
    private VertexFormat format;
    private int count;

    private final Corner[] corners=new Corner[2*289];
    private long pass;
    private int rgba;
    private boolean verify;
    private boolean logged;

    /** Only shading is shared. Each face has its own UVs and vertex order. */
    public static final class Corner {
        private long pass;
        private double x,y,z,height,shore,fade,memory;
        private int tint,opacity;
        public int rgba,foam;
    }

    public Corner find(int ix,int iz,double x,double y,double z,double height,double shore,
                       double fade,double memory,int tint,int opacity){
        if(writer==null || ix<0 || ix>288)return null;
        int slot=ix*2+(iz&1);
        Corner c=corners[slot];
        if(c==null)corners[slot]=c=new Corner();
        if(c.pass==pass && c.x==x && c.y==y && c.z==z && c.height==height && c.shore==shore
            && c.fade==fade && c.memory==memory && c.tint==tint && c.opacity==opacity)return c;
        c.pass=pass;
        c.x=x;c.y=y;c.z=z;c.height=height;c.shore=shore;c.fade=fade;c.memory=memory;
        c.tint=tint;c.opacity=opacity;
        return null;
    }
    public boolean verify(){return verify;}
    public void remember(int ix,int iz,int foam,Corner expected){
        if(writer==null || ix<0 || ix>288)return;
        if(expected!=null){
            if(expected.rgba!=rgba || expected.foam!=foam)throw new IllegalStateException("Wave corner mismatch");
            if(!logged){logged=true;com.mojang.logging.LogUtils.getLogger().info("Wave corner validation active");}
        }
        Corner c=corners[ix*2+(iz&1)];
        c.rgba=rgba;c.foam=foam;
    }

    public void begin(BufferBuilder target,VertexFormat f,boolean allowed) {
        bytes.clear();
        count=0;
        writer=null;
        pass++;
        verify=Boolean.getBoolean("friends.verifyWaveCorners");
        if(!allowed || Boolean.getBoolean("friends.simpleWaveVertices"))return;
        boolean uv=f==DefaultVertexFormat.POSITION_TEX_COLOR;
        if(!uv && f!=DefaultVertexFormat.POSITION_COLOR)return;
        if(f.getVertexSize()!=(uv?24:16) || f.getOffset(VertexFormatElement.POSITION)!=0
            || f.getOffset(VertexFormatElement.COLOR)!=(uv?20:12)
            || (uv && f.getOffset(VertexFormatElement.UV0)!=12))return;
        format=f;
        writer=VertexBufferWriter.tryOf(target,f);
    }

    public VertexConsumer vertex(BufferBuilder target,Matrix4f pose,float x,float y,float z) {
        if(writer==null)return target.addVertex(pose,x,y,z);
        pose.transformPosition(x,y,z,point);
        return addVertex(point.x,point.y,point.z);
    }
    @Override public VertexConsumer addVertex(float x,float y,float z) {
        bytes.putFloat(x).putFloat(y).putFloat(z);
        return this;
    }
    @Override public VertexConsumer setUv(float u,float v) {
        bytes.putFloat(u).putFloat(v);
        return this;
    }
    @Override public VertexConsumer setColor(int r,int g,int b,int a) {
        rgba=((r&255)<<24)|((g&255)<<16)|((b&255)<<8)|(a&255);
        bytes.put((byte)r).put((byte)g).put((byte)b).put((byte)a);
        if(++count==CAPACITY)flush();
        return this;
    }
    private void flush() {
        if(count==0)return;
        if(bytes.position()!=count*format.getVertexSize())throw new IllegalStateException("Unexpected Sable wave vertex layout");
        bytes.flip();
        try(MemoryStack stack=MemoryStack.stackPush()) {
            writer.sodium$push(stack,MemoryUtil.memAddress(bytes),count,format);
        }
        bytes.clear();
        count=0;
    }
    public void finish() {
        flush();
        writer=null;
    }
    @Override public VertexConsumer setUv1(int u,int v){throw new UnsupportedOperationException();}
    @Override public VertexConsumer setUv2(int u,int v){throw new UnsupportedOperationException();}
    @Override public VertexConsumer setNormal(float x,float y,float z){throw new UnsupportedOperationException();}
}
