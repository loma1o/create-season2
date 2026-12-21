package friends.maritime;

import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;

public final class BiomeWaves {
    public static final double INLAND_GAIN=1.0/3.0;
    public static final double STRENGTH=1.33 * 0.80;
    private BiomeWaves() {}
    public static double gain(Level level,double x,double z) {
        if(!Wind.active(level))return 1.0;
        int bx=Mth.floor(x),bz=Mth.floor(z);
        var chunk=level.getChunkSource().getChunk(bx>>4,bz>>4,ChunkStatus.FULL,false);
        return chunk!=null && chunk.getNoiseBiome(bx>>2,level.getSeaLevel()>>2,bz>>2).is(BiomeTags.IS_OCEAN)?1.0:INLAND_GAIN;
    }
}
