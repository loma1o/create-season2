package friends.maritime;

import com.simibubi.create.AllBlockEntityTypes;
import dev.engine_room.flywheel.api.visualization.VisualizerRegistry;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = "friends_maritime_weather", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PumpRenderSetup {
    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> VisualizerRegistry.setVisualizer(AllBlockEntityTypes.MECHANICAL_PUMP.get(), null));
    }
}
