package friends.maritime;

import org.joml.Matrix4f;
import org.joml.Vector4f;
import java.util.Random;

/** Verify rejection never drops the sampled visible corners of native water cells. */
public class WaterViewCheck {
    public static void main(String[] args) {
        WaterView test = new WaterView();
        Matrix4f identity = new Matrix4f();
        int visible=0, culled=0;
        var random = new Random(78);
        var point = new Vector4f();
        for (int i=0;i<80;i++) {
            Matrix4f projection = new Matrix4f().perspective((float)Math.toRadians(35+random.nextInt(76)),
                    i%2==0?16f/9:1.2f,.05f,1024f);
            Matrix4f camera = new Matrix4f().rotateX((float)Math.toRadians(random.nextInt(181)-90))
                    .rotateY((float)Math.toRadians(random.nextInt(360)));
            Matrix4f pose = new Matrix4f().rotateZ(.025f).translate(.02f,-.08f,0);
            float eye=50+random.nextInt(56);
            test.begin(projection,camera,pose,eye);
            Matrix4f matrix=new Matrix4f(projection).mul(camera).mul(pose);
            for (int j=0;j<8000;j++) {
                float x=random.nextFloat()*144-72,z=random.nextFloat()*144-72;
                if(x*x+z*z>72*72)continue;
                boolean omitted=test.outside(x,z,63,72,3);
                if(omitted)culled++;
                for(int corner=0;corner<4;corner++){
                    point.set(x+((corner&1)-.5f),63-eye+random.nextFloat()*4,z+((corner>>1)-.5f),1);
                    matrix.transform(point);
                    if(Math.abs(point.x)<=point.w && Math.abs(point.y)<=point.w && Math.abs(point.z)<=point.w){
                        if(omitted)throw new AssertionError("Visible wave corner rejected");
                        visible++;
                    }
                }
            }
        }
        if(visible<10000 || culled<10000 || !test.outside(80,0,63,72,2))throw new AssertionError();
        test.begin(new Matrix4f().zero(),identity,identity,64);
        if(test.outside(0,40,63,72,2))throw new AssertionError("Invalid matrix must fail open");
        if(test.belowView(63,-256,72,3))throw new AssertionError("Uninitialised camera");
        var lens = new Matrix4f().perspective((float)Math.toRadians(70),16f/9,.05f,1024f);
        test.begin(lens,identity,identity,265);
        if(!test.belowView(63,-256,72,3))throw new AssertionError("High, level camera");
        test.begin(lens,new Matrix4f().rotateX((float)Math.toRadians(85)),identity,265);
        if(test.belowView(63,-256,72,3))throw new AssertionError("Looking down from a plane");
        for(int i=0;i<500;i++){
            float eye=64+random.nextInt(480);
            Matrix4f view=new Matrix4f().rotateX((float)Math.toRadians(random.nextInt(181)-90))
                    .rotateY((float)Math.toRadians(random.nextInt(360)));
            test.begin(lens,view,identity,eye);
            if(!test.belowView(63,-256,72,3))continue;
            Matrix4f clip=new Matrix4f(lens).mul(view);
            for(int j=0;j<800;j++){
                point.set(random.nextFloat()*144-72,55+random.nextFloat()*38-eye,random.nextFloat()*144-72,1);
                clip.transform(point);
                if(Math.abs(point.x)<=point.w && Math.abs(point.y)<=point.w && Math.abs(point.z)<=point.w)
                    throw new AssertionError("Visible ocean skipped");
            }
        }
        System.out.println("visible corners="+visible+" rejected cells="+culled);
    }
}
