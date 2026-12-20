"""Generate original mono weather sounds. Requires NumPy and FFmpeg with libvorbis."""
from pathlib import Path
import numpy as np
import subprocess,json
root=Path(__file__).resolve().parent/'resources/assets/friends_nature_compat'
folder=root/'sounds/weather'
folder.mkdir(exist_ok=True,parents=True)
sr=44100
rng=np.random.default_rng(128395)
u=rng.uniform
def noise(n,lo,hi):
    f=np.fft.rfftfreq(n,1/sr)
    filt=(1+(lo/np.maximum(f,1))**6)**-0.5*(1+(f/hi)**5)**-0.5
    y=np.fft.irfft(np.fft.rfft(rng.normal(size=n))*filt,n)
    return y/y.std()
def puff(start,duration,lo,hi,amp,attack=.03,decay=3):
    i=int(start*sr);n=min(len(buf)-i,int(duration*sr))
    if n<12:return
    t=np.arange(n)/sr
    env=(1-np.exp(-t/attack))*np.exp(-decay*t/duration)*np.minimum(1,(n/sr-t)/min(.18,duration*.15))
    buf[i:i+n]+=noise(n,lo,hi)*amp*env
def tone(start,duration,f0,f1,amp,wobble=0):
    i=int(start*sr);n=min(len(buf)-i,int(duration*sr))
    if n<=0:return
    t=np.arange(n)/sr
    pitch=f0+(f1-f0)*t/duration+wobble*np.sin(t*46)
    buf[i:i+n]+=amp*np.sin(np.cumsum(pitch)*2*np.pi/sr)*np.sin(np.pi*t/duration)**2
def roll(far):
    # Different paths along a branching discharge reach the listener in clusters.
    delay=u(.05,.24) if far else 0
    for offset in sorted([delay,*u(.13,2.4,size=4)]):
        a=u(.52,1.15)*np.exp(-.65*offset)
        puff(offset,4.8,31,104 if far else 159,a,.125 if far else .018)
        puff(offset,2.3,87,240 if far else 570,.46*a,.07 if far else .008)
        for dt in u(0,.35,12):
            puff(offset+dt,u(.17,1.05),36,u(98,220),u(.12,.48)*a,.023)
    for i in range(24):
        d=u(.45,6.6)
        puff(d,u(.4,2.4),29,u(75,164),.48*np.exp(-.31*d),.14)
    if not far:
        for i in range(16):
            d=0 if i==0 else u(0,.34)**1.5
            puff(d,u(.026,.38),180,u(700,6300),.78*np.exp(-10*d),.001)
        puff(.013,.58,58,420,.82,.009)
        for d in [u(.08,.14),u(.22,.31),u(.35,.52),u(.55,.72),u(.85,1.2)]:
            for gap in u(0,.068,7):
                puff(d+gap,u(.04,.31),169,u(1250,5200),u(.22,.6)*np.exp(-1.6*d),.001)
            puff(d,.61,52,420,.88*np.exp(-d),.008)
        puff(.03,1.2,400,2700,.32,.012)
    else:
        puff(0,5.9,37,97,.65,.32)
        for d in u(.9,4.7,7):puff(d,1.6,49,203,u(.14,.41),.085)
    dry=buf.copy()
    for t in u(.082,1.16,18):
        lag=int(t*sr)
        buf[lag:]+=dry[:-lag]*u(.035,.13)*np.exp(-t)
def scene(key):
    if key.startswith('thunder'):roll(key.endswith('far'))
    elif key=='surf':
        for d in [0,.9,2.4]:
            puff(d,3.8,54,395,.68,.44,2)
            puff(d+.24,3.55,310,5220,.38,.48,1.9)
        for d in u(.7,4.7,70):puff(d,.14,560,6100,.022,.006)
    elif key.startswith('roof'):
        metal=key.endswith('metal')
        puff(0,4.2,158,2500 if metal else 1030,.24,.21,1)
        for d in u(.06,3.9,120):
            a=u(.03,.52)
            puff(d,.046,360,6000 if metal else 2600,a,.001)
            f=u(980,1920) if metal else u(240,480)
            tone(d,.078 if metal else .036,f,f*.86,a*.58)
    elif key=='drip':
        for d in [0,u(.36,.86)]:
            tone(d,.057,690,1560,.9)
            tone(d+.019,.063,1400,2170,.19)
            puff(d,.19,620,5100,.18,.001)
    elif key=='creak':
        puff(0,2.3,58,208,.72,.24)
        for d in u(.24,1.48,24):puff(d,.125,90,620,.17,.002)
        f=u(116,177)
        for h in range(1,5):tone(.14,1.65,f*h,f*h*.69,.42/h,6*h)
    elif key=='bird':
        d=.05
        for i in range(rng.integers(3,7)):
            f=u(1700,2980); length=u(.07,.22)
            tone(d,length,f,f*u(.67,1.6),.84,u(26,146))
            tone(d,length,2*f,1.75*f,.08,103)
            d+=length+u(.037,.21)
events={}
for key,count,duration,reach in [('thunder_near',4,8.5,512),('thunder_far',5,9.5,512),
        ('surf',3,6,24),('roof_wood',2,4.2,18),('roof_metal',2,4.2,18),
        ('drip',3,1.12,18),('creak',3,2.3,20),('bird',5,2.65,24)]:
    choices=[]
    for i in range(count):
        buf=np.zeros(round(sr*duration))
        scene(key)
        buf=np.tanh(buf/(np.max(np.abs(buf))*.69))*.83
        buf[:24]*=np.linspace(0,1,24)
        n=int(sr*min(duration*.19,.68))
        buf[-n:]*=np.linspace(1,0,n)**2
        path=folder/f'{key}{i}.ogg'
        subprocess.run(['ffmpeg','-nostdin','-loglevel','error','-y','-f','f32le','-ar',str(sr),'-ac','1','-i','pipe:0','-c:a','libvorbis','-q:a','5','-fflags','+bitexact',str(path)],input=buf.astype('<f4').tobytes(),check=True)
        choices.append(dict(name='friends_nature_compat:weather/'+path.stem,attenuation_distance=reach))
    events[key]=dict(sounds=choices)
    if key.startswith('thunder'):events[key]['subtitle']='subtitles.entity.lightning_bolt.thunder'
(root/'sounds.json').write_text(json.dumps(events,indent=2)+'\n',encoding='utf8')
print(sum(len(e['sounds']) for e in events.values()),'samples')
