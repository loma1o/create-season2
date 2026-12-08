package friends.maritime;

import java.util.LinkedHashMap;
import java.util.Map;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import net.antopfr.advancedweather.weather.WeatherManager;
import net.antopfr.advancedweather.weather.WeatherTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

@EventBusSubscriber(modid="friends_maritime_weather")
public final class ChunkSnow {
    private static final Map<ServerLevel,LinkedHashMap<LevelChunk,Integer>> pending=new java.util.IdentityHashMap<>();
    private static boolean eligible(ServerLevel level,LevelChunk chunk) {
        if (level.dimension()!=Level.OVERWORLD) return false;
        var container=SubLevelContainer.getContainer(level);
        return container==null || !container.inBounds(chunk.getPos());
    }
    @SubscribeEvent public static void load(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof LevelChunk chunk) {
            // Some chunk callbacks can originate outside the server tick thread.
            level.getServer().execute(() -> {
                if (eligible(level,chunk)) pending.computeIfAbsent(level,k->new LinkedHashMap<>()).put(chunk,0);
            });
        }
    }
    @SubscribeEvent public static void unload(ChunkEvent.Unload event) {
        if(event.getLevel() instanceof ServerLevel level) level.getServer().execute(() -> {
            var queue=pending.get(level); if(queue!=null) queue.remove(event.getChunk());
        });
    }
    @SubscribeEvent public static void leave(LevelEvent.Unload event) { if(event.getLevel() instanceof ServerLevel level) pending.remove(level); }
    @SubscribeEvent public static void tick(LevelTickEvent.Post event) {
        if(!(event.getLevel() instanceof ServerLevel level)) return;
        var queue=pending.get(level); if(queue==null || queue.isEmpty()) return;
        long deadline=System.nanoTime()+1_000_000L;
        int budget=128;
        var iterator=queue.entrySet().iterator();
        while(iterator.hasNext() && budget>0 && System.nanoTime()<deadline) {
            var entry=iterator.next(); var chunk=entry.getKey();
            if(level.getChunkSource().getChunkNow(chunk.getPos().x,chunk.getPos().z)!=chunk) { iterator.remove(); continue; }
            var ledger=chunk.getData(SnowAttachments.TYPE);
            if(recent(level,ledger)) { iterator.remove(); continue; }
            int column=entry.getValue();
            do { reconcile(level,chunk,ledger,column++); budget--; }
            while(column<256 && budget>0 && System.nanoTime()<deadline);
            if(column==256) { finish(level,chunk,ledger); iterator.remove(); } else entry.setValue(column);
        }
    }
    /** Bounded 16x16 surface pass before the initial chunk packet is constructed. */
    public static void beforeSend(ServerLevel level,LevelChunk chunk) {
        if(!eligible(level,chunk)) return;
        var ledger=chunk.getData(SnowAttachments.TYPE);
        if(recent(level,ledger)) return;
        var queue=pending.get(level); int start=queue==null?0:queue.getOrDefault(chunk,0);
        for(int column=start;column<256;column++) reconcile(level,chunk,ledger,column);
        finish(level,chunk,ledger); if(queue!=null) queue.remove(chunk);
    }
    private static void finish(ServerLevel level,LevelChunk chunk,SnowLedger ledger) {
        ledger.weather.removeIf(key -> !chunk.getBlockState(BlockPos.of(key)).is(Blocks.SNOW));
        ledger.checked=level.getGameTime(); chunk.setUnsaved(true);
    }
    private static boolean recent(ServerLevel level,SnowLedger ledger) {
        long elapsed=level.getGameTime()-ledger.checked;
        return ledger.checked>=0 && elapsed>=0 && elapsed<200;
    }
    public static boolean natural(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(BlockTags.BASE_STONE_OVERWORLD)
            || state.is(BlockTags.TERRACOTTA) || state.is(BlockTags.LEAVES) || state.is(Blocks.GRAVEL);
    }
    private static void reconcile(ServerLevel level,LevelChunk chunk,SnowLedger ledger,int column) {
        int x=chunk.getPos().getMinBlockX()+(column&15),z=chunk.getPos().getMinBlockZ()+(column>>4);
        int y=chunk.getHeight(Heightmap.Types.MOTION_BLOCKING,x,z)+1;
        if(y>=level.getMaxBuildHeight() || y<=level.getMinBuildHeight()) return;
        var pos=new BlockPos(x,y,z); var state=chunk.getBlockState(pos);
        if(chunk.getBlockState(pos.below()).is(Blocks.SNOW)) { pos=pos.below(); state=chunk.getBlockState(pos); }
        if(!state.isAir() && !state.is(Blocks.SNOW)) return;
        long key=pos.asLong(); boolean owned=ledger.weather.contains(key);
        var support=chunk.getBlockState(pos.below());
        boolean safe=owned || natural(support);
        if(!safe || ledger.placed.contains(key) || !level.canSeeSky(pos)) return;
        var biome=level.getBiome(pos);
        boolean perennial=biome.value().coldEnoughToSnow(pos);
        if(perennial) return;
        var manager=WeatherManager.get(level);
        float cover=manager.getSnowPack(level).snow(biome.unwrapKey().map(k->k.location()).orElse(null));
        int existing=state.is(Blocks.SNOW)?state.getValue(SnowLayerBlock.LAYERS):0;
        int desired=SnowCatchup.layers(existing,cover,manager.getCurrentWeather(level)==WeatherTypes.BLIZZARD,false,false,safe);
        if(desired==existing || desired>0 && !Blocks.SNOW.defaultBlockState().canSurvive(level,pos)) return;
        // Client update, known shape: no neighbour-driven chunk loads or item drops.
        if(level.setBlock(pos,desired==0?Blocks.AIR.defaultBlockState():Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS,desired),18)) {
            if(support.hasProperty(BlockStateProperties.SNOWY))
                level.setBlock(pos.below(),support.setValue(BlockStateProperties.SNOWY,desired>0),18);
            if(desired==0) ledger.weather.remove(key); else ledger.weather.add(key);
            chunk.setUnsaved(true);
        }
    }
    public static void observe(Level world,BlockPos pos,BlockState state) {
        if(!(world instanceof ServerLevel level) || !state.is(Blocks.SNOW)) return;
        if(!SnowAccumulation.falling(WeatherManager.get(level).getCurrentWeather(level))) return;
        var chunk=level.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4);
        if(chunk==null || !eligible(level,chunk) || !level.canSeeSky(pos)) return;
        var ledger=chunk.getData(SnowAttachments.TYPE);
        if(!ledger.placed.contains(pos.asLong()) && ledger.weather.add(pos.asLong())) chunk.setUnsaved(true);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void placed(BlockEvent.EntityPlaceEvent event) {
        if(!(event.getLevel() instanceof ServerLevel level) || !event.getPlacedBlock().is(Blocks.SNOW)) return;
        var chunk=level.getChunkSource().getChunkNow(event.getPos().getX()>>4,event.getPos().getZ()>>4);
        if(chunk==null || !eligible(level,chunk)) return;
        var ledger=chunk.getData(SnowAttachments.TYPE); long key=event.getPos().asLong();
        ledger.placed.add(key); ledger.weather.remove(key); chunk.setUnsaved(true);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void broken(BlockEvent.BreakEvent event) {
        if(!(event.getLevel() instanceof ServerLevel level) || !event.getState().is(Blocks.SNOW)) return;
        var chunk=level.getChunkSource().getChunkNow(event.getPos().getX()>>4,event.getPos().getZ()>>4);
        if(chunk==null || !chunk.hasData(SnowAttachments.TYPE)) return;
        var ledger=chunk.getData(SnowAttachments.TYPE); long key=event.getPos().asLong();
        ledger.placed.remove(key); ledger.weather.remove(key); chunk.setUnsaved(true);
    }
}
