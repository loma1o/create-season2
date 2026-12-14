package dev.createfriends.village.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

import net.conczin.mca.Config;
@Mixin(value=Config.class,remap=false)
public abstract class ConfigMixin {
 @Inject(method="getInstance",at=@At("RETURN"))
 private static void friends$presentation(CallbackInfoReturnable<Config> cir) {
  Config c=cir.getReturnValue();
  c.enableBoobs=false;
  c.launchIntoDestiny=false;
  c.allowDestinyCommandOnce=false;
  c.allowDestinyCommandMoreThanOnce=false;
  c.allowDestinyTeleportation=false;
 }
}
