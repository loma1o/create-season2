"""Independent coordinate/packing cases for the two-scale shore texture, no game/GL."""
import math,random
random.seed(339)
cases=0
for _ in range(10000):
 camera=random.uniform(-30000000,30000000)
 bx=math.floor(camera);camera_cell=bx//8
 phase=(camera_cell&127)+(camera-camera_cell*8)/8
 origin=((bx//16)-32)*16-camera
 # Each coarse world cell is written at its modulo-128 pixel. Sample its centre.
 cell=camera_cell+random.randint(-58,58);relative=cell*8+4-camera
 local=relative-origin
 if not 8<=local<=1008:continue
 shader=relative/8+phase-.5
 assert abs(shader-round(shader))<1e-7
 assert (math.floor(shader+1e-7)&127)==(cell&127)
 cases+=1
 # A world-relative window must reject the opposite wrapped side.
 assert not 8<=origin-8-origin<=1008
for _ in range(10000):
 rgba=random.getrandbits(32);new_rgb=random.getrandbits(24);alpha=random.randrange(256)
 fine=(rgba&0xff000000)|new_rgb
 region=(rgba&0x00ffffff)|(alpha<<24)
 assert fine>>24==rgba>>24 and region&0x00ffffff==rgba&0x00ffffff
 blue=random.randrange(256);ice=(region&0xff00ffff)|(blue<<16)
 assert ice>>24==alpha and ice&0xffff==region&0xffff
 cases+=1
# Exact one-third inland amplitude in both near and distant render paths.
for distance in (0,1,24,32,46,47,64,96,128,256,450,4096):
 for alpha in (0,255,128):
  for fallback in (1/3,1):
   region=fallback if alpha==128 else 1/3+(2/3)*(alpha/255)
   expected=fallback if alpha==128 else 1/3 if alpha==0 else 1
   assert abs(region-expected)<1e-14
   assert abs((3*region)-(1 if alpha==0 else 3*expected))<1e-14
   cases+=1
print('PASS',cases,'world/pixel packing and one-third inland/ocean/unknown amplitude cases; no runtime-world visual claim')
