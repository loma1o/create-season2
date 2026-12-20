package friends.nature;

final class StormCurve {
    static int delay(double blocks) {
        return (int)Math.round(Math.clamp(blocks,0,512)*20/343);
    }
    static boolean far(double distance,double chance) {
        return distance>=116 || (distance>56 && chance<(distance-56)/60);
    }
    static float gain(double distance) {
        return (float)(0.92-0.44*Math.clamp(distance/270,0,1));
    }
}
