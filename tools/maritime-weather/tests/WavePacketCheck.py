"""Independent packet gradient and world-lattice invariants for the visual spectrum."""
import math
import random
from pathlib import Path

random.seed(342)
def corner(x, z, salt):
    h = ((x & 0xffffffff) * 1597334677) ^ ((z & 0xffffffff) * 3812015801) ^ salt
    h &= 0xffffffff
    h = ((h ^ (h >> 16)) * 2246822519) & 0xffffffff
    h = ((h ^ (h >> 13)) * 3266489917) & 0xffffffff
    h ^= h >> 16
    return ((h & 65535) * 2 / 65535 - 1, (h >> 16) * 2 / 65535 - 1)

def mix(a, b, t):
    return a + (b - a) * t

def packet_cell(ix, iz, f, g, scale, salt):
    u = f*f*f*(f*(f*6-15)+10)
    v = g*g*g*(g*(g*6-15)+10)
    du = 30*f*f*(f-1)*(f-1)/scale
    dv = 30*g*g*(g-1)*(g-1)/scale
    a, b, c, d = (corner(ix, iz, salt), corner(ix+1, iz, salt),
                   corner(ix, iz+1, salt), corner(ix+1, iz+1, salt))
    return ([mix(mix(a[i], b[i], u), mix(c[i], d[i], u), v) for i in range(2)],
            [mix(b[i]-a[i], d[i]-c[i], v)*du for i in range(2)],
            [mix(c[i]-a[i], d[i]-b[i], u)*dv for i in range(2)])

def packet(x, z, scale, salt):
    gx, gz = x/scale, z/scale
    ix, iz = math.floor(gx), math.floor(gz)
    return packet_cell(ix, iz, gx-ix, gz-iz, scale, salt)

def dot(a, b):
    return sum(x*y for x,y in zip(a,b))

def normalized_weight(p, scale):
    n = [v + .001 for v in p]
    m = math.hypot(*n)
    return [scale * v / m for v in n]

def profile(x, z, k, phase, amplitude, weight, pa, pb):
    a, ax, az = packet(x, z, 64, 0x9e3779b9)
    b, bx, bz = packet(x, z, 32, 0x85ebca6b)
    phi = k[0]*x + k[1]*z + phase + dot(pa,a) + dot(pb,b)
    dphi = [k[0]+dot(pa,ax)+dot(pb,bx), k[1]+dot(pa,az)+dot(pb,bz)]
    wa, wb = normalized_weight(pa,.15), normalized_weight(pb,.12)
    env = 1+dot(wa,a)+dot(wb,b)
    de = [dot(wa,ax)+dot(wb,bx), dot(wa,az)+dot(wb,bz)]
    c, s = math.cos(phi), math.sin(phi)
    h = (c + .13*(2*c*c-1))/1.13
    derivative = (-s-4*.13*c*s)/1.13
    base = amplitude*weight
    return base*env*h, [base*(de[i]*h+env*derivative*dphi[i]) for i in range(2)], env

weights=[((1.05,.42),(.31,-.46),1),((-.74,.94),(-.49,.27),1),
         ((.29,-1.16),(.51,.42),1),((-1.04,-.37),(-.37,-.55),1),
         ((.83,-.51),(.37,.63),.60),((.55,.91),(-.68,.37),.60),
         ((-.91,.58),(.46,-.64),.48),((-.45,-.88),(-.51,.49),.40)]
cases=0
for _ in range(1000):
    x,z=[random.uniform(-1800,1800) for i in range(2)]
    for index,(pa,pb,w) in enumerate(weights):
        angle=math.radians((15,205,75,140,320,250,40,110)[index])
        freq=2*math.pi/(56,38,27,18,12,8,5.5,3.5)[index]
        k=[math.cos(angle)*freq,math.sin(angle)*freq]
        phase=random.uniform(-math.pi,math.pi)
        amplitude=random.random()*3
        h,grad,env=profile(x,z,k,phase,amplitude,w,pa,pb)
        assert .60 <= env <= 1.40
        for axis in range(2):
            p=[x,z];m=[x,z];p[axis]+=.0001;m[axis]-=.0001
            numerical=(profile(*p,k,phase,amplitude,w,pa,pb)[0]-profile(*m,k,phase,amplitude,w,pa,pb)[0])/.0002
            assert abs(numerical-grad[axis])<1e-6,(numerical,grad[axis])
            cases+=1
for cx,cz in ((0,0),(63.99,-64.01),(-64.01,127.99),(29999950.25,-29999950.25)):
    for rx,rz in ((0,0),(50.5,-30.75),(-200.125,400.25)):
        for scale,salt in ((64,0x9e3779b9),(32,0x85ebca6b)):
            bx,bz=math.floor(cx/64),math.floor(cz/64)
            gx,gz=(rx+cx-bx*64)/scale,(rz+cz-bz*64)/scale
            ix,iz=math.floor(gx),math.floor(gz)
            actual=packet_cell(ix+bx*(64//scale),iz+bz*(64//scale),gx-ix,gz-iz,scale,salt)
            expected=packet(cx+rx,cz+rz,scale,salt)
            assert all(abs(a-b)<1e-8 for aa,bb in zip(actual,expected) for a,b in zip(aa,bb))
            cases+=1
source=(Path(__file__).parent.parent/'friends-sea.glsl').read_text()
assert source.count('friendsWaveShape(friendsWave')==8
assert 'pos.xz +=' not in source
assert 'float meshGain=1.0-smoothstep' in source
assert 'friendsOpticalSurface(friendsSeaBase.xy' in source
print('PASS',cases,'analytic gradient, bounded envelope, camera/world lattice, eight wave and geometry invariants; no visual/FPS claim')
