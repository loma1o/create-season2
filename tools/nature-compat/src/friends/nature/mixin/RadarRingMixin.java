package friends.nature.mixin;

import friends.nature.RadarEquipment;
import io.redspace.ironsspellbooks.item.curios.CurioBaseItem;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CurioBaseItem.class, remap = false)
abstract class RadarRingMixin {
    @Inject(method = "isEquippedBy", at = @At("HEAD"), cancellable = true)
    private void friends$knownRing(LivingEntity viewer, CallbackInfoReturnable<Boolean> ci) {
        Boolean result = RadarEquipment.lookup(viewer, this);
        if (result != null) ci.setReturnValue(result);
    }

    @Inject(method = "isEquippedBy", at = @At("RETURN"))
    private void friends$rememberRing(LivingEntity viewer, CallbackInfoReturnable<Boolean> ci) {
        RadarEquipment.record(viewer, this, ci.getReturnValue());
    }
}
