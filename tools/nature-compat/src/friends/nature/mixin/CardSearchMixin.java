package friends.nature.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import friends.nature.DisplayRules;
import mezz.jei.api.ingredients.ITypedIngredient;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.stream.Stream;

@Mixin(targets="mezz.jei.gui.ingredients.IngredientFilter",remap=false)
abstract class CardSearchMixin {
 @WrapMethod(method="getIngredientListUncached")
 private Stream<ITypedIngredient<?>> friends$search(String text,Operation<Stream<ITypedIngredient<?>>> original){
  var search=DisplayRules.search(text);
  return original.call(search.text()).filter(entry->{
   if(!(entry.getIngredient() instanceof ItemStack item))return !search.album()&&!search.cards();
   var id=BuiltInRegistries.ITEM.getKey(item.getItem());
   return search.show(id.getNamespace(),id.getPath());
  });
 }
}
