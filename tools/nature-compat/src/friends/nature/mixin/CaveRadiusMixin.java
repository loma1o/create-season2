package friends.nature.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.level.Explosion;
import com.teamabnormals.caverns_and_chasms.common.entity.monster.creeper.Deeper;
@Mixin(Explosion.class)
abstract class CaveRadiusMixin {
 // Only the block ray strength. Keep the entity search, damage and knockback radius intact.
 @com.llamalad7.mixinextras.injector.ModifyExpressionValue(method="explode",at=@At(value="FIELD",target="Lnet/minecraft/world/level/Explosion;radius:F",ordinal=0))
 private float friends$stone(float radius){
  return ((Explosion)(Object)this).getDirectSourceEntity() instanceof Deeper?radius*1.18f:radius;
 }
}
