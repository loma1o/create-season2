package friends.maritime;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import dev.ashok.sablewaves.SeaTags;
import java.util.Arrays;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import org.lwjgl.opengl.GL11;

final class ShoreMap {
    // Same eight by eight loaded chunks. Red = open sea, green = distance from dry columns,
    // blue = capped distance from sea ice; computed only from already scanned data.
    static final int SIZE = 128;
    private static final int COUNT = 64;
    private final long[] keys = new long[COUNT], refreshed = new long[COUNT];
    private final SeaRegions regions = new SeaRegions();
    private final LevelChunk[] chunks = new LevelChunk[COUNT];
    private final boolean[] ice = new boolean[SIZE*SIZE];
    private final boolean[] obstacles = new boolean[SIZE*SIZE];
    private final boolean[] coastBlocked = new boolean[SIZE*SIZE];
    private final byte[] obstacleDistance = new byte[SIZE*SIZE];
    private final byte[] coastDistance = new byte[SIZE*SIZE];
    private final byte[] iceDistance = new byte[SIZE*SIZE];
    private int windowX,windowZ;
    private DynamicTexture texture;
    private long lastTick = Long.MIN_VALUE;
    private ClientLevel level;
    private int seaLevel;
    private boolean oceanBiomesOnly;

    int textureId() {
        return texture == null ? 0 : texture.getId();
    }

    void reset() {
        level = null;
        regions.reset();
        Arrays.fill(chunks, null);
        Arrays.fill(ice, false);
        Arrays.fill(obstacles, false);
        if (texture != null) {
            texture.close();
            texture = null;
        }
    }

    void update(ClientLevel world, int centerX, int centerZ, boolean oceansOnly) {
        long tick = world.getGameTime();
        int sea = world.getSeaLevel();
        boolean rebuild = world != level || sea != seaLevel || oceansOnly != oceanBiomesOnly;
        if (!rebuild && lastTick == tick) return;
        int previous = GlStateManager._getInteger(GL11.GL_TEXTURE_BINDING_2D);
        try {
            if (rebuild) {
                reset();
                texture = new DynamicTexture(SIZE, SIZE, true);
                level = world;
                seaLevel = sea;
                oceanBiomesOnly = oceansOnly;
                Arrays.fill(keys, Long.MIN_VALUE);
            }
            lastTick = tick;
            var image = texture.getPixels();
            boolean dirty = rebuild || windowX!=centerX || windowZ!=centerZ;
            boolean regionDirty = regions.update(world,centerX,centerZ,sea,image);
            windowX=centerX; windowZ=centerZ;
            int[] priority = new int[COUNT];
            Arrays.fill(priority, Integer.MAX_VALUE);
            for (int dz = -4; dz < 4; dz++) {
                for (int dx = -4; dx < 4; dx++) {
                    int cx = centerX + dx, cz = centerZ + dz;
                    int slot = (cx & 7) + 8 * (cz & 7);
                    long key = ((long)cx << 32) | Integer.toUnsignedLong(cz);
                    var chunk = world.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false);
                    if (keys[slot] != key || chunks[slot] != chunk) {
                        for(int row=0;row<16;row++){
                            Arrays.fill(ice,((cz&7)*16+row)*SIZE+(cx&7)*16,((cz&7)*16+row)*SIZE+(cx&7)*16+16,false);
                            Arrays.fill(obstacles,((cz&7)*16+row)*SIZE+(cx&7)*16,((cz&7)*16+row)*SIZE+(cx&7)*16+16,false);
                        }
                        if (chunks[slot] != null) {
                            for(int rz=0;rz<16;rz++)for(int rx=0;rx<16;rx++) {
                                int px=(cx&7)*16+rx,pz=(cz&7)*16+rz;
                                image.setPixelRGBA(px,pz,image.getPixelRGBA(px,pz)&0xff000000);
                            }
                            dirty = true;
                        }
                        keys[slot] = key;
                        chunks[slot] = chunk;
                        refreshed[slot] = Long.MIN_VALUE;
                    }
                    if (chunk == null) continue;
                    int distance = dx * dx + dz * dz;
                    if (refreshed[slot] == Long.MIN_VALUE) priority[slot] = distance;
                    else if (tick - refreshed[slot] >= (distance<=2?10:100))
                        priority[slot] = 100 + (int)Math.max(0, 1000 - (tick - refreshed[slot])) + distance;
                }
            }
            for (int budget = 0; budget < 4; budget++) {
                int best = 0;
                for (int i = 1; i < COUNT; i++) if (priority[i] < priority[best]) best = i;
                if (priority[best] == Integer.MAX_VALUE) break;
                scan(chunks[best], sea, oceansOnly, image);
                refreshed[best] = tick;
                priority[best] = Integer.MAX_VALUE;
                dirty = true;
            }
            if (dirty) {
                int ox=(centerX-4)*16,oz=(centerZ-4)*16;
                IceEdges.distances(ice,iceDistance,ox,oz);
                IceEdges.distances(obstacles,obstacleDistance,ox,oz);
                for(int z=0;z<SIZE;z++) for(int x=0;x<SIZE;x++) {
                    int slot=z*SIZE+x;
                    coastBlocked[slot]=(image.getPixelRGBA(x,z)&255)!=255||obstacles[slot]||ice[slot];
                }
                IceEdges.distances(coastBlocked,coastDistance,ox,oz);
                for(int z=0;z<SIZE;z++) for(int x=0;x<SIZE;x++) {
                    int px=(x+ox)&127,pz=(z+oz)&127;
                    int blue=Math.min(iceDistance[z*SIZE+x]*255/IceEdges.REACH,obstacleDistance[z*SIZE+x]*51);
                    int green=coastDistance[z*SIZE+x]*255/IceEdges.REACH;
                    image.setPixelRGBA(px,pz,(image.getPixelRGBA(px,pz)&0xff0000ff)|(blue<<16)|(green<<8));
                }
            }
            if(dirty || regionDirty) texture.upload();
        } finally {
            GlStateManager._bindTexture(previous);
        }
    }

    static boolean hardEdge(net.minecraft.world.level.block.state.BlockState state) {
        return (state.blocksMotion() && !state.is(BlockTags.SAND) && !state.is(Blocks.GRAVEL))
                || state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED);
    }

    private void scan(LevelChunk chunk, int sea, boolean oceansOnly, NativeImage image) {
        var p = new BlockPos.MutableBlockPos();
        int ox = chunk.getPos().getMinBlockX(), oz = chunk.getPos().getMinBlockZ();
        for (int z = oz; z < oz + 16; z++) {
            for (int x = ox; x < ox + 16; x++) {
                int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
                var surface=chunk.getBlockState(p.set(x,sea-1,z));
                var above=chunk.getBlockState(p.set(x,sea,z));
                int slot=(z&127)*SIZE+(x&127);
                ice[slot]=surface.is(BlockTags.ICE) || above.is(BlockTags.ICE);
                obstacles[slot]=hardEdge(surface) || hardEdge(above)
                        || hardEdge(chunk.getBlockState(p.set(x,sea+1,z)));
                int color = 0;
                if (top >= sea - 1 && top <= sea + 1) {
                    var block = chunk.getBlockState(p.set(x, top, z));
                    if (top == sea - 1 && !obstacles[slot] && block.getFluidState().isSource() && SeaTags.isSeaWater(block.getFluidState())) {
                        color = 0xff0000ff;
                    } else if (block.is(BlockTags.SAND) || block.is(Blocks.GRAVEL)) {
                        color = 0xff00ff00;
                    }
                }
                int px=x&(SIZE-1),pz=z&(SIZE-1);
                image.setPixelRGBA(px,pz,(image.getPixelRGBA(px,pz)&0xff000000)|(color&0x00ffffff));
            }
        }
    }
}
