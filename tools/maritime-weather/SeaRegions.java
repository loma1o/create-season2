package friends.maritime;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.tags.BiomeTags;
import java.util.Arrays;
import java.util.Comparator;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/** Alpha of the existing 128-square shore texture: 8-block sea-biome cells.
 * Separate coordinate scale; RGB remains the original one-block shore/ice data. */
final class SeaRegions {
    private static final int COUNT=64*64;
    private static final int[] ORDER;
    static {
        Integer[] order=new Integer[COUNT];
        for(int i=0;i<COUNT;i++)order[i]=i;
        Arrays.sort(order,Comparator.comparingInt(i->{int x=(i&63)-32,z=(i>>6)-32;return x*x+z*z;}));
        ORDER=new int[COUNT];for(int i=0;i<COUNT;i++)ORDER[i]=order[i];
    }
    private final long[] keys=new long[COUNT], refreshed=new long[COUNT];
    private final LevelChunk[] chunks=new LevelChunk[COUNT];
    private boolean initialized;
    private int centerX,centerZ,cursor;
    void reset(){initialized=false;Arrays.fill(chunks,null);Arrays.fill(keys,Long.MIN_VALUE);}
    boolean update(ClientLevel world,int cx,int cz,int sea,NativeImage image) {
        boolean dirty=false;
        if(!initialized){
            for(int z=0;z<128;z++)for(int x=0;x<128;x++)
                image.setPixelRGBA(x,z,(image.getPixelRGBA(x,z)&0x00ffffff)|0x80000000);
            centerX=cx;centerZ=cz;cursor=0;initialized=true;dirty=true;
        }
        if(cx!=centerX||cz!=centerZ){
            // Clear newly entering slots before the shader can read wrapped old data.
            for(int dz=-32;dz<32;dz++)for(int dx=-32;dx<32;dx++){
                int x=cx+dx,z=cz+dz,slot=(x&63)+64*(z&63);
                long key=((long)x<<32)|Integer.toUnsignedLong(z);
                if(keys[slot]==key)continue;
                for(int iz=0;iz<2;iz++)for(int ix=0;ix<2;ix++){
                    int px=(x*2+ix)&127,pz=(z*2+iz)&127;
                    image.setPixelRGBA(px,pz,(image.getPixelRGBA(px,pz)&0x00ffffff)|0x80000000);
                }
                keys[slot]=Long.MIN_VALUE;chunks[slot]=null;dirty=true;
            }
            centerX=cx;centerZ=cz;
        }
        long tick=world.getGameTime();
        // Bounded queries of already loaded chunks; never request generation/loading.
        for(int budget=0;budget<128;budget++){
            // Keep the near cells current without starving the outer window while moving.
            int item;
            if(budget<32)item=ORDER[budget];
            else {item=ORDER[cursor];cursor=(cursor+1)&(COUNT-1);}
            int x=cx+(item&63)-32,z=cz+(item>>6)-32;
            int slot=(x&63)+64*(z&63);long key=((long)x<<32)|Integer.toUnsignedLong(z);
            LevelChunk chunk=world.getChunkSource().getChunk(x,z,ChunkStatus.FULL,false);
            if(keys[slot]==key&&chunks[slot]==chunk&&tick-refreshed[slot]<100)continue;
            keys[slot]=key;chunks[slot]=chunk;refreshed[slot]=tick;
            for(int dz=0;dz<2;dz++)for(int dx=0;dx<2;dx++){
                int alpha=chunk==null?128:chunk.getNoiseBiome(x*4+dx*2+1,sea>>2,z*4+dz*2+1).is(BiomeTags.IS_OCEAN)?255:0;
                int px=(x*2+dx)&127,pz=(z*2+dz)&127;
                int old=image.getPixelRGBA(px,pz),next=(old&0x00ffffff)|(alpha<<24);
                if(old!=next){image.setPixelRGBA(px,pz,next);dirty=true;}
            }
        }
        return dirty;
    }
}
