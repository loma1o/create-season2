package friends.maritime;

import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

/** Camera-relative clip planes for the native, non-shader wave mesh. */
public final class WaterView {
    private final Matrix4f clip = new Matrix4f();
    private final FrustumIntersection planes = new FrustumIntersection();
    private double eye;
    private boolean valid;

    public void begin(Matrix4fc projection, Matrix4fc view, Matrix4fc pose, double eyeY) {
        eye = eyeY;
        clip.set(projection).mul(view).mul(pose);
        valid = clip.isFinite() && clip.determinant()!=0 && Double.isFinite(eye);
        if(valid) planes.set(clip,false);
    }

    public boolean outside(double x,double z,float surface,int radius,double amplitude) {
        double d2=x*x+z*z;
        // Every possible subcell centre lies within sqrt(.5) of the cell centre.
        if(d2>(radius+1.0)*(radius+1.0))return true;
        if(!valid || d2<=64 || !Double.isFinite(amplitude) || !Float.isFinite(surface))return false;
        float px=(float)x,py=(float)(surface-eye),pz=(float)z;
        // Include trough, crest, shore run-up and foam. Expand laterally for bobbing.
        float height=(float)(4.0+2.0*Math.abs(amplitude));
        return !planes.testAab(px-1.5f,py-2,pz-1.5f,px+1.5f,py+height,pz+1.5f);
    }

    /** The native column probe starts at min(cameraY, sea + 16) + 8. Keep
     * generous margins for foam, current streaks and wave crests. */
    public boolean belowView(int sea, int bottom, double range, double amplitude) {
        if (!valid || eye < sea + 64 || !Double.isFinite(range) || !Double.isFinite(amplitude)) return false;
        float radius = (float)Math.max(56, range) + 16;
        float high = (float)(sea + 40 + 2 * Math.abs(amplitude) - eye);
        return high < 0 && !planes.testAab(-radius, (float)(bottom - 16 - eye), -radius, radius, high, radius);
    }
}
