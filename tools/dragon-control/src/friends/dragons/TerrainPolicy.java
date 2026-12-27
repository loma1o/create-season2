package friends.dragons;

import net.magister.liberanimalium.attack.entity.AttackProjectileEntity;
import net.magister.liberanimalium.chassis.FaunaCreature;
import net.magister.liberanimalium.core.FaunaBody;
import net.minecraft.world.entity.player.Player;
import net.magister.liberanimalium.config.WorldRules;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.nbt.CompoundTag;

/** Terrain permission follows the player action, not the current rider at impact. */
public final class TerrainPolicy {
    private static final String PLAYER_SHOT = "friends_dragons_player_shot";
    private TerrainPolicy() {}

    public static boolean allowed(boolean playerAction, boolean nativePermission) {
        return playerAction && nativePermission;
    }

    public static boolean steered(Entity source) {
        // FAUNA 1.4 separates steering from ownership. A tame passenger or a
        // wild dragon's autonomous attack must never authorize terrain damage.
        return source instanceof FaunaCreature dragon
                && dragon.getControllingPassenger() instanceof Player rider
                && dragon.isOwnedBy(rider) && FaunaBody.steered(dragon);
    }

    public static void record(CompoundTag data, boolean playerAction) {
        data.putBoolean(PLAYER_SHOT, playerAction);
    }

    public static boolean recorded(CompoundTag data) {
        return data.getBoolean(PLAYER_SHOT);
    }

    public static void stamp(AttackProjectileEntity projectile) {
        // Called once after the native owner constructor. NeoForge persists this tag.
        record(projectile.getPersistentData(), steered(projectile.getOwner()));
    }

    public static boolean playerAction(Entity source) {
        if (source instanceof AttackProjectileEntity projectile) {
            // Absent flags (including old projectiles) fail closed. Mounting later
            // cannot authorize an AI shot; dismounting does not revoke a fired shot.
            return recorded(projectile.getPersistentData());
        }
        return steered(source);
    }

    public static boolean fire(Level level, Entity source) {
        return allowed(playerAction(source), WorldRules.maySetFire(level));
    }

    public static boolean breaks(Level level, Entity source) {
        return allowed(playerAction(source), WorldRules.mayBreakBlocks(level));
    }
}
