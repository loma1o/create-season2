package friends.maritime.mixin;

import com.teamabnormals.caverns_and_chasms.core.other.CCClientEvents;
import friends.maritime.DepthMeter;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(targets="com.teamabnormals.caverns_and_chasms.core.other.CCClientCompat$1",remap=false)
abstract class DepthNeedleMixin {
    @Redirect(method="unclampedCall",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/Entity;getY()D"))
    private double friends$scale(Entity entity){return DepthMeter.needle(entity);}
}

@Mixin(value=CCClientEvents.class,remap=false)
abstract class DepthReadoutMixin {
    private static final String FROM="Lcom/teamabnormals/caverns_and_chasms/core/registry/CCItems;DEPTH_GAUGE:Lnet/neoforged/neoforge/registries/DeferredItem;";
    private static final String TO="Lcom/teamabnormals/caverns_and_chasms/core/registry/CCItems;BAROMETER:Lnet/neoforged/neoforge/registries/DeferredItem;";
    @Redirect(method="onItemTooltip",
        slice=@Slice(from=@At(value="FIELD",target=FROM),to=@At(value="FIELD",target=TO)),
        at=@At(value="INVOKE",target="Ljava/util/List;add(Ljava/lang/Object;)Z"),allow=1)
    private static boolean friends$readout(List<Component> lines,Object original,ItemTooltipEvent event){
        var player=event.getEntity();
        if(player==null || player.level().dimension()!=Level.OVERWORLD)return lines.add((Component)original);
        lines.add(DepthMeter.summary(player));
        DepthMeter.addOres(lines,player);
        return true;
    }

    @Redirect(method="onItemUse",
        slice=@Slice(from=@At(value="FIELD",target=FROM),to=@At(value="FIELD",target=TO)),
        at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Player;displayClientMessage(Lnet/minecraft/network/chat/Component;Z)V"),allow=1)
    private static void friends$use(Player player,Component original,boolean overlay){
        player.displayClientMessage(player.level().dimension()==Level.OVERWORLD?DepthMeter.summary(player):original,overlay);
    }
}
