package friends.maritime.mixin;
import friends.maritime.Wind;
import friends.maritime.StationReading;

import net.antopfr.advancedweather.client.wind.ClientWind;
import net.antopfr.advancedweather.content.block.station.WeatherStationBlockEntity;
import net.antopfr.advancedweather.content.block.station.WeatherStationScreen;
import net.antopfr.advancedweather.util.Key;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(value = WeatherStationScreen.class, remap = false)
abstract class StationScreenMixin {
    @Shadow @Final private WeatherStationBlockEntity station;

    @Redirect(method = {"tick", "render"}, at = @At(value = "INVOKE",
        target = "Lnet/antopfr/advancedweather/client/wind/ClientWind;regionalKmh()F"), require = 2)
    private float measuredSpeed() {
        if (!Wind.active(station.getLevel())) return ClientWind.regionalKmh();
        float speed = ((StationReading)station).friends$speed();
        return speed >= 0 ? speed : Wind.atInstrument(station.getLevel(), station.getBlockPos()).speedKmh();
    }

    @ModifyArgs(method = "render", at = @At(value = "INVOKE", target =
        "Lnet/antopfr/advancedweather/content/block/station/WeatherStationScreen;drawStat(Lnet/minecraft/client/gui/GuiGraphics;IIILjava/lang/String;Ljava/lang/String;ILjava/lang/String;I)V"))
    private void showBearing(Args args) {
        if (Wind.active(station.getLevel()) && Key.t("advancedweather.wind").equals(args.get(4))
                && !"-".equals(args.get(5))) {
            String value = args.get(5);
            args.set(5, value + Wind.label(((StationReading)station).friends$bearing()));
        }
    }
}
