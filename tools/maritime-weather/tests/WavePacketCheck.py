"""Independent numerical derivative and world-lattice invariants for the shader packet math."""
import math,random,re
from pathlib import Path
random.seed(342)
def corner(x,z):
 h=((x&0xffffffff)*1597334677)^((z&0xffffffff)*3812015801)^0x9e3779b9;h&=0xffffffff
 h=((h^(h>>16))*2246822519)&0xffffffff
 h=((h^(h>>13))*3266489917)&0xffffffff;h^=h>>16
 return [(h&65535)*2/65535-1,(h>>16)*2/65535-1]
def mix(a,b,t):return a+(b-a)*t
def from_grid(ix,iz,f,g):
 u=f*f*f*(f*(f*6-15)+10);v=g*g*g*(g*(g*6-15)+10)
 du=30*f*f*(f-1)*(f-1)/64;dv=30*g*g*(g-1)*(g-1)/64
 a,b,c,d=corner(ix,iz),corner(ix+1,iz),corner(ix,iz+1),corner(ix+1,iz+1)
 value=[mix(mix(a[i],b[i],u),mix(c[i],d[i],u),v) for i in range(2)]
 dx=[mix(b[i]-a[i],d[i]-c[i],v)*du for i in range(2)]
 dz=[mix(c[i]-a[i],d[i]-b[i],u)*dv for i in range(2)]
 return value,dx,dz
def packet(x,z):
 x/=64;z/=64;ix=math.floor(x);iz=math.floor(z)
 return from_grid(ix,iz,x-ix,z-iz)
def profile(x,z,k,phase,amplitude,aw,pw):
 n,dx,dz=packet(x,z);q=[x+6*n[0],z+5*n[1]]
 jac=[[1+6*dx[0],5*dx[1]],[6*dz[0],1+5*dz[1]]]
 phi=k[0]*q[0]+k[1]*q[1]+phase+pw[0]*n[0]+pw[1]*n[1]
 slopephase=[sum(k[j]*jac[i][j] for j in range(2))+sum(pw[j]*(dx,dz)[i][j] for j in range(2)) for i in range(2)]
 envelope=1+sum(aw[j]*n[j] for j in range(2))
 de=[sum(aw[j]*(dx,dz)[i][j] for j in range(2)) for i in range(2)]
 h=amplitude*envelope*math.cos(phi)
 gradient=[amplitude*(de[i]*math.cos(phi)-envelope*math.sin(phi)*slopephase[i]) for i in range(2)]
 return h,gradient,envelope,jac
weights=[((.28,.10),(0,.65)),((-.20,.24),(-.8,0)),((.18,-.22),(.5,.4)),((-.24,-.14),(.55,-.65))]
cases=0
for _ in range(1500):
 x,z=[random.uniform(-1800,1800) for i in range(2)]
 for index,(aw,pw) in enumerate(weights):
  angle=math.radians((15,205,75,140)[index]);freq=2*math.pi/(56,38,27,18)[index];k=[math.cos(angle)*freq,math.sin(angle)*freq]
  phase=random.uniform(-math.pi,math.pi);amplitude=random.random()*3
  h,grad,envelope,jac=profile(x,z,k,phase,amplitude,aw,pw)
  assert 1-sum(map(abs,aw))-1e-12<=envelope<=1+sum(map(abs,aw))+1e-12
  assert jac[0][0]*jac[1][1]-jac[0][1]*jac[1][0]>0,'Domain folding'
  for axis in range(2):
   p=[x,z];m=[x,z];p[axis]+=.0001;m[axis]-=.0001
   numerical=(profile(*p,k,phase,amplitude,aw,pw)[0]-profile(*m,k,phase,amplitude,aw,pw)[0])/.0002
   assert abs(numerical-grad[axis])<1e-7,(numerical,grad[axis])
   cases+=1
# Rebase the camera over positive/negative cell edges and far from spawn.
for cx,cz in ((0,0),(63.99,-64.01),(-64.01,127.99),(29999950.25,-29999950.25)):
 for rx,rz in ((0,0),(50.5,-30.75),(-200.125,400.25)):
  bx,bz=math.floor(cx/64),math.floor(cz/64);gx=(rx+cx-bx*64)/64;gz=(rz+cz-bz*64)/64
  ix,iz=math.floor(gx),math.floor(gz)
  actual=from_grid(ix+bx,iz+bz,gx-ix,gz-iz);expected=packet(cx+rx,cz+rz)
  assert all(abs(a-b)<1e-8 for aa,bb in zip(actual,expected) for a,b in zip(aa,bb))
  cases+=1
for cell in ((0,0),(100,-100),(-10000,30000)):
 assert corner(*cell)!=corner(cell[0]+1,cell[1]),'Repeated 64-block tile'
 cases+=1
source=(Path(__file__).parent.parent/'friends-sea.glsl').read_text()
first=source.split('float friendsCrest')[0]
assert not re.search(r'(?:texture\w*|texelFetch)\s*\(',first),'Added texture fetch'
assert source.count('friendsWaveShape(friendsWave')==4,'Changed spectrum size'
print('PASS',cases,'analytic gradient, positive envelopes, nonfolding domain, camera/world lattice and no-extra-texture cases; no visual/FPS claim')
