package friends.nature.mixin;

import java.util.*;
import friends.maritime.FishingLedger;
import friends.maritime.FishingSpecies;
import friends.nature.Journal;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=FishingLedger.class,remap=false)
abstract class JournalMixin implements Journal.Source {
    @Shadow @Final private Map<String,FishingLedger.Catch> season;
    @Shadow @Final private Map<String,FishingLedger.Catch> alltime;
    @Shadow public int seasonNumber;
    @Unique private final Journal friends$journal=new Journal();
    public String friends$snapshot(UUID viewer,int requested){
        return friends$journal.snapshot(viewer,requested,seasonNumber,season.values(),alltime.values());
    }
    @Inject(method="caught",at=@At("TAIL"))
    private void friends$record(UUID id,String name,String species,int grams,CallbackInfo ci){
        if(grams>0&&FishingSpecies.NAMES.containsKey(species)){friends$journal.add(id,grams);friends.nature.Reel.caught(id,species,seasonNumber);}
    }
    @Inject(method="nextSeason",at=@At("HEAD"))
    private void friends$close(CallbackInfo ci){friends$journal.close(seasonNumber,season.values());}
    @Inject(method="save",at=@At("RETURN"))
    private void friends$save(CompoundTag t,HolderLookup.Provider lookup,CallbackInfoReturnable<CompoundTag> cir){
        friends$journal.save(cir.getReturnValue());
    }
    @Inject(method="load",at=@At("RETURN"))
    private static void friends$load(CompoundTag t,HolderLookup.Provider lookup,CallbackInfoReturnable<FishingLedger> cir){
        ((Journal.Source)(Object)cir.getReturnValue()).friends$read(t);
    }
    public void friends$read(CompoundTag t){friends$journal.load(t);}
}
