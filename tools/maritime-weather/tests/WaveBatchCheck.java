package friends.maritime;

import com.mojang.blaze3d.vertex.*;
import net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import java.nio.ByteBuffer;
import java.util.Random;

/** Compare packed bytes against a vanilla builder, including full and partial batches. */
public class WaveBatchCheck {
    static final class Sink extends BufferBuilder implements VertexBufferWriter {
        final ByteBuffer output=ByteBuffer.allocate(4096*24);
        int calls;
        Sink(ByteBufferBuilder backing,VertexFormat f){super(backing,VertexFormat.Mode.QUADS,f);}
        public void sodium$push(MemoryStack stack,long address,int count,VertexFormat f){
            output.put(MemoryUtil.memByteBuffer(address,count*f.getVertexSize()));
            calls++;
        }
    }

    public static void main(String[] args) {
        WaveBatch batch=new WaveBatch();
        for(boolean textured:new boolean[]{false,true}){
            VertexFormat format=textured ? DefaultVertexFormat.POSITION_TEX_COLOR : DefaultVertexFormat.POSITION_COLOR;
            for(int count:new int[]{4,1024,1028,3072,4092}){
                try(var raw=new ByteBufferBuilder(4096*24);var storage=new ByteBufferBuilder(4096*24)){
                    var sink=new Sink(storage,format);
                    var vanilla=new BufferBuilder(raw,VertexFormat.Mode.QUADS,format);
                    batch.begin(sink,format,true);
                    Random rng=new Random(count);
                    Matrix4f pose=new Matrix4f().rotateXYZ(.23f,-1.7f,.5f).translate(1,2,-3);
                    for(int i=0;i<count;i++){
                        float x=rng.nextFloat(),y=rng.nextFloat(),z=rng.nextFloat();
                        var a=vanilla.addVertex(pose,x,y,z);
                        var b=batch.vertex(sink,pose,x,y,z);
                        if(textured){a.setUv(y,z);b.setUv(y,z);}
                        int rgba=rng.nextInt();
                        for(var v:new VertexConsumer[]{a,b})v.setColor(rgba>>>24,rgba>>>16&255,rgba>>>8&255,rgba&255);
                    }
                    batch.finish();
                    try(var mesh=vanilla.buildOrThrow()){
                        if(sink.calls!=(count+1023)/1024 || !mesh.vertexBuffer().equals(sink.output.flip()))
                            throw new AssertionError("format="+format+" count="+count+" calls="+sink.calls);
                    }
                }
            }
        }
        System.out.println("10 byte comparisons passed");
    }
}
