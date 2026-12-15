package friends.nature.mixin;

import com.slainlight.mimicry.Mimicry;
import friends.nature.CaveRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value=Mimicry.class,remap=false)
abstract class MimicDefaultsMixin {
    @ModifyArg(method="<clinit>",at=@At(value="INVOKE",
        target="Lcom/slainlight/mimicry/Mimicry;percentRule(Ljava/lang/String;I)Lnet/minecraft/world/level/GameRules$Key;"),index=1,require=2)
    private static int friends$odds(String name,int original) {
        return CaveRules.defaultChance(name,original);
    }
}
