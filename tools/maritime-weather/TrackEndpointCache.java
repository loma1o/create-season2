package friends.maritime;

import java.util.HashMap;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;

/** Exact-input, bounded cache for BnT 3.0.4's pure local endpoint calculation. */
public final class TrackEndpointCache {
    public static final ThreadLocal<TrackEndpointCache> LOCAL = ThreadLocal.withInitial(TrackEndpointCache::new);
    private final HashMap<Key,List<Vec3>> entries = new HashMap<>();
    private final Key probe = new Key();
    public List<Vec3> find(Vec3 before,Vec3 point,Vec3 after,Object info,Vec3 axis,Matrix3f matrix) {
        probe.before=before;probe.point=point;probe.after=after;probe.info=info;probe.axis=axis;
        probe.a=matrix.m00();probe.b=matrix.m01();probe.c=matrix.m02();
        probe.d=matrix.m10();probe.e=matrix.m11();probe.f=matrix.m12();
        probe.g=matrix.m20();probe.h=matrix.m21();probe.i=matrix.m22();
        return entries.get(probe);
    }
    public void put(List<Vec3> result) {
        if(entries.size()>=512) entries.clear();
        entries.put(new Key(probe),List.copyOf(result));
    }
    private static final class Key {
        Vec3 before,point,after,axis;Object info;
        float a,b,c,d,e,f,g,h,i;
        Key() {}
        Key(Key k) {before=k.before;point=k.point;after=k.after;axis=k.axis;info=k.info;
            a=k.a;b=k.b;c=k.c;d=k.d;e=k.e;f=k.f;g=k.g;h=k.h;i=k.i;}
        public int hashCode() {
            int hash=before.hashCode();hash=31*hash+point.hashCode();hash=31*hash+after.hashCode();
            hash=31*hash+axis.hashCode();hash=31*hash+System.identityHashCode(info);
            hash=31*hash+Float.floatToIntBits(a);hash=31*hash+Float.floatToIntBits(b);hash=31*hash+Float.floatToIntBits(c);
            hash=31*hash+Float.floatToIntBits(d);hash=31*hash+Float.floatToIntBits(e);hash=31*hash+Float.floatToIntBits(f);
            hash=31*hash+Float.floatToIntBits(g);hash=31*hash+Float.floatToIntBits(h);return 31*hash+Float.floatToIntBits(i);
        }
        public boolean equals(Object other) {
            if(!(other instanceof Key k))return false;
            return info==k.info&&before.equals(k.before)&&point.equals(k.point)&&after.equals(k.after)&&axis.equals(k.axis)
                &&Float.floatToIntBits(a)==Float.floatToIntBits(k.a)&&Float.floatToIntBits(b)==Float.floatToIntBits(k.b)
                &&Float.floatToIntBits(c)==Float.floatToIntBits(k.c)&&Float.floatToIntBits(d)==Float.floatToIntBits(k.d)
                &&Float.floatToIntBits(e)==Float.floatToIntBits(k.e)&&Float.floatToIntBits(f)==Float.floatToIntBits(k.f)
                &&Float.floatToIntBits(g)==Float.floatToIntBits(k.g)&&Float.floatToIntBits(h)==Float.floatToIntBits(k.h)
                &&Float.floatToIntBits(i)==Float.floatToIntBits(k.i);
        }
    }
}
