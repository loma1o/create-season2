package friends.nature.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(targets="org.athisworkshop.animalhusbandry.genetics.SpeciesGenetics",remap=false)
abstract class FlowerGenesMixin {
 @ModifyVariable(method="getValidTraitsFor",at=@At("HEAD"),argsOnly=true,require=1)
 private static String friends$traits(String id){return "friendsandfoes:moobloom".equals(id)?"minecraft:cow":id;}
 @Redirect(method={"getRandomColor","getRandomPattern","sanitizeInheritedColor"},at=@At(value="INVOKE",target="Lnet/minecraft/resources/ResourceLocation;toString()Ljava/lang/String;"),require=3)
 private static String friends$colors(net.minecraft.resources.ResourceLocation key){String id=key.toString();return "friendsandfoes:moobloom".equals(id)?"minecraft:cow":id;}
}