package friends.maritime;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;

public final class RockCover {
    private RockCover() {}
    static boolean terrain(net.minecraft.world.level.block.state.BlockState s){
        return s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.DIRT) || s.is(BlockTags.SAND)
            || s.is(BlockTags.TERRACOTTA) || s.is(BlockTags.ICE) || s.is(BlockTags.STONE_ORE_REPLACEABLES)
            || s.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES);
    }
    public static double at(Level level, BlockPos pos) {
        if(level.dimension()!=Level.OVERWORLD || !level.isInWorldBounds(pos) || !level.hasChunkAt(pos))return 0;
        int roof=level.getHeight(Heightmap.Types.OCEAN_FLOOR,pos.getX(),pos.getZ())-1;
        int depth=roof-pos.getY();
        if(depth<=5)return 0;
        int sky=level.getBrightness(LightLayer.SKY,pos);
        if(sky>=14)return 0;
        // A tall empty cabin, the sea, and a tree canopy are not solid overburden.
        int samples=0;
        var cursor=pos.mutable();
        for(int d=1;d<depth && d<=33 && samples<3;d+=3){
            var s=level.getBlockState(cursor.setY(roof-d));
            if(terrain(s))samples++;
        }
        return RockClimate.cover(depth,sky,samples);
    }
}
