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
}
