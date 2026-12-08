import friends.maritime.DistantSnow;
import net.irisshaders.iris.gl.uniform.UniformHolder;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import net.irisshaders.iris.gl.uniform.FloatSupplier;
import java.util.function.Supplier;
import org.joml.Vector3f;

/** The actual worker atlas and shader uniform contract, without GL or a world. */
public class DistantSnowCheck {
    static int checks;
    static void check(boolean value,String name) { if(!value) throw new AssertionError(name); checks++; }
    public static void main(String[] args) throws Exception {
        var atlas=new DistantSnow.Atlas(null,256);
        atlas.capture(-16,-32,1,80,null);
        var cell=atlas.cells.get(DistantSnow.index(0,-1,-2));
        check(cell!=null && cell.x()==-1 && cell.z()==-2 && cell.height()==80,"signed cell tags");
        check(DistantSnow.index(0,-1,-2)==DistantSnow.index(0,255,254),"ring wrapping");
        atlas.centerX=4096;
        atlas.capture(4080,-32,1,90,null);
        var replacement=atlas.cells.get(DistantSnow.index(0,255,-2));
        check(replacement.x()==255 && replacement.height()==90,"ring collision replaces absolute coordinate");
        check(!replacement.equals(cell),"old tag cannot masquerade as new data");
        var next=new DistantSnow.Atlas(null,256); next.centerX=-128; next.centerZ=-128;
        next.capture(-256,-256,256,75,null);
        for(int z=-16;z<0;z++) for(int x=-16;x<0;x++)
            check(next.cells.get(DistantSnow.index(0,x,z))!=null,"coarse LOD fills covered cells");
        var untouched=next.cells.get(DistantSnow.index(0,100,100));
        check(untouched==null,"unknown terrain stays unknown");
        next.capture(-256,-256,1,77,null);
        check(next.cells.get(DistantSnow.index(0,-16,-16)).height()==77,"fine data supersedes coarse data");
        next.capture(-256,-256,256,70,null);
        check(next.cells.get(DistantSnow.index(0,-16,-16)).height()==77,"coarse workers cannot replace fine data");
        var workers=new Thread[4];
        for(int i=0;i<workers.length;i++) { workers[i]=new Thread(()->{
            for(int j=0;j<10000;j++) next.capture(-256,-256,1,75,null);
        }); workers[i].start(); }
        for(var worker:workers) worker.join();
        check(next.cells.get(DistantSnow.index(0,-16,-16)).height()==75,"concurrent capture");
        var values=new HashMap<String,Object>(); var methods=new HashMap<String,String>();
        var holder=(UniformHolder)Proxy.newProxyInstance(UniformHolder.class.getClassLoader(),new Class<?>[]{UniformHolder.class},(p,m,a)->{
            values.put((String)a[1],a[2]); methods.put((String)a[1],m.getName()); return p;
        });
        DistantSnow.register(holder);
        check(methods.get("friendsDistantSnowReady").equals("uniform1f"),"ready uniform type");
        check(methods.get("friendsDistantSnowScale").equals("uniform3f"),"scales uniform type");
        check(((FloatSupplier)values.get("friendsDistantSnowReady")).getAsFloat()==0,"unuploaded atlas disabled");
        DistantSnow.active=next;
        check(((Supplier<?>)values.get("friendsDistantSnowScale")).get().equals(new Vector3f(16,64,256)),"atlas scales forwarded");
        check(!DistantSnow.ready(),"new generation cannot use old upload");
        DistantSnow.active=null;
        System.out.println("PASS: "+checks+" DH atlas, concurrency and uniform checks; no game/GL");
    }
}
