package friends.maritime.mixin;

import java.util.ArrayList;
import java.util.List;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import net.antopfr.advancedweather.client.frost.RoofMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RoofMap.class, remap = false)
abstract class ShipRoofMixin {
    @Shadow private static float roof;
    @Unique private static final List<ClientSubLevel> friends$ships = new ArrayList<>();

    @Inject(method = "update", at = @At("HEAD"))
    private static void friends$nearby(ClientLevel level, double x, double z, CallbackInfo ci) {
        friends$ships.clear();
        var container = SubLevelContainer.getContainer(level);
        if (container == null) return;
        for (var entry : container.getAllSubLevels()) {
            if (!(entry instanceof ClientSubLevel ship)) continue;
            var bounds = ship.boundingBox();
            if (bounds.maxX() >= x-129 && bounds.minX() <= x+129 &&
                bounds.maxZ() >= z-129 && bounds.minZ() <= z+129) friends$ships.add(ship);
        }
    }

    @Inject(method = "update", at = @At("RETURN"))
    private static void friends$release(ClientLevel level, double x, double z, CallbackInfo ci) {
        friends$ships.clear();
    }

    @Inject(method = "scan", at = @At("RETURN"))
    private static void friends$shipRoof(ClientLevel level, LevelChunk terrain, int x, int z, int top, CallbackInfo ci) {
        double cx = x + 0.5, cz = z + 0.5;
        for (var ship : friends$ships) {
            var b = ship.boundingBox();
            if (cx < b.minX() || cx > b.maxX() || cz < b.minZ() || cz > b.maxZ() || b.maxY() <= roof) continue;
            var pose = ship.renderPose();
            Vec3 from = pose.transformPositionInverse(new Vec3(cx, b.maxY()+1, cz));
            Vec3 to = pose.transformPositionInverse(new Vec3(cx, Math.max(roof, b.minY()-1), cz));
            LevelPlot plot = ship.getPlot();
            Vec3 hit = BlockGetter.traverseBlocks(from, to, plot, (p, pos) -> {
                var chunk = p.getChunk(p.toLocal(new ChunkPos(pos)));
                if (chunk == null) return null;
                var state = chunk.getBlockState(pos);
                if (state.isAir() || !Heightmap.Types.MOTION_BLOCKING_NO_LEAVES.isOpaque().test(state)) return null;
                var shape = state.getCollisionShape(level, pos);
                var contact = shape.clip(from, to, pos);
                return contact == null ? null : contact.getLocation();
            }, p -> null);
            if (hit != null) roof = Math.max(roof, (float)pose.transformPosition(hit).y);
        }
    }
}
