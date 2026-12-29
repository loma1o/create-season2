package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.simulated_team.simulated.content.blocks.portable_engine.PortableEngineBlockEntity;
import friends.maritime.FlyoverFuel;
import me.corvino.aeronauticsdiscovery.pin.PinEntity;
import me.corvino.aeronauticsdiscovery.pin.PinTrigger;
import me.corvino.aeronauticsdiscovery.pin.behaviour.BurnTimeBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = BurnTimeBehavior.class, remap = false)
abstract class DiscoveryFuelMixin {
    @WrapOperation(method = "onTrigger", at = @At(value = "INVOKE",
            target = "Lme/corvino/aeronauticsdiscovery/pin/behaviour/BurnTimeBehavior;applyTo(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/block/entity/BlockEntity;)Z"),
            require = 1, allow = 1)
    private boolean friends$limitFuel(BurnTimeBehavior behavior, ServerLevel level, BlockEntity block,
            Operation<Boolean> original, PinEntity pin, PinTrigger trigger) {
        if (block instanceof PortableEngineBlockEntity engine) {
            behavior = FlyoverFuel.charge(level, engine, pin, trigger.kind(), behavior);
        }
        return original.call(behavior, level, block);
    }
}
