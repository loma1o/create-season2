package friends.maritime;

/** Horizontal wind in world axes. AW measures the flow toward a bearing, Sable supplies m/s. */
public record AirVector(double x, double z) {
    public static AirVector apparent(double dx, double dz, double kmh, double vx, double vz) {
        double length=Math.hypot(dx,dz);
        double speed=length>1e-8 ? kmh/length : 0;
        return new AirVector(dx*speed-FaceUnits.kmh(vx),dz*speed-FaceUnits.kmh(vz));
    }
    public double speed(){return Math.hypot(x,z);}
    public static int bearing(double x, double z, double speed) {
        if(!(speed>=0.5) || !Double.isFinite(speed))return -1;
        return Math.floorMod((int)Math.round(Math.toDegrees(Math.atan2(x,-z))),360);
    }
}
