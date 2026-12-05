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
    // Eight by eight loaded chunks. Red = open sea, green = low sandy shore.
    static final int SIZE = 128;
    private static final int COUNT = 64;
    private final long[] keys = new long[COUNT], refreshed = new long[COUNT];
    private final LevelChunk[] chunks = new LevelChunk[COUNT];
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
        Arrays.fill(chunks, null);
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
            boolean dirty = false;
            int[] priority = new int[COUNT];
            Arrays.fill(priority, Integer.MAX_VALUE);
            for (int dz = -4; dz < 4; dz++) {
                for (int dx = -4; dx < 4; dx++) {
                    int cx = centerX + dx, cz = centerZ + dz;
                    int slot = (cx & 7) + 8 * (cz & 7);
                    long key = ((long)cx << 32) | Integer.toUnsignedLong(cz);
                    var chunk = world.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false);
                    if (keys[slot] != key || chunks[slot] != chunk) {
                        if (chunks[slot] != null) {
                            image.fillRect((cx & 7) * 16, (cz & 7) * 16, 16, 16, 0);
                            dirty = true;
                        }
                        keys[slot] = key;
                        chunks[slot] = chunk;
                        refreshed[slot] = Long.MIN_VALUE;
                    }
                    if (chunk == null) continue;
                    int distance = dx * dx + dz * dz;
                    if (refreshed[slot] == Long.MIN_VALUE) priority[slot] = distance;
                    else if (tick - refreshed[slot] >= 100)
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
            if (dirty) texture.upload();
        } finally {
            GlStateManager._bindTexture(previous);
        }
    }

    private static void scan(LevelChunk chunk, int sea, boolean oceansOnly, NativeImage image) {
        var p = new BlockPos.MutableBlockPos();
        int ox = chunk.getPos().getMinBlockX(), oz = chunk.getPos().getMinBlockZ();
        for (int z = oz; z < oz + 16; z++) {
            for (int x = ox; x < ox + 16; x++) {
                int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
                int color = 0;
                if (top >= sea - 1 && top <= sea + 1) {
                    var block = chunk.getBlockState(p.set(x, top, z));
                    if (top == sea - 1 && block.getFluidState().isSource() && SeaTags.isSeaWater(block.getFluidState())
                        && (!oceansOnly || SeaTags.isSeaBiome(chunk.getNoiseBiome(x >> 2, top >> 2, z >> 2)))) {
                        color = 0xff0000ff;
                    } else if (block.is(BlockTags.SAND) || block.is(Blocks.GRAVEL)) {
                        color = 0xff00ff00;
                    }
                }
                image.setPixelRGBA(x & (SIZE - 1), z & (SIZE - 1), color);
            }
        }
    }
}
