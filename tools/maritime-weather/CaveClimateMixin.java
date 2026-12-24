package friends.maritime.mixin;

import com.momosoftworks.coldsweat.api.temperature.modifier.CaveBiomeTempModifier;
import com.momosoftworks.coldsweat.api.util.Temperature;
import com.momosoftworks.coldsweat.util.world.WorldHelper;
import friends.maritime.RockClimate;
import friends.maritime.RockCover;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.function.Function;

@Mixin(value=CaveBiomeTempModifier.class,remap=false)
abstract class CaveClimateMixin {
    @Inject(method="calculate",at=@At("HEAD"),cancellable=true,require=1)
    private void friends$bedrock(LivingEntity entity, Temperature.Trait trait,
                                  CallbackInfoReturnable<Function<Double,Double>> ci) {
        var level=entity.level();
        if(level.dimension()!=Level.OVERWORLD || trait!=Temperature.Trait.WORLD)return;
        var pos=WorldHelper.sublevelToWorld(level,entity.blockPosition());
        double cover=RockCover.at(level,pos);
        if(cover<=0)return;
        String id=level.getBiome(pos).unwrapKey().map(k->k.location().toString()).orElse("");
        double base=RockClimate.baseline(pos.getY(),id);
        ci.setReturnValue(temp->RockClimate.at(temp*25.0,base,cover)/25.0);
    }
}
