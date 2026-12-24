package friends.maritime;

import com.maxenonyme.createsubmarine.submarine.config.HullStrengthConfig;
import dev.ryanhcode.sable.mixinterface.block_properties.BlockStateExtension;
import dev.simulated_team.simulated.mixin.accessor.BlockBehaviourAccessor;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertyTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** One figure per block, even with no goggles. Other mods may still show their other properties. */
@EventBusSubscriber(modid="friends_maritime_weather",value=Dist.CLIENT)
public final class BlockRatings {
    private static final String MASS="simulated.unit.mass", DEPTH="create_submarine.gui.goggles.base_depth",
            MAX_DEPTH="create_submarine.gui.goggles.max_depth";
    private BlockRatings(){}
    public static Component mass(BlockState state){
        // Same collision flag as Simulated. Never prime Sable's global shape cache
        // using a dummy world while hovering a context-sensitive item in JEI.
        double value=((BlockBehaviourAccessor)state.getBlock()).getHasCollision()
            ? ((BlockStateExtension)(Object)state).sable$getProperty(PhysicsBlockPropertyTypes.MASS.get()) : 0;
        String text=java.math.BigDecimal.valueOf(Double.isFinite(value)?value:0).stripTrailingZeros().toPlainString();
        return Component.translatable(MASS,text).withStyle(ChatFormatting.GRAY);
    }
    private static boolean contains(Component c,String key){
        if(c.getContents() instanceof TranslatableContents t && key.equals(t.getKey()))return true;
        for(var part:c.getSiblings())if(contains(part,key))return true;
        return false;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void onTooltip(ItemTooltipEvent event){
        if(event.getEntity()==null || !(event.getItemStack().getItem() instanceof BlockItem item))return;
        var state=item.getBlock().defaultBlockState();
        var lines=event.getToolTip();
        lines.removeIf(c->contains(c,DEPTH) || contains(c,MAX_DEPTH));
        if(lines.stream().noneMatch(c->contains(c,MASS)))lines.add(mass(state));
        if(!Screen.hasShiftDown())return;
        HullStrengthConfig.getFor(state).ifPresent(rating->{
            int depth=rating.maxWaterDepth();
            var color=depth<60?ChatFormatting.GOLD:depth<175?ChatFormatting.AQUA:ChatFormatting.GREEN;
            lines.add(Component.translatable(DEPTH).withStyle(ChatFormatting.GRAY).append(
                    Component.literal("  "+depth+" m").withStyle(color)));
        });
    }
}
