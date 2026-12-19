package friends.nature;

import com.mojang.logging.LogUtils;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public final class EntityPoseRecovery {
    private EntityPoseRecovery() {}
    private static final Set<EntityType<?>> reported = new HashSet<>();

    // Only on a mismatch. Use the normal pop path for Sodium's pose pool
    // and FancyMenu's parallel transforms. Never clear or rebuild the stack.
    public static int restore(Deque<?> frames, Object root, Runnable pop) {
        if (root == null || frames.peekFirst() != root || frames.size() < 2) return 0;
        int extra = frames.size() - 1;
        for (int i = 0; i < extra; i++) {
            if (frames.peekFirst() != root || frames.size() != extra + 1 - i) {
                throw new IllegalStateException("Entity pose stack changed during recovery");
            }
            pop.run();
        }
        if (frames.size() != 1 || frames.peekFirst() != root) {
            throw new IllegalStateException("Entity pose stack lost its original root");
        }
        return extra;
    }

    // Render-thread only. Report once per type without retaining any entities.
    public static void report(Entity entity, int extra) {
        if (!reported.add(entity.getType())) return;
        LogUtils.getLogger().warn("[FriendsPose] Recovered {} extra pose(s) after rendering type={} class={} id={} passenger={}",
                extra, BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()),
                entity.getClass().getName(), entity.getId(), entity.isPassenger());
    }
}
