package friends.maritime.mixin;

import com.lightning.northstar.block.display.TemperatureDisplaySource;
import com.lightning.northstar.world.temperature.NorthstarTemperature;
import dev.ashok.sablewaves.sea.Barometer;
import dev.ashok.sablewaves.sea.BarometerBlock;
import friends.maritime.Readings;
import friends.maritime.Wind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value=TemperatureDisplaySource.class,remap=false)
abstract class PlanetDisplayMixin {
    @Redirect(method="provideLine",at=@At(value="INVOKE",target=
        "Lcom/lightning/northstar/world/temperature/NorthstarTemperature;getTemperature(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/Vec3i;)F"))
    private float friends$air(Level l,Vec3i raw){
        return l instanceof ServerLevel server && Wind.active(l)
            ? Readings.temperature(server,Wind.measurementBlock(l,new BlockPos(raw)))
            : NorthstarTemperature.getTemperature(l,raw);
    }
}

@Mixin(value=BarometerBlock.class,remap=false)
abstract class SeaPressureMixin {
    @Shadow private static long ticksUntilChange(ServerLevel level){throw new AssertionError();}
    // Translate both samples by the same amount, preserving the mod's forecast.
    @Redirect(method="useWithoutItem",at=@At(value="INVOKE",target=
        "Ldev/ashok/sablewaves/sea/Barometer;pressure(DJZ)D"),require=2)
    private double friends$pressure(double rain,long time,boolean storm,BlockState state,Level l,
        BlockPos raw,Player user,BlockHitResult hit){
        double value=Barometer.pressure(rain,time,storm);
        if(!(l instanceof ServerLevel server) || !Wind.active(l))return value;
        return value-Barometer.pressure(rain,ticksUntilChange(server),storm)
                +Readings.pressure(server,Wind.measurementBlock(l,raw));
    }
    @Redirect(method="useWithoutItem",at=@At(value="INVOKE",target=
        "Ljava/lang/String;format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;"))
    private String friends$bars(String text,Object[] args){return friends.maritime.FaceUnits.bar(text,args);}
}
