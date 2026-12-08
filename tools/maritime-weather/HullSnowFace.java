package friends.maritime;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Local face geometry, including partial blocks and outward downward winding. */
public record HullSnowFace(Vec3 normal, Vec3 right, Vec3 up, Vec3 center,
                           double width, double height, double u, double v) {
    public static HullSnowFace of(AABB box, Direction side) {
        Vec3 n = Vec3.atLowerCornerOf(side.getNormal());
        boolean horizontal = side.getAxis() == Direction.Axis.Y;
        boolean zFace = side.getAxis() == Direction.Axis.Z;
        Vec3 right = horizontal ? new Vec3(1, 0, 0) : new Vec3(n.z, 0, -n.x);
        Vec3 up = horizontal ? new Vec3(0, 0, -n.y) : new Vec3(0, 1, 0);
        double height = horizontal ? box.getZsize() : box.getYsize();
        double width = horizontal || zFace ? box.getXsize() : box.getZsize();
        double extent = horizontal ? box.getYsize() : zFace ? box.getZsize() : box.getXsize();
        double u = horizontal ? box.minX : right.x + right.z > 0
                ? (zFace ? box.minX : box.minZ) : 1 - (zFace ? box.maxX : box.maxZ);
        double v = horizontal ? (side == Direction.UP ? box.minZ : 1 - box.maxZ) : 1 - box.maxY;
        return new HullSnowFace(n, right, up, box.getCenter().add(n.scale(extent / 2)), width, height, u, v);
    }
}
