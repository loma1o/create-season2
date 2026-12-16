package friends.nature.mixin;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(value={net.minecraft.world.entity.projectile.FishingHook.class,
 com.scouter.netherdepthsupgrade.entity.entities.LavaFishingBobberEntity.class,
 com.teammetallurgy.aquaculture.entity.AquaFishingBobberEntity.class},remap=false)
abstract class ShelterMixin {
 @ModifyExpressionValue(method="catchingFish",at={
  @At(value="INVOKE",target="Lnet/minecraft/world/level/Level;canSeeSky(Lnet/minecraft/core/BlockPos;)Z"),
  @At(value="INVOKE",target="Lnet/minecraft/server/level/ServerLevel;canSeeSky(Lnet/minecraft/core/BlockPos;)Z")},require=1,allow=1)
 private boolean friends$noShelterPenalty(boolean sky){return true;}
}
