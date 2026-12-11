package friends.maritime;
import java.util.*;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import com.simibubi.create.foundation.gui.ModularGuiLineBuilder;
import net.minecraft.network.chat.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class FishingDisplay extends DisplaySource {
    private static final DeferredRegister<DisplaySource> SOURCES=DeferredRegister.create(CreateRegistries.DISPLAY_SOURCE,"friends_maritime_weather");
    private static final java.util.function.Supplier<FishingDisplay> SOURCE=SOURCES.register("fishing_records",FishingDisplay::new);
    public static void register(IEventBus bus) {
        SOURCES.register(bus);
        bus.addListener((FMLCommonSetupEvent event)->event.enqueueWork(()->DisplaySource.BY_BLOCK.add(Blocks.BARREL,SOURCE.get())));
    }
    @Override public Component getName() {return Component.literal("Рыбалка: рекорды");}
    @Override public int getPassiveRefreshTicks() {return 100;}
    @Override public List<MutableComponent> provideText(DisplayLinkContext context,DisplayTargetStats stats) {
        if(!(context.level() instanceof ServerLevel level))return EMPTY;
        var config=context.sourceConfig();int index=config.getInt("FishSpecies");
        if(index==FishingSpecies.NAMES.size()+1)return FishingService.holderLines(FishingLedger.get(level.getServer()),config.getInt("FishPeriod")==1).stream()
            .limit(stats.maxRows()).map(Component::copy).toList();
        var species=new ArrayList<>(FishingSpecies.NAMES.keySet());String selected=index>=1&&index<=species.size()?species.get(index-1):"";
        return FishingService.lines(level.getServer(),config.getInt("FishPeriod")==1,selected).stream()
            .limit(stats.maxRows()).map(Component::copy).toList();
    }
    @Override public void initConfigurationWidgets(DisplayLinkContext context,ModularGuiLineBuilder builder,boolean firstLine) {
        if(firstLine) {
            builder.addSelectionScrollInput(0,137,(input,label)->input.forOptions(List.of(Component.literal("Текущий сезон"),Component.literal("За всё время"))),"FishPeriod");
        } else {
            var options=new ArrayList<Component>();options.add(Component.literal("Общий топ у пирса"));
            FishingSpecies.NAMES.values().forEach(name->options.add(Component.literal(name)));
            options.add(Component.literal("По числу рекордов"));
            builder.addSelectionScrollInput(0,137,(input,label)->input.forOptions(options),"FishSpecies");
        }
    }
}
