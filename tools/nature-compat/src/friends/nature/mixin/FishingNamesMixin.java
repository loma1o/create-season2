package friends.nature.mixin;
import friends.maritime.FishingSpecies;
import friends.nature.FishCatalog;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(value=FishingSpecies.class,remap=false)
abstract class FishingNamesMixin {
 @ModifyArg(method="<clinit>",at=@At(value="INVOKE",target="Ljava/util/Collections;unmodifiableMap(Ljava/util/Map;)Ljava/util/Map;"),index=0)
 private static Map<String,String> friends$names(Map<String,String> names){names.putAll(FishCatalog.NAMES);return names;}
}
