package friends.nature.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import friends.nature.Reel;
import net.minecraft.world.entity.player.Player;
import team.tnt.collectorsalbum.common.resource.drops.MonsterEntityFilterItemDropProvider;
import team.tnt.collectorsalbum.common.resource.util.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=MonsterEntityFilterItemDropProvider.class,remap=false)
abstract class PackMonsterMixin {
 @Inject(method="generateDrops",at=@At("HEAD"),cancellable=true)
 private void friends$skip(ActionContext ctx,OutputBuilder<?> out,CallbackInfo ci){
  if(ctx.get("entity",net.minecraft.world.entity.LivingEntity.class).isPresent()
     && Reel.noPacks(ctx.getNullable("player",Player.class)))ci.cancel();
 }
}
