package friends.maritime;
import dev.throughmud.NativeTerrainBlock;
import dev.throughmud.Ruts;
import dev.throughmud.SoilBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class BodyCutScope {
    private static final class State { boolean active; }
    private static final ThreadLocal<State> STATE=ThreadLocal.withInitial(State::new);
    private BodyCutScope() {}
    public static boolean active() { return STATE.get().active; }
    public static boolean enter() { var state=STATE.get();boolean old=state.active;state.active=true;return old; }
    public static void restore(boolean old) { STATE.get().active=old; }
    public static boolean soft(Level level,BlockPos pos,BlockState state) {
        if(state.getBlock() instanceof NativeTerrainBlock terrain) {
            var entity=level.getBlockEntity(pos);
            state=entity instanceof SoilBlockEntity soil && soil.roadMaterial()!=null?soil.roadMaterial():terrain.material();
        }
        return Ruts.isSoil(state)||Ruts.isSnow(state);
    }
}
