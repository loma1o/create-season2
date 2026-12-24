package friends.maritime.mixin;

import com.lightning.northstar.contraption.rocket.RocketContraptionEntity;
import com.maxenonyme.createsubmarine.submarine.block.entity.renderer.CommandSubRenderer;
import dev.ashok.sablewaves.client.CurrentHud;
import dev.ashok.sablewaves.sea.SeaState;
import friends.maritime.FaceUnits;
import java.util.Locale;
import net.antopfr.advancedweather.content.item.almanac.WeatherAlmanacScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value=CommandSubRenderer.class,remap=false)
abstract class DiveSpeedMixin {
    @Redirect(method="render",at=@At(value="INVOKE",target=
            "Ljava/lang/String;format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;"))
    private String friends$vertical(Locale locale,String text,Object[] args){
        return text.equals("%+.1f m/s")?String.format(locale,"%+.1f km/h",FaceUnits.velocity(args))
                :String.format(locale,text,args);
    }
}

@Mixin(value=RocketContraptionEntity.class,remap=false)
abstract class RocketSpeedMixin {
    @Redirect(method="tickContraption",at=@At(value="INVOKE",target=
            "Ljava/lang/String;formatted([Ljava/lang/Object;)Ljava/lang/String;"))
    private String friends$rocket(String text,Object[] args){
        return text.equals("%2.1f m/s")?"%2.1f km/h".formatted(FaceUnits.velocity(args)):text.formatted(args);
    }
}

@Mixin(value=CurrentHud.class,remap=false)
abstract class CurrentDisplayMixin {
    @ModifyArg(method="draw",at=@At(value="INVOKE",target=
            "Ljava/lang/String;format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;"),index=1,require=2)
    private Object[] friends$display(Object[] values){return FaceUnits.velocity(values);}
    @ModifyArg(method="draw",at=@At(value="INVOKE",target=
            "Lnet/minecraft/network/chat/Component;literal(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;"),index=0,require=2)
    private String friends$currentUnit(String text){return text.replace(" m/s"," km/h");}
}

@Mixin(value=SeaState.class,remap=false)
abstract class CurrentReportMixin {
    @Redirect(method="flow",at=@At(value="INVOKE",target=
            "Ljava/lang/String;format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;"))
    private static String friends$flow(String text,Object[] args){
        return String.format(text.replace(" m/s"," km/h"),FaceUnits.velocity(args));
    }
}

@Mixin(value=WeatherAlmanacScreen.class,remap=false)
abstract class ReportUnitsMixin {
    @Redirect(method="renderRecordPage",at=@At(value="INVOKE",target=
            "Ljava/lang/String;format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;"))
    private String friends$bars(String text,Object[] args){return FaceUnits.bar(text,args);}
}
