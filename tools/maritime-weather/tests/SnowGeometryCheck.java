import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SnowGeometryCheck {
    static int checks;
    static void check(boolean value, String name) {
        if (!value) throw new AssertionError(name);
        checks++;
    }
    static boolean blocked(Map<BlockPos,VoxelShape> blocks, Vec3 start, Vec3 end) {
        return BlockGetter.traverseBlocks(start, end, blocks, (map, pos) -> {
            var shape = map.get(pos);
            return shape != null && shape.clip(start, end, pos) != null ? Boolean.TRUE : null;
        }, map -> Boolean.FALSE);
    }
    public static void main(String[] args) {
        var pane = Shapes.box(0.4375, 0, 0, 0.5625, 1, 1);
        var start = new Vec3(0.5895, 0.5, 0.5);
        var sky = new Vec3(start.x, 6, start.z);
        check(!blocked(Map.of(BlockPos.ZERO,pane), start, sky), "pane does not shelter its exterior face");
        check(blocked(Map.of(new BlockPos(0,2,0),Shapes.block()), start, sky), "roof over pane blocks deposition");
        check(blocked(Map.of(new BlockPos(0,2,0),Shapes.box(0,0.5,0,1,1,1)), start, sky), "upper slab roof");
        check(!blocked(Map.of(new BlockPos(1,2,0),Shapes.block()), start, sky), "adjacent roof alone does not close exterior");
        check(blocked(Map.of(new BlockPos(2,1,0),Shapes.block()), start, start.add(8,4,0)), "upwind wall blocks slanted snowfall");
        check(blocked(Map.of(new BlockPos(2,1,0),pane), start, start.add(8,4,0)), "upwind pane blocks slanted snowfall");
        for (var n : new Vec3[]{new Vec3(1,0,0),new Vec3(-1,0,0),new Vec3(0,0,1),new Vec3(0,0,-1),new Vec3(0,1,0)}) {
            boolean top=n.y==1;
            var right=top ? new Vec3(1,0,0) : new Vec3(n.z,0,-n.x);
            var up=top ? new Vec3(0,0,-1) : new Vec3(0,1,0);
            check(right.cross(up).dot(n)>0, "exterior winding");
            check(right.cross(up.scale(-1)).dot(n)<0, "interior winding");
        }
        System.out.println("PASS: "+checks+" real Minecraft geometry checks; no game/world launched");
    }
}
