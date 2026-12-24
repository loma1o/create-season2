package friends.maritime.mixin;

import friends.maritime.ClientReadings;
import net.antopfr.advancedweather.client.render.InstrumentItemRenderer;
import net.antopfr.advancedweather.content.item.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value=ThermometerItem.class,remap=false)
abstract class HandThermometerItemMixin {
    @Redirect(method={"readout"},at=@At(value="INVOKE",target=
        "Lnet/antopfr/advancedweather/client/state/ClientAtmosphereState;getLocalTemperature()F"))
    private static float friends$temperature(){return ClientReadings.portable();}
    @Redirect(method={"readout"},at=@At(value="INVOKE",target=
        "Lnet/antopfr/advancedweather/client/state/ClientAtmosphereState;getLocalHumidity()F"))
    private static float friends$humidity(){return ClientReadings.humidity();}
    @Redirect(method={"readout"},at=@At(value="INVOKE",target=
        "Lnet/antopfr/advancedweather/client/wind/ClientWind;localKmh()F"))
    private static float friends$wind(){return ClientReadings.wind();}
}

@Mixin(value=BarometerItem.class,remap=false)
abstract class HandBarometerItemMixin {
    @Redirect(method={"use","appendHoverText"},at=@At(value="INVOKE",target=
        "Ljava/lang/String;format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;"))
    private String friends$bars(String text,Object[] args){return friends.maritime.FaceUnits.bar(text,args);}
    @Redirect(method={"use","appendHoverText"},at=@At(value="INVOKE",target=
        "Lnet/antopfr/advancedweather/client/state/ClientAtmosphereState;getLocalPressure()F"))
    private float friends$pressure(){return ClientReadings.pressure();}
}

@Mixin(value=HygrometerItem.class,remap=false)
abstract class HandHygrometerItemMixin {
    @Redirect(method={"use","appendHoverText"},at=@At(value="INVOKE",target=
        "Lnet/antopfr/advancedweather/client/state/ClientAtmosphereState;getLocalHumidity()F"))
    private float friends$humidity(){return ClientReadings.humidity();}
}

@Mixin(value=AnemometerItem.class,remap=false)
abstract class HandAnemometerItemMixin {
    @Redirect(method={"use","appendHoverText"},at=@At(value="INVOKE",target=
        "Lnet/antopfr/advancedweather/util/UnitFormat;wind(F)Ljava/lang/String;"))
    private String friends$flow(float kmh){return friends.maritime.WindDial.handText(kmh);}
    @Redirect(method={"use","appendHoverText"},at=@At(value="INVOKE",target=
        "Lnet/antopfr/advancedweather/client/wind/ClientWind;localKmh()F"))
    private float friends$wind(){return ClientReadings.wind();}
}

@Mixin(value=InstrumentItemRenderer.class,remap=false)
abstract class HandInstrumentItemRendererMixin {
    @Redirect(method={"updateSmoothing"},at=@At(value="INVOKE",target=
        "Lnet/antopfr/advancedweather/client/state/ClientAtmosphereState;getLocalPressure()F"))
    private float friends$pressure(){return ClientReadings.pressure();}
    @Redirect(method={"updateSmoothing"},at=@At(value="INVOKE",target=
        "Lnet/antopfr/advancedweather/client/state/ClientAtmosphereState;getLocalTemperature()F"))
    private float friends$temperature(){return ClientReadings.portable();}
    @Redirect(method={"updateSmoothing"},at=@At(value="INVOKE",target=
        "Lnet/antopfr/advancedweather/client/state/ClientAtmosphereState;getLocalHumidity()F"))
    private float friends$humidity(){return ClientReadings.humidity();}
    @Redirect(method={"updateSmoothing"},at=@At(value="INVOKE",target=
        "Lnet/antopfr/advancedweather/client/wind/ClientWind;localKmh()F"))
    private float friends$wind(){return ClientReadings.wind();}
}
