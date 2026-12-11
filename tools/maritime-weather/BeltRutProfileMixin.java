package friends.maritime.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.throughmud.SoilPatch;
import dev.throughmud.SoilWorld;
import dev.throughmud.Ruts;
import friends.maritime.BeltRutProfile;
import friends.maritime.BeltSlopeRuts;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(value=SoilWorld.class,remap=false)
abstract class BeltRutProfileMixin {
    @WrapOperation(method="wheel",at=@At(value="INVOKE",target="Ldev/throughmud/SoilPatch;press(III)Z"))
    private static boolean friends$centreRut(SoilPatch patch,int mask,int depth,int top,Operation<Boolean> original,
            ServerLevel level,BlockPos pos,Vec3 point,Vec3 direction,double width,double length,double pressure,
            double mass,BlockState material,int footprint,boolean belt,int inner,int outer) {
        if(!belt||!BeltSlopeRuts.active()||depth<=1||Ruts.isSnow(material))return original.call(patch,mask,depth,top);
        boolean changed=false;
        for(int bits=mask;bits!=0;bits&=bits-1){
            int cell=Integer.numberOfTrailingZeros(bits);
            double x=pos.getX()+(cell%3+.5)/3-point.x,z=pos.getZ()+(cell/3+.5)/3-point.z;
            int pixels=BeltRutProfile.depth(depth,width,direction.x,direction.z,x,z);
            changed=original.call(patch,1<<cell,pixels,top)||changed;
        }
        return changed;
    }
}
