package friends.maritime.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.throughmud.SoilPatch;
import dev.throughmud.Ruts;
import dev.throughmud.SoilWorld;
import dev.throughmud.TerrainConfig;
import friends.maritime.BeltEdgeShape;
import friends.maritime.BeltSlopeRuts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value=SoilWorld.class, remap=false)
abstract class BeltEdgePressMixin {
    @WrapOperation(method="wheel", at=@At(value="INVOKE", target="Ldev/throughmud/SoilPatch;press(III)Z"))
    private static boolean friends$bevelEdge(SoilPatch patch, int mask, int depth, int top, Operation<Boolean> original,
            ServerLevel level, BlockPos pos, Vec3 point, Vec3 direction, double width, double length,
            double pressure, double mass, net.minecraft.world.level.block.state.BlockState material,
            int footprint, boolean belt, int inner, int outer) {
        if (!belt || !BeltSlopeRuts.active() || depth<=0 || Ruts.isSnow(material)) return original.call(patch,mask,depth,top);
        // Neighbours at this Y must have a genuine step/drop. A previous 1..4px rut
        // must never become a new edge and spread deformation across flat ground.
        int edges=0;
        for (Direction side:Direction.Plane.HORIZONTAL) {
            BlockPos neighbour=pos.relative(side);
            if (!level.hasChunkAt(neighbour)) continue;
            var shape=level.getBlockState(neighbour).getCollisionShape(level,neighbour);
            if (!BeltEdgeShape.exposed(shape.isEmpty()?0:shape.max(Direction.Axis.Y),top)) continue;
            edges |= side==Direction.WEST ? 1 : side==Direction.EAST ? 2 : side==Direction.NORTH ? 4 : 8;
        }
        if (edges==0) return original.call(patch,mask,depth,top);
        int cap=Math.min(top,TerrainConfig.SOIL_RUT_DEPTH.get());
        boolean changed=false;
        for (int bits=mask;bits!=0;bits&=bits-1) {
            int cell=Integer.numberOfTrailingZeros(bits);
            int pixels=BeltEdgeShape.depth(depth,cap,cell%3,cell/3,edges);
            changed=original.call(patch,1<<cell,pixels,top)||changed;
        }
        return changed;
    }
}
