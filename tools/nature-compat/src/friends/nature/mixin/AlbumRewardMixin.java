package friends.nature.mixin;
import friends.nature.PackAlbum;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import team.tnt.collectorsalbum.platform.PlatformPlayerHelper;

@Mixin(targets="team.tnt.collectorsalbum.network.C2S_CompleteOpeningCardPack",remap=false)
abstract class AlbumRewardMixin {
 @Redirect(method="onPacketReceived",at=@At(value="INVOKE",target="Lteam/tnt/collectorsalbum/platform/PlatformPlayerHelper;giveItemStackOrDrop(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)V"))
 private void friends$album(Player player,ItemStack stack){
  PackAlbum.store(player,stack);
  if(!stack.isEmpty())PlatformPlayerHelper.giveItemStackOrDrop(player,stack);
 }
}