package friends.nature;

import com.createengines.registry.CEDataMaps;
import com.cxw.aeroengineering.registry.ModFluids;
import com.jesz.createdieselgenerators.CDGRegistries;
import com.jesz.createdieselgenerators.fuel_type.FuelType;
import dev.propulsionteam.propulsionsimulated.content.thruster.ThrusterFuelManager;
import io.github.hadron13.petrochem.blocks.small_engine.EngineFuelRecipe;
import io.github.hadron13.petrochem.register.PetrochemRecipeTypes;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;

/** Read the installed registries. No recipe lookup during world or engine ticks. */
@EventBusSubscriber(modid="friends_nature_compat",value=Dist.CLIENT)
public final class FuelGuide {
    private FuelGuide(){}
    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event){
        if(!Screen.hasShiftDown() || event.getEntity()==null ||
                !(event.getItemStack().getItem() instanceof BucketItem))return;
        FluidUtil.getFluidContained(event.getItemStack()).ifPresent(stack->
                show(stack,event.getEntity().level(),event.getToolTip()));
    }
    private static String num(double n){
        String s=String.format(Locale.ROOT,"%.2f",n);
        return s.endsWith(".00") ? s.substring(0,s.length()-3) :
               s.endsWith("0") ? s.substring(0,s.length()-1) : s;
    }
    private static void line(List<Component> lines,String key,Object... values){
        lines.add(Component.translatable("friends.fuel."+key,values).withStyle(ChatFormatting.AQUA));
    }
    private static void show(FluidStack stack,Level level,List<Component> lines){
        if(stack.isEmpty())return;
        var fluid=stack.getFluid();
        var cdg=level.registryAccess().lookup(CDGRegistries.FUEL_TYPE)
                .map(r->FuelType.getTypeFor(r,fluid)).orElse(FuelType.EMPTY);
        if(cdg!=FuelType.EMPTY && cdg.normal().speed()>0){
            var v=cdg.normal();
            line(lines,"cdg",num(v.speed()),num(v.strength()),num(v.burn()*20));
            line(lines,"sizes",num(cdg.modular().strength()),num(cdg.huge().strength()));
        }
        var ce=CEDataMaps.fuel(fluid);
        if(ce!=null)line(lines,"ce",num(ce.energyPerMb()),num(ce.airPerMb()));
        if(ModFluids.isAviationKerosene(stack)){
            boolean aviation=fluid.isSame(ModFluids.AVIATION_KEROSENE.get());
            line(lines,"jet",num(.5+JetBurn.running(15,aviation)));
        }
        var jet=ThrusterFuelManager.getProperties(fluid);
        if(jet!=null)line(lines,"ps",num(jet.thrustMultiplier()),num(jet.consumptionMultiplier()));
        var ns=com.lightning.northstar.contraption.FuelType.getFuelType(fluid);
        if(ns!=null){
            if(ns.combustionEngineRpm()>0 && ns.combustionEngineUse()>0)
                line(lines,"ns",num(ns.combustionEngineRpm()),num(ns.combustionEngineUse()*20));
            if(ns.gjPerMb()>0)line(lines,"rocket",num(ns.gjPerMb()));
        }
        petro(level,stack,lines,PetrochemRecipeTypes.DIESEL_ENGINE_FUEL,"pc_diesel");
        petro(level,stack,lines,PetrochemRecipeTypes.GASOLINE_ENGINE_FUEL,"pc_gas");
    }
    private static void petro(Level level,FluidStack stack,List<Component> lines,PetrochemRecipeTypes type,String key){
        for(var entry:level.getRecipeManager().getAllRecipesFor(type.getType())){
            if(entry.value() instanceof EngineFuelRecipe fuel && fuel.match(stack)){
                line(lines,key,num(20*fuel.getConsumptionRate()));
                break;
            }
        }
    }
}
