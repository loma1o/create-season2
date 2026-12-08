import friends.maritime.HullSnowFace;
import friends.maritime.UndersideSnow;
import java.util.Map;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Actual shipped helpers and Minecraft shape intersections; no client or world. */
public class UndersideSnowCheck {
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
    static boolean exposed(Map<BlockPos,VoxelShape> hull, Map<BlockPos,VoxelShape> terrain,
                           Vec3 start, double wx, double wz, UnaryOperator<Vec3> toWorld,
                           UnaryOperator<Vec3> toLocal) {
        return UndersideSnow.exterior(start, -3, (a,b)->blocked(hull,a,b))
                && UndersideSnow.exposed(start, toWorld.apply(start), wx, wz, toLocal,
                (a,b)->blocked(hull,a,b), (a,b)->blocked(terrain,a,b));
    }
    public static void main(String[] args) {
        // Full block, upper/lower slab, vertical slab, narrow pane, asymmetric sub-box.
        for (var box : new AABB[]{new AABB(0,0,0,1,1,1), new AABB(0,.5,0,1,1,1),
                new AABB(0,0,0,1,.5,1), new AABB(0,0,0,.5,1,1),
                new AABB(.4375,0,0,.5625,1,1), new AABB(.1,.2,.3,.7,.8,.9)}) {
            for (var side : Direction.values()) {
                var f=HullSnowFace.of(box,side);
                check(f.right().cross(f.up()).distanceToSqr(f.normal())<1e-12,"outward winding");
                check(f.right().lengthSqr()==1 && f.up().lengthSqr()==1,"nondegenerate basis");
                check(f.u()>=0 && f.v()>=0 && f.u()+f.width()<=1.00001 && f.v()+f.height()<=1.00001,"atlas tile bounds");
                var shape=Shapes.create(box);
                var probe=f.center().add(f.normal().scale(.027));
                check(shape.clip(probe,probe.add(f.normal().scale(2)),BlockPos.ZERO)==null,"outward probe avoids self");
                check(shape.clip(probe,probe.subtract(f.normal().scale(2)),BlockPos.ZERO)!=null,"probe touches intended face");
                if(side==Direction.DOWN) check(Math.abs(f.center().y-box.minY)<1e-12,"underside at minimum Y");
                else {
                    // Preserve the five previously shipped face bases and UVs exactly.
                    boolean top=side==Direction.UP,z=side.getAxis()==Direction.Axis.Z;
                    var n=f.normal();
                    var right=top?new Vec3(1,0,0):new Vec3(n.z,0,-n.x);
                    var up=top?new Vec3(0,0,-1):new Vec3(0,1,0);
                    double u=top?box.minX:right.x+right.z>0?(z?box.minX:box.minZ):1-(z?box.maxX:box.maxZ);
                    check(f.right().equals(right)&&f.up().equals(up)&&f.u()==u&&f.v()==(top?box.minZ:1-box.maxY),"prior face unchanged");
                }
            }
        }
        var id=UnaryOperator.<Vec3>identity();
        var floor=Map.of(BlockPos.ZERO,Shapes.block());
        var start=new Vec3(.5,-.027,.5);
        check(exposed(floor,Map.of(),start,1,0,id,id),"exterior underside accepts wind without self roof");
        check(exposed(Map.of(BlockPos.ZERO,Shapes.box(0,.5,0,1,1,1)),Map.of(),new Vec3(.5,.473,.5),1,0,id,id),"upper slab underside");
        check(!exposed(floor,Map.of(),start,0,0,id,id),"no fresh underside deposition in calm air");
        var cabin=Map.of(BlockPos.ZERO,Shapes.block(),new BlockPos(0,-3,0),Shapes.block());
        check(!exposed(cabin,Map.of(),start,1,0,id,id),"interior ceiling rejected by floor");
        check(!exposed(Map.of(BlockPos.ZERO,Shapes.block(),new BlockPos(2,-1,0),Shapes.block()),Map.of(),start,1,0,id,id),"hull blocks incoming drift");
        check(!exposed(floor,Map.of(new BlockPos(2,-1,0),Shapes.block()),start,1,0,id,id),"terrain blocks incoming drift");
        check(exposed(floor,Map.of(new BlockPos(-2,-1,0),Shapes.block()),start,1,0,id,id),"leeward obstacle leaves route open");
        // 90-degree yaw and translation must trace the wind in the correct local direction.
        UnaryOperator<Vec3> toWorld=p->new Vec3(30-p.z,p.y+70,p.x-20);
        UnaryOperator<Vec3> toLocal=p->new Vec3(p.z+20,p.y-70,30-p.x);
        check(exposed(floor,Map.of(),start,0,1,toWorld,toLocal),"moved hull exposed");
        check(!exposed(Map.of(BlockPos.ZERO,Shapes.block(),new BlockPos(2,-1,0),Shapes.block()),Map.of(),start,0,1,toWorld,toLocal),"rotated hull obstruction");
        check(UndersideSnow.wind(new Vec3(0,-1,0),1,0)>.0,"wind reaches down-facing hull");
        check(UndersideSnow.wind(new Vec3(0,-1,0),0,0)==0,"no wind no plaster");
        check(UndersideSnow.wind(new Vec3(1,0,0),1,0)==1,"tilted windward hull");
        System.out.println("PASS: "+checks+" underside geometry/exposure checks; no game/world launched");
    }
}
