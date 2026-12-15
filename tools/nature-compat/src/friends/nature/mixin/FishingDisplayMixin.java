package friends.nature.mixin;
import friends.maritime.FishingDisplay;
import friends.maritime.FishingSpecies;
import java.util.ArrayList;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
/** Preserve saved display indices 0..32, append new species after the old menu. */
@Mixin(value=FishingDisplay.class,remap=false)
abstract class FishingDisplayMixin {
 @ModifyExpressionValue(method="provideText",at=@At(value="INVOKE",target="Lnet/minecraft/nbt/CompoundTag;getInt(Ljava/lang/String;)I",ordinal=0))
 private int friends$oldIndex(int value){return value==32?FishingSpecies.NAMES.size()+1:value>32?value-1:value;}
 @WrapOperation(method="initConfigurationWidgets",at=@At(value="INVOKE",target="Ljava/util/ArrayList;add(Ljava/lang/Object;)Z",ordinal=1))
 private boolean friends$oldMenu(ArrayList<Object> options,Object label,Operation<Boolean> original){options.add(32,label);return true;}
}
