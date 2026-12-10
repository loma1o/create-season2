package friends.maritime.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Native fallback only: retain detailed links nearby and use BnT's own belt LOD beyond 12 blocks. */
@Pseudo
@Mixin(targets="dev.qwxon.bitsntracks.client.BntTreadView",remap=false)
abstract class TrackDetailDistanceMixin {
    @ModifyConstant(method="links",constant=@Constant(doubleValue=1024.0),require=1)
    private static double friends$linkReach(double original){return 144.0;}
}
