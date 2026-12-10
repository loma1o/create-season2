package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ashok.sablewaves.physics.WaterProbe;
import friends.maritime.Wind;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Only the physical water probe: raw water and depth checks remain, native rendering is untouched. */
@Mixin(value=WaterProbe.class,remap=false)
abstract class InlandWaveProbeMixin {
    @ModifyExpressionValue(method="probe",at=@At(value="INVOKE",target="Ldev/ashok/sablewaves/physics/WaterProbe;isSeaBiome(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Z"),require=1)
    private static boolean friends$inlandPhysics(boolean original,@Local(argsOnly=true)ServerLevel level){
        return original||Wind.active(level);
    }
}
