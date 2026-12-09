package friends.maritime;

import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;

public final class ShipCameraAngles {
    // Match Minecraft Camera.setRotation(yaw, pitch, roll), including its signed axes.
    public static Vector3d world(Quaterniondc hull, float yaw, float pitch, float roll) {
        var rotation = new Quaterniond(hull).rotateYXZ(Math.PI - Math.toRadians(yaw),
            -Math.toRadians(pitch), -Math.toRadians(roll));
        var look = rotation.transform(new Vector3d(0, 0, -1));
        var right = rotation.transform(new Vector3d(1, 0, 0));
        var up = rotation.transform(new Vector3d(0, 1, 0));
        double horizontal = Math.hypot(look.x, look.z);
        double heading = horizontal > 1e-8 ? Math.atan2(-look.x, look.z) : Math.atan2(-right.z, -right.x);
        var levelRight = new Vector3d(-Math.cos(heading), 0, -Math.sin(heading));
        var levelUp = levelRight.cross(look, new Vector3d());
        double bank = Math.atan2(up.dot(levelRight), up.dot(levelUp));
        return new Vector3d(Math.toDegrees(heading), Math.toDegrees(Math.atan2(-look.y, horizontal)),
            Math.toDegrees(bank));
    }
}
