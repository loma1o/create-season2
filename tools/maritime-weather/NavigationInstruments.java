package friends.maritime.mixin;

import dev.ryanhcode.sable.companion.SableCompanion;
import dev.simulated_team.simulated.content.blocks.nav_table.NavTableBlockEntity;
import dev.simulated_team.simulated.content.navigation_targets.CompassNavigationTarget;
import dev.simulated_team.simulated.index.SimDataComponents;
import friends.maritime.Readings;
import friends.maritime.Wind;
import java.util.Locale;
import net.mehvahdjukaar.supplementaries.common.items.AltimeterItem;
import net.mehvahdjukaar.supplementaries.common.items.SpeedometerItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=CompassNavigationTarget.class,remap=false)
abstract class NavigationNorthMixin {
    @Inject(method="getTarget",at=@At("HEAD"),cancellable=true)
    private void friends$north(NavTableBlockEntity table, ItemStack stack, CallbackInfoReturnable<Vec3> ci){
        if(!stack.is(Items.COMPASS) || stack.has(SimDataComponents.LODESTONE_COMPASS_SUBLEVEL_TRACKER))return;
        var level=table.getLevel();
        if(level==null)return;
        var target=stack.get(DataComponents.LODESTONE_TRACKER);
        if(target!=null){
            ci.setReturnValue(target.target().filter(p->p.dimension()==level.dimension())
                    .map(p->p.pos().getCenter()).orElse(null));
            return;
        }
        // Keep a constant direction as the table moves. Never request the virtual target chunk.
        var here=SableCompanion.INSTANCE.projectOutOfSubLevel(level,table.getBlockPos().getCenter());
        ci.setReturnValue(here.add(0,0,-10000));
    }
}

@Mixin(value=AltimeterItem.class,remap=false)
abstract class PocketAltimeterMixin {
    @Redirect(method="use",at=@At(value="INVOKE",target=
        "Lnet/minecraft/world/entity/player/Player;displayClientMessage(Lnet/minecraft/network/chat/Component;Z)V"))
    private void friends$altitude(Player player, Component ignored, boolean overlay){
        var level=player.level();
        var pos=Wind.measurementBlock(level,player.blockPosition());
        int y=pos.getY();
        player.displayClientMessage(Component.literal(String.format(Locale.ROOT,"%+d m  (Y %d)",
                (int)Readings.elevation(level,y),y)),overlay);
    }
}

@Mixin(value=SpeedometerItem.class,remap=false)
abstract class PocketSpeedMixin {
    @Shadow private static double getBPS(Entity entity){throw new AssertionError();}
    @Inject(method="calculateSpeed",at=@At("HEAD"),cancellable=true)
    private void friends$reading(Player player, Entity target, CallbackInfo ci){
        double speed=getBPS(target);
        var helper=SableCompanion.INSTANCE;
        var ship=helper.getTrackingOrVehicleSubLevel(target);
        if(ship!=null && target.isPassenger()){
            var base=target.getVehicle();
            var pos=base.position();
            if(helper.getContaining(base)==null)pos=ship.logicalPose().transformPositionInverse(pos);
            double absolute=helper.getVelocity(target.level(),ship,pos).length();
            if(Double.isFinite(absolute))speed=absolute;
        }
        player.displayClientMessage(Component.literal(String.format(Locale.ROOT,"%.1f km/h",Readings.kmh(speed))),true);
        ci.cancel();
    }
}
