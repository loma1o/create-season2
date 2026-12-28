package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.radaeli.aeronauticsflybyinstruments.sensor.CollisionRaycaster;
import com.radaeli.aeronauticsflybyinstruments.sensor.RadarAltimeterScanner;
import dev.ryanhcode.sable.sublevel.SubLevel;
import friends.maritime.RadarSurface;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(value = RadarAltimeterScanner.class, remap = false)
abstract class RadarSurfaceMixin {
    // The eight outer rays are angled by 20 degrees. Their slant range
    // overstates height even on level ground. Project only the samples passed
    // to the median. Debug line lengths must still end at the actual hits.
    @ModifyExpressionValue(method = "scanInternal", at = @At(value = "INVOKE",
            target = "Lcom/radaeli/aeronauticsflybyinstruments/sensor/CollisionRaycaster$Result;distance()D",
            ordinal = 0), require = 1, allow = 1)
    private static double friends$height(double distance, @Local(ordinal = 3) Vec3 worldDirection) {
        return worldDirection.y < -1.0e-6 ? -worldDirection.y * distance : Double.NaN;
    }

    @WrapOperation(method = "scanInternal", at = @At(value = "INVOKE", target =
        "Lcom/radaeli/aeronauticsflybyinstruments/sensor/CollisionRaycaster;cast(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;DLdev/ryanhcode/sable/sublevel/SubLevel;)Lcom/radaeli/aeronauticsflybyinstruments/sensor/CollisionRaycaster$Result;"),
        require = 1, allow = 1)
    private static CollisionRaycaster.Result friends$verticalRay(Level level, Vec3 origin, Vec3 direction,
            double range, SubLevel ignored, Operation<CollisionRaycaster.Result> cast) {
        boolean outer = RadarSurface.enter();
        try {
            return cast.call(level, origin, direction, range, ignored);
        } finally {
            RadarSurface.leave(outer);
        }
    }
}

@Pseudo
@Mixin(value = CollisionRaycaster.class, remap = false)
abstract class RadarFluidMixin {
    @ModifyExpressionValue(method = "cast", at = @At(value = "FIELD",
        target = "Lnet/minecraft/world/level/ClipContext$Fluid;NONE:Lnet/minecraft/world/level/ClipContext$Fluid;"),
        require = 1, allow = 1)
    private static ClipContext.Fluid friends$radarSurface(ClipContext.Fluid original) {
        return RadarSurface.mode(original);
    }
}
