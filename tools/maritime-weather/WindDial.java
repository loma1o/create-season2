package friends.maritime;

import dev.ryanhcode.sable.companion.SableCompanion;
import net.antopfr.advancedweather.content.block.sensor.IWeatherSensor;
import net.antopfr.advancedweather.content.block.station.WeatherStationScreen;
import net.antopfr.advancedweather.util.UnitFormat;
import net.antopfr.advancedweather.weather.wind.WindField;
import net.antopfr.advancedweather.weather.wind.WindSample;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** A client preference. Automation, archives and sail physics always receive the actual field. */
@EventBusSubscriber(value=Dist.CLIENT,modid="friends_maritime_weather")
public final class WindDial {
    private WindDial(){}
    public interface SensorView { BlockEntity friends$windSensor(); }
    private static boolean apparent(){return SeaVisualConfig.APPARENT_WIND.get();}
    public static Component label(){
        return Component.translatable(apparent()?"friends.wind.apparent":"friends.wind.true");
    }
    public static Component hint(){
        return Component.translatable(apparent()?"friends.wind.apparent.hint":"friends.wind.true.hint");
    }
    public static void toggle(){
        SeaVisualConfig.APPARENT_WIND.set(!apparent());
        SeaVisualConfig.SPEC.save();
    }
    public static WindSample at(Level level,BlockPos pos){
        return Wind.atInstrument(level,pos,apparent());
    }
    static WindSample inHand(){
        var mc=Minecraft.getInstance();
        var player=mc.player;
        var level=mc.level;
        if(player==null || !Wind.active(level))return null;
        var air=WindField.sample(level,Wind.measurementBlock(level,player.blockPosition()));
        if(!apparent())return air;
        var helper=SableCompanion.INSTANCE;
        var containing=helper.getContaining(player);
        var ship=containing!=null?containing:helper.getTrackingOrVehicleSubLevel(player);
        if(ship==null)return air;
        // A passenger is normally in world space. Point velocity requires ship coordinates.
        var local=containing==null ? ship.logicalPose().transformPositionInverse(player.position()) : player.position();
        return Wind.relative(air,helper.getVelocity(level,ship,local));
    }
    public static String handText(float kmh){
        String value=UnitFormat.wind(kmh);
        var air=inHand();
        return air==null?value:value+Wind.label(Wind.bearing(air))+(apparent()?" · "+
            Component.translatable("friends.wind.board").getString():"");
    }
    @SubscribeEvent public static void init(ScreenEvent.Init.Post event){
        var screen=event.getScreen();
        if(!Wind.active(Minecraft.getInstance().level))return;
        BlockEntity be=screen instanceof SensorView view ? view.friends$windSensor() : null;
        if(!(screen instanceof WeatherStationScreen) &&
           !(be instanceof IWeatherSensor s && s.getSensorType()==IWeatherSensor.SensorType.ANEMOMETER))return;
        int y=Math.min(screen.height-22,screen.height/2+(be==null?88:72));
        if(y<screen.height/2+(be==null?68:51))return;
        Button button=new Button(screen.width/2-91,y,182,19,label(),b->toggle(),s->label().copy()){
            @Override public void renderWidget(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float dt){
                var text=label().copy();
                if(be!=null && !be.isRemoved() && be.getLevel()!=null)
                    text.append(Wind.label(Wind.bearing(at(be.getLevel(),be.getBlockPos()))));
                setMessage(text);
                super.renderWidget(g,mx,my,dt);
            }
        };
        button.setTooltip(Tooltip.create(Component.translatable("friends.wind.toggle")));
        event.addListener(button);
    }
}
