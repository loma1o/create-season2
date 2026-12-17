package friends.nature.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.athisworkshop.animalhusbandry.registry.neoforge.ModAttachmentsImpl;
import net.minecraft.world.entity.Entity;
@Mixin(targets="com.faboslav.friendsandfoes.common.entity.MoobloomEntity",remap=false)
abstract class FlowerShearMixin {
 @ModifyArg(method="transformToCow",at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),index=0,require=1)
 private Entity friends$retain(Entity cow){
  Entity flower=(Entity)(Object)this;
  var genes=ModAttachmentsImpl.GENETICS.get();var care=ModAttachmentsImpl.CARE_DATA.get();
  if(flower.hasData(genes))cow.setData(genes,flower.getData(genes));
  if(flower.hasData(care))cow.setData(care,flower.getData(care));
  ((net.minecraft.world.entity.animal.Animal)cow).setAge(((net.minecraft.world.entity.animal.Animal)flower).getAge());
  return cow;
 }
}