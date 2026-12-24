package friends.maritime.mixin;

import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertiesDefinitionLoader;
import friends.maritime.ShipMaterials;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=PhysicsBlockPropertiesDefinitionLoader.class,remap=false)
abstract class BuildMassMixin {
    @Inject(method="applyAll",at=@At("RETURN"))
    private void friends$install(CallbackInfo ci){ShipMaterials.installMass();}
}
