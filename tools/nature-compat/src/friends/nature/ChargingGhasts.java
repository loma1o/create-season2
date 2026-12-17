package friends.nature;

import friends.nature.mixin.GhastGoalsAccess;
import java.util.EnumSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

@EventBusSubscriber(modid="friends_nature_compat")
public final class ChargingGhasts {
    private static final String CHARGER = "friends_kamikaze";
    private static final int WINDUP_TICKS = 40;

    @SubscribeEvent
    public static void select(FinalizeSpawnEvent event) {
        if (!event.isSpawnCancelled() && event.getSpawnType() == MobSpawnType.NATURAL
                && event.getEntity() instanceof Ghast ghast
                && ghast.level().dimension() == Level.NETHER && ghast.getRandom().nextInt(5) == 0) {
            ghast.addTag(CHARGER);
        }
    }

    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Ghast ghast)
                || !ghast.getTags().contains(CHARGER)) return;
        var goals = ((GhastGoalsAccess)ghast).friends$goalSelector();
        goals.removeAllGoals(goal -> true);
        goals.addGoal(0, new Charge(ghast, level));
    }

    private static final class Charge extends Goal {
        private final Ghast ghast;
        private final ServerLevel level;
        private ServerPlayer target;
        private int age;

        private Charge(Ghast ghast, ServerLevel level) {
            this.ghast = ghast;
            this.level = level;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override public boolean canUse() {
            target = null;
            double range = 32 * 32;
            for (ServerPlayer player : level.players()) {
                double distance = ghast.distanceToSqr(player);
                if (distance < range && eligible(player) && ghast.hasLineOfSight(player)) {
                    range = distance;
                    target = player;
                }
            }
            return target != null;
        }

        @Override public boolean canContinueToUse() {
            return target != null && target.level() == level && eligible(target)
                && ghast.distanceToSqr(target) < 40 * 40 && ghast.hasLineOfSight(target) && age < 140;
        }

        private boolean eligible(ServerPlayer player) {
            return player.isAlive() && !player.isCreative() && !player.isSpectator();
        }

        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override public void start() {
            age = 0;
            ghast.setCharging(true);
            level.playSound(null, ghast.blockPosition(), SoundEvents.GHAST_WARN, SoundSource.HOSTILE, 3f, .8f);
        }

        @Override public void stop() {
            target = null;
            ghast.setCharging(false);
            ghast.setDeltaMovement(Vec3.ZERO);
        }

        @Override public void tick() {
            if (target == null) return;
            ghast.getLookControl().setLookAt(target, 30f, 30f);
            Vec3 delta = target.getEyePosition().subtract(ghast.getBoundingBox().getCenter());
            if (++age <= WINDUP_TICKS) {
                ghast.setDeltaMovement(Vec3.ZERO);
                return;
            }
            if (delta.lengthSqr() <= 2.8 * 2.8) {
                burst();
                ghast.discard();
                return;
            }
            ghast.setDeltaMovement(delta.normalize().scale(.48));
        }

        private void burst() {
            Vec3 center = ghast.getBoundingBox().getCenter();
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 1, 0, 0, 0, 0);
            level.playSound(null, ghast.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 3f, 1f);
            var source = level.damageSources().explosion(ghast, ghast);
            for (ServerPlayer player : level.players()) {
                double distance = center.distanceTo(player.getBoundingBox().getCenter());
                if (distance < 4 && eligible(player) && ghast.hasLineOfSight(player)) {
                    player.hurt(source, (float)(12 - 2 * distance));
                    player.knockback(.6, center.x - player.getX(), center.z - player.getZ());
                }
            }
        }
    }
}
