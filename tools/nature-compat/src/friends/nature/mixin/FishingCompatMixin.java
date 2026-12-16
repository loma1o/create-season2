package friends.nature.mixin;
import friends.maritime.FishingCompat;
import friends.nature.FishCatalog;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=FishingCompat.class,remap=false)
abstract class FishingCompatMixin {
 @Inject(method="caught",at=@At("HEAD"),cancellable=true)
 private static void friends$manual(net.minecraft.server.MinecraftServer server,java.util.List<net.minecraft.world.item.ItemStack> loot,org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){
  if(!friends.nature.Reel.personal()){ci.cancel();return;}
  if(server==null||server.getFunctions().get(ResourceLocation.parse("reelrivals:catch/process")).isEmpty())return;
  for(var item:loot){
   var key=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item.getItem());
   String id=switch(key.toString()){
    case "minecraft:cod" -> "cod";
    case "minecraft:salmon" -> "salmon";
    case "minecraft:pufferfish" -> "puffer";
    case "minecraft:tropical_fish" -> "tropical";
    default -> null;
   };
   if(id==null)continue;
   var type=net.minecraft.core.component.DataComponents.CUSTOM_DATA;
   if(item.has(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA)||
       item.getOrDefault(type,net.minecraft.world.item.component.CustomData.EMPTY).copyTag().contains("reelrivals"))continue;
   net.minecraft.world.item.component.CustomData.update(type,item,t->{
    var fresh=new net.minecraft.nbt.CompoundTag();
    fresh.putString("species",id);fresh.putBoolean("common",true);fresh.putBoolean("unweighed",true);
    t.put("reelrivals",fresh);
   });
  }
 }
 @Inject(method="species",at=@At("HEAD"),cancellable=true)
 private static void friends$species(ResourceLocation item,CallbackInfoReturnable<String> cir){
  String species=FishCatalog.ITEMS.get(item.toString());if(species!=null)cir.setReturnValue(species);
 }
}
