package friends.maritime;

import com.maxenonyme.createsubmarine.submarine.compartment.CompartmentTracker;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import friends.maritime.mixin.SnowWindAccessor;
import net.antopfr.advancedweather.client.frost.GroundCover;
import net.antopfr.advancedweather.config.AWClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.Tags;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import net.minecraft.world.level.block.Block;
import java.util.List;

@EventBusSubscriber(modid = "friends_maritime_weather", value = Dist.CLIENT)
public final class GlassSnow {
    private static final int RADIUS = 20;
    private static final Direction[] SIDES = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
    private static final Direction[] HULL_SIDES = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.UP, Direction.DOWN};
    private static final RenderType LAYER = RenderType.entityCutout(
            ResourceLocation.fromNamespaceAndPath("friends_maritime_weather", "textures/misc/glass_snow.png"));
    private static List<Face> faces = new ArrayList<>();
    private static List<Face> building = new ArrayList<>();
    private static final ArrayDeque<Column> pending = new ArrayDeque<>();
    private record Column(ClientSubLevel ship, Vec3 eye, int x, int z) {}
    private static long advanced = Long.MIN_VALUE;
    private static ClientLevel cachedLevel;
    private static long refreshed;
    private static Vec3 lastCenter = Vec3.ZERO;

    private record Face(ClientSubLevel ship, Vec3 center, Vec3 across, Vec3 up, Vec3 normal,
                        int amount, int pattern, int light, float width, float height, float u, float v,
                        boolean glass) {}

    @SubscribeEvent
    public static void leave(ClientPlayerNetworkEvent.LoggingOut event) {
        cachedLevel = null;
        clear();
        glassBlocks.clear();
        ShipSnowHistory.clear();
    }

    private static void clear() {
        faces.clear();
        building.clear();
        pending.clear();
        advanced = Long.MIN_VALUE;
    }

    private static final IdentityHashMap<Block, Boolean> glassBlocks = new IdentityHashMap<>();

    static boolean glass(BlockState state) {
        Boolean result = glassBlocks.get(state.getBlock());
        if (result != null) return result;
        boolean matches = matchesGlass(state);
        glassBlocks.put(state.getBlock(), matches);
        return matches;
    }

    private static boolean matchesGlass(BlockState state) {
        if (state.is(Tags.Blocks.GLASS_BLOCKS) || state.is(Tags.Blocks.GLASS_PANES)) return true;
        var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return switch (id.getNamespace()) {
            case "create_submarine" -> id.getPath().equals("iron_pressurizer") || id.getPath().equals("copper_pressurizer");
            case "simulated" -> id.getPath().equals("reinforced_glass");
            default -> false;
        };
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null || level.dimension() != Level.OVERWORLD || !AWClientConfig.get().snowCover) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        float snow = GroundCover.snowNearby(partial);
        if (snow <= 0 || GroundCover.sand(partial) > GroundCover.snow(partial)) {
            if (cachedLevel != null) ShipSnowHistory.clear();
            clear();
            cachedLevel = null;
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        long tick = level.getGameTime();
        boolean reset = cachedLevel != level || tick < refreshed || camera.distanceToSqr(lastCenter) > RADIUS * RADIUS;
        if (cachedLevel != level || tick < refreshed) ShipSnowHistory.clear();
        if (reset) {
            // Keep the last complete mesh during a fast camera move on the same level.
            if (cachedLevel != level || tick < refreshed) faces.clear();
            pending.clear();
            building.clear();
            advanced = Long.MIN_VALUE;
        }
        if (reset || (pending.isEmpty() && (tick - refreshed >= 12 || camera.distanceToSqr(lastCenter) > 16))) {
            ShipSnowHistory.prune(tick);
            enqueue(null, camera);
            var container = SubLevelContainer.getContainer(level);
            if (container != null) for (var entry : container.getAllSubLevels()) {
                if (!(entry instanceof ClientSubLevel ship) || ship.isRemoved()) continue;
                var b = ship.boundingBox();
                if (camera.x + RADIUS < b.minX() || camera.x - RADIUS > b.maxX()
                        || camera.y + RADIUS < b.minY() || camera.y - RADIUS > b.maxY()
                        || camera.z + RADIUS < b.minZ() || camera.z - RADIUS > b.maxZ()) continue;
                enqueue(ship, ship.renderPose().transformPositionInverse(camera));
            }
            cachedLevel = level;
            refreshed = tick;
            lastCenter = camera;
        }
        // Spread palette/geometry reads across ticks, including on glass-heavy bases.
        if (!pending.isEmpty() && advanced != tick) {
            advanced = tick;
            for (int count = 0; count < 2 && !pending.isEmpty(); count++) {
                Column column = pending.removeFirst();
                if (column.ship == null || !column.ship.isRemoved()) scanColumn(level, column, snow, partial);
            }
            if (pending.isEmpty()) {
                var old = faces;
                faces = building;
                building = old;
                building.clear();
            }
        }
        if (faces.isEmpty()) return;
        var buffers = mc.renderBuffers().bufferSource();
        var buffer = buffers.getBuffer(LAYER);
        for (var face : faces) {
            if (face.ship != null && face.ship.isRemoved()) continue;
            Pose3dc transform = face.ship == null ? null : face.ship.renderPose();
            Vec3 center = world(transform, face.center);
            if (!event.getFrustum().isVisible(AABB.ofSize(center, 2, 2, 2))) continue;
            Vec3 relative = center.subtract(camera);
            if (relative.lengthSqr() > RADIUS * RADIUS) continue;
            if (face.ship != null && OutsideWater.at(level, center.add(rotate(transform, face.normal).scale(0.025)))) {
                ShipSnowHistory.wash(face.ship, face.center);
                continue;
            }
            if (face.ship != null && !ShipSnowHistory.present(face.ship, face.center)) continue;
            Vec3 right = rotate(transform, face.across);
            Vec3 up = rotate(transform, face.up);
            Vec3 normal = rotate(transform, face.normal);
            var pose = event.getPoseStack().last();
            vertex(buffer, pose, face, relative.subtract(right).subtract(up), normal, 0, 1);
            vertex(buffer, pose, face, relative.add(right).subtract(up), normal, 1, 1);
            vertex(buffer, pose, face, relative.add(right).add(up), normal, 1, 0);
            vertex(buffer, pose, face, relative.subtract(right).add(up), normal, 0, 0);
            if (face.glass) {
                // The same exterior grains must be visible through transparent glass.
                // Reverse winding instead of depositing a second layer inside the cabin.
                Vec3 back = normal.scale(-1);
                vertex(buffer, pose, face, relative.subtract(right).add(up), back, 0, 0);
                vertex(buffer, pose, face, relative.add(right).add(up), back, 1, 0);
                vertex(buffer, pose, face, relative.add(right).subtract(up), back, 1, 1);
                vertex(buffer, pose, face, relative.subtract(right).subtract(up), back, 0, 1);
            }
        }
        buffers.endBatch(LAYER);
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, Face f, Vec3 p, Vec3 n, int u, int v) {
        buffer.addVertex(pose, (float)p.x, (float)p.y, (float)p.z).setColor(-1)
                .setUv((f.amount + f.u + u * f.width) / 32f, (f.pattern + f.v + v * f.height) / 16f)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(f.light)
                .setNormal(pose, (float)n.x, (float)n.y, (float)n.z);
    }

    private static Vec3 world(Pose3dc transform, Vec3 p) {
        return transform == null ? p : transform.transformPosition(p);
    }

    private static Vec3 rotate(Pose3dc transform, Vec3 n) {
        return transform == null ? n : transform.transformNormal(n);
    }

    private static LevelChunk chunk(ClientLevel level, ClientSubLevel ship, int x, int z) {
        if (ship == null) return level.getChunkSource().getChunkNow(x, z);
        var plot = ship.getPlot();
        var cp = new ChunkPos(x, z);
        return plot.contains(cp) ? plot.getChunk(plot.toLocal(cp)) : null;
    }

    private static void enqueue(ClientSubLevel ship, Vec3 center) {
        BlockPos eye = BlockPos.containing(center);
        for (int cx = (eye.getX()-RADIUS)>>4; cx <= (eye.getX()+RADIUS)>>4; cx++) {
            for (int cz = (eye.getZ()-RADIUS)>>4; cz <= (eye.getZ()+RADIUS)>>4; cz++) {
                pending.addLast(new Column(ship, center, cx, cz));
            }
        }
    }

    private static void scanColumn(ClientLevel level, Column column, float snow, float partial) {
        ClientSubLevel ship = column.ship;
        Vec3 center = column.eye;
        BlockPos eye = BlockPos.containing(center);
        int cx = column.x, cz = column.z;
        var pos = new BlockPos.MutableBlockPos();
        var chunk = chunk(level, ship, cx, cz);
        if (chunk == null) return;
        int x0 = cx << 4, z0 = cz << 4;
        int minY = Math.max(eye.getY()-RADIUS, level.getMinBuildHeight());
        int maxY = Math.min(eye.getY()+RADIUS, level.getMaxBuildHeight()-1);
        for (int sy = minY>>4; sy <= maxY>>4; sy++) {
            var section = chunk.getSection(level.getSectionIndexFromSectionY(sy));
            if (section.hasOnlyAir() || ship == null && !section.maybeHas(GlassSnow::glass)) continue;
            for (int y = Math.max(sy<<4, minY); y <= Math.min((sy<<4)+15, maxY); y++) {
                for (int z = Math.max(z0,eye.getZ()-RADIUS); z <= Math.min(z0+15,eye.getZ()+RADIUS); z++) {
                    for (int x = Math.max(x0,eye.getX()-RADIUS); x <= Math.min(x0+15,eye.getX()+RADIUS); x++) {
                        var state = section.getBlockState(x&15, y&15, z&15);
                        if (state.isAir() || !glass(state) && (ship == null || !state.canOcclude())) continue;
                        pos.set(x,y,z);
                        if (pos.distToCenterSqr(center) > RADIUS*RADIUS) continue;
                        collect(level, ship, pos, state, snow, partial);
                    }
                }
            }
        }
    }

    private static void collect(ClientLevel level, ClientSubLevel ship, BlockPos pos, BlockState state, float snow, float partial) {
        var shape = state.getShape(level, pos);
        Pose3dc transform = ship == null ? null : ship.renderPose();
        Vec3 origin = Vec3.atLowerCornerOf(pos);
        var boxes = shape.toAabbs();
        for (AABB box : boxes) for (Direction side : ship == null ? SIDES : HULL_SIDES) {
            var geometry = HullSnowFace.of(box, side);
            Vec3 normal = geometry.normal();
            boolean top = side == Direction.UP;
            boolean bottom = side == Direction.DOWN;
            Vec3 right = geometry.right(), vertical = geometry.up();
            double height = geometry.height(), width = geometry.width();
            Vec3 mid = geometry.center();
            Vec3 faceCenter = origin.add(mid).add(normal.scale(0.002));
            Vec3 probe = faceCenter.add(normal.scale(0.025));
            BlockPos neighbor = BlockPos.containing(probe);
            if (neighbor.equals(pos)) {
                if (boxes.stream().anyMatch(a -> a.contains(probe.subtract(origin)))) continue;
            } else {
                var next = chunk(level, ship, neighbor.getX()>>4, neighbor.getZ()>>4);
                if (next != null && !next.getBlockState(neighbor).isAir()
                        && (glass(next.getBlockState(neighbor)) || next.getBlockState(neighbor).isSolidRender(level, neighbor))) continue;
            }
            // A pane may end inside its own block column. Sample the air on that side.
            Vec3 airProbe = probe;
            if (!top && !bottom && neighbor.equals(pos)) {
                double offset = 0.53 - mid.subtract(new Vec3(0.5, 0.5, 0.5)).dot(normal);
                airProbe = origin.add(mid).add(normal.scale(offset));
            }
            Vec3 outside = world(transform, airProbe);
            BlockPos sample = BlockPos.containing(outside);
            if (!level.hasChunkAt(sample)) continue;
            if (OutsideWater.at(level, outside)) {
                if (ship != null) ShipSnowHistory.wash(ship, faceCenter);
                continue;
            }
            boolean canDeposit = !SnowShelter.covered(level, outside);
            if (ship == null && !canDeposit) continue;
            if (level.getBrightness(LightLayer.BLOCK, sample) >= 13) canDeposit = false;
            if (ship != null && (CompartmentTracker.isInSealedExact(level, outside)
                    || !bottom && roofAbove(level, ship, probe))) continue;
            float lying = GroundCover.snow(partial);
            if (GroundCover.columnsKnown()) {
                var glide = GroundCover.glideOf(level.getBiome(sample));
                lying = Mth.clamp(glide.base() + glide.pace() * GroundCover.snowClock(partial), 0, 1);
            }
            Vec3 n = rotate(transform, normal);
            float windX = SnowWindAccessor.windX(), windZ = SnowWindAccessor.windZ();
            double wind = bottom ? UndersideSnow.wind(n, windX, windZ) : Math.max(0, n.x * windX + n.z * windZ);
            if (bottom) {
                // DOWN is only collected for ships. Keep old grains when the wind stops,
                // but never render them on an interior ceiling after the hull changes.
                if (!UndersideSnow.exterior(probe, ship.getPlot().getBoundingBox().minY(),
                        (start, end) -> glassPathBlocked(level, ship, start, end))) continue;
                if (canDeposit) canDeposit = UndersideSnow.exposed(probe, world(transform, probe), windX, windZ,
                        transform::transformPositionInverse,
                        (start, end) -> glassPathBlocked(level, ship, start, end),
                        (start, end) -> glassPathBlocked(level, null, start, end));
            }
            // AW 0.1.4 side dust and wind plaster. Select nested pixel masks as the cover changes.
            long seed = Mth.getSeed(pos) ^ (side.ordinal() * 0x9E3779B9L);
            float blotch = (seed >>> 12 & 255) / 255f;
            double sideDust = Math.max(0, lying * 0.06 * 2.2 - blotch * 1.2);
            double plaster = 0.25 * wind * (0.4 + 1.2 * blotch) * Mth.clamp(lying / Math.max(snow, 0.001f), 0, 1);
            int density = Mth.clamp((int)Math.round(64 * Math.max(sideDust, plaster)), 0, 31);
            if (top) density = Mth.clamp(Math.round(31 * lying * (float)Math.max(0, n.y)), 0, 31);
            // A single, outward-facing layer. A yaw change only changes new deposition.
            int limit = Mth.clamp(Math.round(31 * lying), 0, 31);
            if (!top && !bottom && box.maxY >= 0.999 && level.getBlockState(pos.above()).isAir()) {
                density = Math.max(density, Math.round(5 * lying));
            }
            if (!bottom && canDeposit && density > 0 && glass(state)) {
                // Start next to the actual pane, even when it occupies only part of a block.
                // Trace toward the incoming snow, so closed doors and neighbouring panes shelter it.
                Vec3 start = world(transform, probe);
                Vec3 incoming = wind > 0.001 ? new Vec3(windX, 0, windZ).normalize() : n;
                Vec3 end = start.add(incoming.scale(8)).add(0, 4, 0);
                BlockPos actual = BlockPos.containing(start);
                var terrain = chunk(level, null, actual.getX() >> 4, actual.getZ() >> 4);
                if (terrain == null) continue;
                int surface = terrain.getHeight(Heightmap.Types.WORLD_SURFACE, actual.getX(), actual.getZ());
                // Decorative or non-colliding roofing can be above the motion-blocking height.
                canDeposit = (surface + 1.0 <= start.y || !glassPathBlocked(level, null, start,
                        new Vec3(start.x, surface + 1.0, start.z))) && !glassPathBlocked(level, null, start, end);
                if (ship != null && canDeposit) {
                    Vec3 roofEnd = new Vec3(probe.x, ship.getPlot().getBoundingBox().maxY() + 2.0, probe.z);
                    canDeposit = !glassPathBlocked(level, ship, probe, roofEnd)
                            && !glassPathBlocked(level, ship, probe, transform.transformPositionInverse(end));
                }
            }
            density = ShipSnowHistory.accumulate(ship, faceCenter, canDeposit ? density : 0, limit, level.getGameTime(),
                    SnowAccumulation.falling(net.antopfr.advancedweather.api.AdvancedWeatherClientAPI.getCurrentWeather()));
            if (density == 0) continue;
            building.add(new Face(ship, faceCenter, right.scale(width/2), vertical.scale(height/2), normal,
                    density, (int)seed & 15, LevelRenderer.getLightColor(level, sample), (float)width,
                    (float)height, (float)geometry.u(), (float)geometry.v(), glass(state)));

        }
    }

    private static boolean glassPathBlocked(ClientLevel level, ClientSubLevel ship, Vec3 start, Vec3 end) {
        return BlockGetter.traverseBlocks(start, end, level, (world, pos) -> {
            var c = chunk(world, ship, pos.getX() >> 4, pos.getZ() >> 4);
            if (c == null) return ship == null ? Boolean.TRUE : null;
            var block = c.getBlockState(pos);
            return !block.isAir() && block.getShape(world, pos).clip(start, end, pos) != null ? Boolean.TRUE : null;
        }, world -> Boolean.FALSE);
    }

    private static boolean roofAbove(ClientLevel level, ClientSubLevel ship, Vec3 localStart) {
        // A rigid roof stays above its cabin in plot space through a turn.
        double top = ship.getPlot().getBoundingBox().maxY() + 2.0;
        if (localStart.y >= top) return false;
        Vec3 end = new Vec3(localStart.x, top, localStart.z);
        return BlockGetter.traverseBlocks(localStart, end, ship, (s, pos) -> {
            var c = chunk(level, s, pos.getX()>>4, pos.getZ()>>4);
            if (c == null) return null;
            var state = c.getBlockState(pos);
            return !state.isAir() && state.getCollisionShape(level, pos).clip(localStart, end, pos) != null ? Boolean.TRUE : null;
        }, s -> Boolean.FALSE);
    }
}
