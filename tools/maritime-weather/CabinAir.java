package friends.maritime;

import com.momosoftworks.coldsweat.common.blockentity.HearthBlockEntity;
import com.momosoftworks.coldsweat.util.world.WorldHelper;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/** Cold Sweat computes the climate in world space but stores the air paths in plot space. */
public final class CabinAir {
    private CabinAir(){}
    private static final Map<SubLevelAccess,Map<HearthBlockEntity,Boolean>> onboard=new WeakHashMap<>();
    private record Probe(ServerLevel level,BlockPos world,SubLevelAccess ship,BlockPos local){}
    private static final ThreadLocal<Probe> current=new ThreadLocal<>();

    public static void register(HearthBlockEntity heater,boolean add){
        if(!(heater.getLevel() instanceof ServerLevel level) || !level.getServer().isSameThread())return;
        var ship=SableCompanion.INSTANCE.getContaining(level,heater.getBlockPos());
        if(ship==null)return;
        if(add)onboard.computeIfAbsent(ship,k->new WeakHashMap<>()).put(heater,true);
        else {
            var set=onboard.get(ship);
            if(set!=null)set.remove(heater);
        }
    }

    public static BlockPos hand(ServerPlayer player){
        var helper=SableCompanion.INSTANCE;
        if(helper.getContaining(player)!=null)return player.blockPosition();
        var ship=helper.getTrackingOrVehicleSubLevel(player);
        if(ship==null)return player.blockPosition();
        return BlockPos.containing(ship.logicalPose().transformPositionInverse(player.position().add(0,0.35,0)));
    }

    static double temperature(ServerLevel level,BlockPos world,BlockPos raw){
        var ship=SableCompanion.INSTANCE.getContaining(level,raw);
        if(ship==null)return WorldHelper.getTemperatureAt(level,world);
        Probe previous=current.get();
        current.set(new Probe(level,world,ship,raw));
        try{return WorldHelper.getTemperatureAt(level,world);}
        finally{
            if(previous==null)current.remove();
            else current.set(previous);
        }
    }

    /** null delegates all other calls and all land measurements to the original lookup. */
    public static List<HearthBlockEntity> sources(Level level,BlockPos world){
        Probe p=current.get();
        if(p==null || level!=p.level || !world.equals(p.world))return null;
        var set=onboard.get(p.ship);
        if(set==null || set.isEmpty())return List.of();
        var found=new ArrayList<HearthBlockEntity>();
        for(var heater:set.keySet()){
            if(heater.isRemoved() || heater.getLevel()!=level || !heater.hasSmokestack() ||
               SableCompanion.INSTANCE.getContaining(level,heater.getBlockPos())!=p.ship)continue;
            if(heater.getPathLookup().get(p.local)!=null)found.add(heater);
        }
        // The native caller still decides fuel, insulation, warmup and the comfort threshold.
        return found;
    }
}
