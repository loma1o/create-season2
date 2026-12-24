package friends.maritime.mixin;

import com.momosoftworks.coldsweat.common.blockentity.HearthBlockEntity;
import com.momosoftworks.coldsweat.util.world.WorldHelper;
import friends.maritime.CabinAir;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=HearthBlockEntity.class,remap=false)
abstract class LoadedHeaterMixin {
    @Inject(method="registerLocation",at=@At("RETURN"))
    private void friends$installed(CallbackInfo ci){
        CabinAir.register((HearthBlockEntity)(Object)this,true);
    }
    @Inject(method={"unregisterLocation","setRemoved"},at=@At("HEAD"))
    private void friends$uninstalled(CallbackInfo ci){
        CabinAir.register((HearthBlockEntity)(Object)this,false);
    }
}

@Mixin(value=WorldHelper.class,remap=false)
abstract class CabinSourcesMixin {
    @Inject(method="getHearthsAffectingPos",at=@At("HEAD"),cancellable=true)
    private static void friends$cabin(Level level,BlockPos pos,int radius,
            CallbackInfoReturnable<List<HearthBlockEntity>> cir){
        var local=CabinAir.sources(level,pos);
        if(local!=null)cir.setReturnValue(local);
    }
}
