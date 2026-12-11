package friends.maritime;
import com.simibubi.create.content.contraptions.ContraptionHandler;
import com.simibubi.create.content.contraptions.ContraptionHandlerClient;
import com.simibubi.create.foundation.utility.RaycastHelper;
import dev.ryanhcode.sable.Sable;
import net.createmod.catnip.data.Couple;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import rbasamoyai.createbigcannons.cannon_control.contraption.PitchOrientedContraptionEntity;

public final class CannonPickRay {
    private CannonPickRay() {}
    public static boolean visible(double cannonDistance, double blockDistance, double reach) {
        return Double.isFinite(cannonDistance) && cannonDistance>=0 && cannonDistance<=reach+1e-4
            && (blockDistance==Double.POSITIVE_INFINITY || cannonDistance<=blockDistance+1e-4);
    }
    public static Couple<Vec3> repair(LocalPlayer player, Couple<Vec3> original) {
        var level=Minecraft.getInstance().level;
        if (level==null) return original;
        Vec3 start=player.getEyePosition();double reach=player.blockInteractionRange();
        Vec3 end=RaycastHelper.getTraceTarget(player,reach,start);
        Vec3 worldStart=Sable.HELPER.projectOutOfSubLevel(level,start);
        Vec3 worldEnd=Sable.HELPER.projectOutOfSubLevel(level,end);
        double nearest=Double.POSITIVE_INFINITY;
        for (var reference:ContraptionHandler.loadedContraptions.get(level).values()) {
            var entity=reference.get();
            if (!(entity instanceof PitchOrientedContraptionEntity)) continue;
            var hit=ContraptionHandlerClient.rayTraceContraption(start,end,entity);
            if(hit==null)continue;
            Vec3 worldHit=Sable.HELPER.projectOutOfSubLevel(level,entity.toGlobalVector(hit.getLocation(),1f));
            nearest=Math.min(nearest,worldStart.distanceTo(worldHit));
        }
        if (!Double.isFinite(nearest)||nearest>reach+1e-4) return original;
        // Recast world and ship blocks instead of trusting an already transformed background hit.
        // A wall in front still wins; only a background block may no longer shorten the cannon ray.
        var block=level.clip(new ClipContext(worldStart,worldEnd,ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,player));
        double obstruction=block.getType()==HitResult.Type.MISS?Double.POSITIVE_INFINITY:
            worldStart.distanceTo(Sable.HELPER.projectOutOfSubLevel(level,block.getLocation()));
        return visible(nearest,obstruction,reach)?Couple.create(start,end):original;
    }
}
