package friends.maritime;

import com.seibel.distanthorizons.api.DhApi;
import com.seibel.distanthorizons.core.dataObjects.fullData.sources.FullDataSourceV2;
import com.seibel.distanthorizons.core.wrapperInterfaces.world.IClientLevelWrapper;
import com.seibel.distanthorizons.core.util.FullDataPointUtil;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.antopfr.advancedweather.client.frost.GroundCover;
import net.irisshaders.iris.Iris;
import net.irisshaders.iris.api.v0.IrisApi;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Loaded only with DH present. Read-only adapter for the pinned DH 3.3.3 render path. */
public final class DhSnowBridge {
    private static ClientLevel lastLevel;
    private static boolean lastEnabled;
    private static int anchorX,anchorZ;
    private static long nextRefresh;
    private static boolean refresh;
    public static void update(DeltaTracker tracker) {
        var mc=Minecraft.getInstance(); var level=mc.level;
        boolean enabled=level!=null && level.dimension()==Level.OVERWORLD && GroundCover.columnsKnown()
            && SeaShaderSource.distantTerrainSupported && SeaShaderSource.PACK.equals(Iris.getCurrentPackName())
            && IrisApi.getInstance().isShaderPackInUse();
        int x=0,z=0,outer=256;
        if(level!=null) {
            var camera=mc.gameRenderer.getMainCamera().getPosition();
            x=(int)Math.floor(camera.x); z=(int)Math.floor(camera.z);
        }
        if(DhApi.Delayed.configs!=null) {
            int reach=DhApi.Delayed.configs.graphics().chunkRenderDistance().getValue()*16;
            while(outer*96<reach && outer<65536) outer*=2;
        }
        var atlas=DistantSnow.active;
        // A far teleport can revisit already-built meshes after ring slots were reused.
        // Recreate render data once; no weather change triggers a mesh rebuild.
        boolean moved=atlas!=null && (Math.abs((long)x-anchorX)>atlas.scales[2]*64L || Math.abs((long)z-anchorZ)>atlas.scales[2]*64L);
        if(level!=lastLevel || enabled!=lastEnabled || enabled && (atlas==null || atlas.scales[2]!=outer || moved)) {
            DistantSnow.active=enabled?new DistantSnow.Atlas(level,outer):null;
            if(DistantSnow.active!=null) { DistantSnow.active.centerX=x; DistantSnow.active.centerZ=z; }
            lastLevel=level; lastEnabled=enabled; anchorX=x; anchorZ=z; refresh=level!=null;
        }
        atlas=DistantSnow.active;
        if(atlas!=null) { atlas.centerX=x; atlas.centerZ=z; }
        if(refresh && DhApi.Delayed.renderProxy!=null && System.nanoTime()>=nextRefresh) {
            var result=DhApi.Delayed.renderProxy.clearRenderDataCache();
            refresh=!result.success; nextRefresh=System.nanoTime()+5_000_000_000L;
            if(result.success) com.mojang.logging.LogUtils.getLogger().info("Friends DH snow: active={}, render cache refreshed; saved full terrain retained",enabled);
        }
        if(atlas!=null) DistantSnow.upload(tracker.getGameTimeDeltaPartialTick(false));
    }
    @SuppressWarnings("unchecked")
    public static LongArrayList prepare(IClientLevelWrapper world,FullDataSourceV2 source,int x,int z,LongArrayList column) {
        var atlas=DistantSnow.active;
        if(atlas==null || world.getWrappedMcObject()!=atlas.level || column==null) return column;
        try { return prepareKnown(atlas,world,source,x,z,column); }
        catch(IndexOutOfBoundsException invalidMapping) { return column; } // DH reports corrupt mappings in its own converter.
    }
    @SuppressWarnings("unchecked")
    private static LongArrayList prepareKnown(DistantSnow.Atlas atlas,IClientLevelWrapper world,FullDataSourceV2 source,int x,int z,LongArrayList column) {
        for(int i=0;i<column.size();i++) {
            long data=column.getLong(i); int id=FullDataPointUtil.getId(data);
            var wrapper=source.mapping.getBlockStateWrapper(id);
            if(wrapper.isAir()) continue;
            Object object=wrapper.getWrappedMcObject();
            if(!(object instanceof BlockState state)) return column;
            if(!state.is(Blocks.SNOW) && !wrapper.isSolid() && !wrapper.isLiquid() && !ChunkSnow.natural(state)) continue;
            Object biomeObject=source.mapping.getBiomeWrapper(id).getWrappedMcObject();
            if(!(biomeObject instanceof Holder<?> holder) || !(holder.value() instanceof Biome)) return column;
            var biome=(Holder<Biome>)holder;
            int top=FullDataPointUtil.getBottomY(data)+FullDataPointUtil.getHeight(data)+world.getMinHeight();
            boolean permanent=biome.value().coldEnoughToSnow(new BlockPos(x,top,z));
            LongArrayList result=column;
            // Only a single exposed layer over contiguous natural terrain; never mutate DH's stored data.
            if(!permanent && state.is(Blocks.SNOW) && FullDataPointUtil.getHeight(data)==1 && i+1<column.size()) {
                long below=column.getLong(i+1);
                Object support=source.mapping.getBlockStateWrapper(FullDataPointUtil.getId(below)).getWrappedMcObject();
                if(support instanceof BlockState block && ChunkSnow.natural(block)) {
                    result=DhSnowColumn.withoutLayer(column,i);
                    if(result!=column) top--;
                }
            }
            // One representative sample per 16 blocks; coarse LOD columns fill their covered cells.
            int width=1<<source.getDataDetailLevel();
            if(width>=16 || (x&15)==0 && (z&15)==0) {
                atlas.capture(x,z,width,top,biome);
            }
            return result;
        }
        return column;
    }
}
