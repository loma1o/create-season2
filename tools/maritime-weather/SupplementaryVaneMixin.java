package friends.maritime.mixin;

import dev.ryanhcode.sable.companion.SableCompanion;
import friends.maritime.Wind;
import net.mehvahdjukaar.supplementaries.common.block.tiles.WindVaneBlockTile;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=WindVaneBlockTile.class,remap=false)
abstract class SupplementaryVaneMixin {
    @Shadow private float yaw;
    @Shadow private float prevYaw;
    @Shadow private int windChargedTicks;
    @Inject(method="tick",at=@At("TAIL"))
    private static void friends$direction(Level level,BlockPos pos,BlockState state,WindVaneBlockTile tile,CallbackInfo ci){
        if(!level.isClientSide || !Wind.active(level))return;
        var vane=(SupplementaryVaneMixin)(Object)tile;
        if(vane.windChargedTicks>0)return;
        var air=friends.maritime.WindDial.at(level,pos);
        vane.yaw=vane.prevYaw;
        if(air.speedKmh()<0.5f)return;
        var dir=new Vector3d(air.direction().x,0,air.direction().z);
        var ship=SableCompanion.INSTANCE.getContaining(level,pos);
        if(ship!=null)ship.logicalPose().orientation().transformInverse(dir);
        float angle=(float)Math.toDegrees(Math.atan2(dir.x,-dir.z));
        vane.yaw=Mth.rotLerp(0.25f,vane.prevYaw,angle);
    }
}
