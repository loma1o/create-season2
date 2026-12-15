package friends.nature.mixin;
import friends.nature.Atlas;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.WeatherCheck;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value=WeatherCheck.class,remap=false)
abstract class RainMixin {
    @ModifyExpressionValue(method="test(Lnet/minecraft/world/level/storage/loot/LootContext;)Z",
        at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerLevel;isRaining()Z"))
    private boolean friends$rain(boolean vanilla,LootContext context) {
        return vanilla || (context.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof FishingHook && Atlas.rain(context.getLevel()));
    }
}
