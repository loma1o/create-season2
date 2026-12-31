#if defined OVERWORLD && !defined GBUFFERS_COLORWHEEL_TRANSLUCENT
#define FRIENDS_PROJECTED_SEA
uniform vec4 friendsSeaFrame, friendsSeaAppearance, friendsSeaRegion, friendsSeaPattern;
uniform vec4 friendsWave0, friendsWave1, friendsWave2, friendsWave3, friendsWaveClock;
uniform vec4 friendsSeaDetail;
uniform sampler2D friendsShoreMap;

vec2 friendsPacketHash(ivec2 cell,uint salt) {
    uint h=uint(cell.x)*1597334677u ^ uint(cell.y)*3812015801u ^ salt;
    h=(h^(h>>16u))*2246822519u;
    h=(h^(h>>13u))*3266489917u;
    h^=h>>16u;
    return vec2(h&65535u,h>>16u)/65535.0;
}
vec4 friendsLocalWave(ivec2 cell,vec2 offset,vec4 spectrum,float clock,uint salt) {
    vec2 random=friendsPacketHash(cell,salt);
    float angle=(random.x-0.5)*1.25;
    mat2 rotation=mat2(cos(angle),sin(angle),-sin(angle),cos(angle));
    vec2 k=rotation*spectrum.xy;
    float phase=dot(k,offset)+clock+random.y*6.28318530718;
    float amp=spectrum.w*mix(0.70,1.30,random.x);
    float height=amp*cos(phase);
    return vec4(height,-amp*sin(phase)*k,height*dot(k,k));
}
// Partition-of-unity wavelets: no globally coherent rows or repeating texture tiles.
vec4 friendsWavelets(vec2 pos,float footprint,vec4 spectrum,float clock,int divisions,uint salt) {
    float retain=1.0-smoothstep(0.65,2.4,length(spectrum.xy)*footprint);
    if(retain<=0.0||abs(spectrum.w)<0.00001)return vec4(0.0);
    float size=64.0/float(divisions);
    vec2 grid=(pos+friendsSeaPattern.zw)/size;
    ivec2 base=ivec2(floor(grid))+ivec2(friendsSeaPattern.xy)*divisions;
    vec2 f=fract(grid),u=f*f*f*(f*(f*6.0-15.0)+10.0);
    vec2 du=30.0*f*f*(f-1.0)*(f-1.0)/size;
    vec4 a=friendsLocalWave(base,f*size,spectrum,clock,salt);
    vec4 b=friendsLocalWave(base+ivec2(1,0),(f-vec2(1,0))*size,spectrum,clock,salt);
    vec4 c=friendsLocalWave(base+ivec2(0,1),(f-vec2(0,1))*size,spectrum,clock,salt);
    vec4 d=friendsLocalWave(base+ivec2(1,1),(f-vec2(1,1))*size,spectrum,clock,salt);
    vec4 shape=mix(mix(a,b,u.x),mix(c,d,u.x),u.y);
    shape.y+=mix(b.x-a.x,d.x-c.x,u.y)*du.x;
    shape.z+=mix(c.x-a.x,d.x-b.x,u.x)*du.y;
    return shape*retain;
}
vec4 friendsProjectedHeight(vec2 pos,float footprint) {
    vec4 swell=vec4(friendsWave0.xy,0.0,0.83*(friendsWave0.w+0.48*friendsWave1.w));
    vec4 crossSwell=vec4(friendsWave2.xy,0.0,0.58*(friendsWave2.w+0.25*friendsWave3.w));
    return friendsWavelets(pos,footprint,swell,friendsWaveClock.x,1,0x9e3779b9u)
          +friendsWavelets(pos,footprint,crossSwell,friendsWaveClock.z,2,0x85ebca6bu);
}
float friendsProjectedRegionCell(ivec2 cell) {
    float value=texelFetch(friendsShoreMap,cell&ivec2(127),0).a;
    if(abs(value-128.0/255.0)<0.001)return friendsSeaAppearance.w;
    return mix(1.0/3.0,1.0,value);
}
float friendsProjectedRegion(vec2 pos) {
    vec2 local=pos-friendsSeaRegion.zw;
    if(any(lessThan(local,vec2(8.0)))||any(greaterThan(local,vec2(1008.0))))return friendsSeaAppearance.w;
    vec2 cell=pos/8.0+friendsSeaRegion.xy-0.5;
    ivec2 base=ivec2(floor(cell));vec2 f=fract(cell);
    float a=friendsProjectedRegionCell(base),b=friendsProjectedRegionCell(base+ivec2(1,0));
    float c=friendsProjectedRegionCell(base+ivec2(0,1)),d=friendsProjectedRegionCell(base+ivec2(1,1));
    float edge=min(min(local.x,local.y),min(1024.0-local.x,1024.0-local.y));
    return mix(friendsSeaAppearance.w,mix(mix(a,b,f.x),mix(c,d,f.x),f.y),smoothstep(8.0,24.0,edge));
}
vec3 friendsProjectedShoreData(vec2 pos) {
    vec2 grid=pos+friendsSeaFrame.xz-0.5;
    ivec2 cell=ivec2(floor(grid));vec2 f=fract(grid);
    vec3 a=texelFetch(friendsShoreMap,cell&ivec2(127),0).rgb;
    vec3 b=texelFetch(friendsShoreMap,(cell+ivec2(1,0))&ivec2(127),0).rgb;
    vec3 c=texelFetch(friendsShoreMap,(cell+ivec2(0,1))&ivec2(127),0).rgb;
    vec3 d=texelFetch(friendsShoreMap,(cell+ivec2(1,1))&ivec2(127),0).rgb;
    return mix(mix(a,b,f.x),mix(c,d,f.x),f.y);
}
float friendsProjectedShore(vec2 pos) {
    float range=max(abs(pos.x),abs(pos.y));
    if(range>=46.0)return 1.0;
    vec3 edge=friendsProjectedShoreData(pos);
    // Green is the capped distance from dry/blocked columns, in units of 12 blocks.
    float coast=smoothstep(0.5/12.0,10.5/12.0,edge.g);
    float anchor=smoothstep(0.75,1.0,edge.r)*smoothstep(0.0,0.40,edge.b);
    if(mod(friendsSeaAppearance.z,2.0)>0.5)anchor*=coast;
    return mix(anchor,1.0,smoothstep(32.0,46.0,range));
}
float friendsProjectedGain(vec2 pos) {
    return friendsProjectedRegion(pos)*friendsProjectedShore(pos);
}
vec2 friendsPlanePoint(vec3 rasterPosition) {
    vec3 ray=normalize(rasterPosition);
    float plane=friendsSeaFrame.y-0.11;
    if(abs(plane)<0.30||abs(plane)>1024.0||abs(ray.y)<0.0001||plane*ray.y<=0.0)return rasterPosition.xz;
    return ray.xz*(plane/ray.y);
}
#ifdef FRAGMENT_SHADER
vec3 friendsReflectionNormal=vec3(0.0);
bool friendsHasReflectionDetail=false;
in vec4 friendsSeaSurface;
in vec3 friendsSeaBase;
#ifndef DH_WATER
in float friendsIceDamping;
#endif
vec3 friendsRippleNoise(vec2 p,float footprint,int divisions,uint salt,vec2 drift) {
    float size=64.0/float(divisions);
    float keep=1.0-smoothstep(size*0.18,size*0.65,footprint);
    if(keep<=0.0)return vec3(0.5,0.0,0.0);
    vec2 grid=(p+friendsSeaPattern.zw+drift)/size;
    ivec2 cell=ivec2(floor(grid))+ivec2(friendsSeaPattern.xy)*divisions;
    vec2 f=fract(grid),u=f*f*f*(f*(f*6.0-15.0)+10.0);
    vec2 du=30.0*f*f*(f-1.0)*(f-1.0)/size;
    float a=friendsPacketHash(cell,salt).y,b=friendsPacketHash(cell+ivec2(1,0),salt).y;
    float c=friendsPacketHash(cell+ivec2(0,1),salt).y,d=friendsPacketHash(cell+ivec2(1,1),salt).y;
    return vec3(mix(0.5,mix(mix(a,b,u.x),mix(c,d,u.x),u.y),keep),
        keep*vec2(mix(b-a,d-c,u.y)*du.x,mix(c-a,d-b,u.x)*du.y));
}
vec2 friendsRainRipple(vec2 p,float footprint) {
    float keep=(1.0-smoothstep(0.08,0.28,footprint))*friendsSeaDetail.x;
    if(keep<=0.0)return vec2(0.0);
    vec2 grid=(p+friendsSeaPattern.zw)/2.0;
    ivec2 cell=ivec2(floor(grid))+ivec2(friendsSeaPattern.xy)*32;
    float phase=fract(friendsSeaDetail.y)+friendsPacketHash(cell,0xa511e9b3u).x;
    float age=fract(phase);
    uint cycle=uint((int(floor(friendsSeaDetail.y))+int(floor(phase)))&255);
    vec2 random=friendsPacketHash(cell,0x68bc21ebu^cycle*0x9e3779b9u);
    vec2 delta=(fract(grid)-0.5-(random-0.5)*0.20)*2.0;
    float radius=length(delta);
    float ring=radius-mix(0.05,0.64,age);
    float band=1.0-smoothstep(0.025,0.12,abs(ring));
    float life=smoothstep(0.03,0.15,age)*(1.0-smoothstep(0.62,0.98,age));
    return 0.13*keep*life*band*cos(ring*32.0)*delta/max(radius,0.001);
}
vec2 friendsOpticalRipple(vec2 p,float footprint,float gain) {
    if(friendsSeaAppearance.z<1.5)return vec2(0.0);
    float strength=min(1.0,abs(friendsWave0.w));
    vec3 broad=friendsRippleNoise(p,footprint,16,0xc2b2ae35u,
        1.25*vec2(cos(friendsWaveClock.x),sin(friendsWaveClock.z)));
    vec3 fine=friendsRippleNoise(p,footprint,40,0x27d4eb2fu,
        0.65*vec2(sin(friendsWaveClock.y),cos(friendsWaveClock.w)));
    vec3 micro=friendsRippleNoise(p,footprint,80,0x165667b1u,
        0.35*vec2(cos(friendsWaveClock.w),sin(friendsWaveClock.y)));
    vec2 ripple=(0.25+0.13*strength)*broad.yz+(0.09+0.07*strength)*fine.yz
        +(0.035+0.025*strength)*micro.yz+friendsRainRipple(p,footprint);
    ripple*=min(1.0,0.22/max(length(ripple),0.0001));
    return ripple*gain;
}
vec2 friendsFineRipple(vec2 p,float footprint) {
    float keep=1.0-smoothstep(1.0,2.8,footprint);
    if(keep<=0.0)return vec2(0.0);
    vec2 grid=(p+friendsSeaPattern.zw+1.25*vec2(cos(friendsWaveClock.x),sin(friendsWaveClock.z)))/4.0;
    ivec2 cell=ivec2(floor(grid))+ivec2(friendsSeaPattern.xy)*16;
    vec2 f=fract(grid),u=f*f*f*(f*(f*6.0-15.0)+10.0);
    vec2 du=30.0*f*f*(f-1.0)*(f-1.0)/4.0;
    float a=friendsPacketHash(cell,0xc2b2ae35u).y,b=friendsPacketHash(cell+ivec2(1,0),0xc2b2ae35u).y;
    float c=friendsPacketHash(cell+ivec2(0,1),0xc2b2ae35u).y,d=friendsPacketHash(cell+ivec2(1,1),0xc2b2ae35u).y;
    float amplitude=0.075*min(1.0,abs(friendsWave0.w));
    return amplitude*keep*vec2(mix(b-a,d-c,u.y)*du.x,mix(c-a,d-b,u.x)*du.y);
}
vec2 friendsMaterialPoint(vec3 rasterPosition) {
    vec2 p=friendsSeaBase.xy;
    float end=min(40.0,max(8.0,friendsSeaAppearance.y));
    float range=max(abs(p.x),abs(p.y));
    return mix(friendsPlanePoint(rasterPosition),p,1.0-smoothstep(end*0.55,end,range));
}
vec2 friendsNativeWaterDetail(sampler2D surfaceTexture,vec2 uv,vec2 drift,float footprint,
                              vec4 bump,float gain,float fresnel) {
    float mediumFade=1.0-smoothstep(0.35,2.2,footprint);
    float smallFade=1.0-smoothstep(0.08,0.65,footprint);
    float broadFade=1.0-smoothstep(1.0,5.0,footprint);
    vec2 detail=vec2(0.0);
    if(mediumFade>0.0)detail+=(texture2DLod(surfaceTexture,uv+drift,0.0).rg-0.5)*bump.x*mediumFade;
    if(smallFade>0.0)detail+=(texture2DLod(surfaceTexture,uv*4.0-2.0*drift,0.0).rg-0.5)*bump.y*smallFade;
    if(broadFade>0.0)detail+=(texture2DLod(surfaceTexture,uv*0.25-0.5*drift,0.0).rg-0.5)*bump.z*0.18*broadFade;
    detail*=0.42*bump.w*(1.0-0.45*fresnel)*gain;
    return detail*min(1.0,0.22/max(length(detail),0.0001));
}
vec4 friendsProjectedSample(vec3 rasterPosition,vec2 p,float detailFootprint,out vec2 opticalRipple) {
    opticalRipple=vec2(0.0);
    vec3 ray=normalize(rasterPosition);
    float footprint=max(1.0,detailFootprint);
    if(friendsSeaBase.z<0.5)return vec4(0.0);
    vec4 first=friendsProjectedHeight(p,footprint);
    float gain=friendsProjectedGain(p);
    // One bounded virtual-height intersection, shared by both native projections.
    float dy=max(abs(ray.y),0.025)*sign(ray.y);
    if(abs(dy)>0.0&&abs(friendsSeaFrame.y-0.11)>0.30&&(friendsSeaFrame.y-0.11)*ray.y>0.0) {
        float tide=friendsSeaFrame.w*smoothstep(1.0/3.0,1.0,friendsProjectedRegion(p))*friendsProjectedShore(p);
        vec2 shift=ray.xz*((first.x*gain+tide)/dy);
        float lengthShift=length(shift);
        shift*=min(1.0,8.0/max(lengthShift,0.0001))*smoothstep(0.04,0.16,abs(ray.y));
        p+=shift;
    }
    vec4 shape=friendsProjectedHeight(p,footprint);
    gain=friendsProjectedGain(p);
    opticalRipple=friendsOpticalRipple(p,detailFootprint,gain);
    return vec4((shape.yz+friendsFineRipple(p,footprint))*gain,0.0,friendsSeaBase.z);
}
vec4 friendsProjectedSurface(vec3 rasterPosition,out vec2 opticalRipple) {
    vec2 p=friendsPlanePoint(rasterPosition);
    float detailFootprint=max(0.02,max(length(dFdx(p)),length(dFdy(p))));
    return friendsProjectedSample(rasterPosition,p,detailFootprint,opticalRipple);
}
vec4 friendsProjectedSurface(vec3 rasterPosition) {
    vec2 unused;return friendsProjectedSurface(rasterPosition,unused);
}
vec4 friendsGeometrySurface(vec3 rasterPosition,out vec2 ripple) {
    vec2 p=friendsSeaBase.xy;
    float detailFootprint=max(0.02,max(length(dFdx(p)),length(dFdy(p))));
    vec2 plane=friendsPlanePoint(rasterPosition);
    float projectedFootprint=max(0.02,max(length(dFdx(plane)),length(dFdy(plane))));
    ripple=vec2(0.0);
    if(friendsSeaBase.z<0.5)return vec4(0.0);
    float end=min(40.0,max(8.0,friendsSeaAppearance.y));
    float range=max(abs(p.x),abs(p.y));
    float blend=1.0-smoothstep(end*0.55,end,range);
    // Evaluate both derivatives before branching. The near mesh has zero projected weight.
    vec4 projected=vec4(0.0,0.0,0.0,friendsSeaBase.z);
    if(blend<1.0)projected=friendsProjectedSample(rasterPosition,plane,projectedFootprint,ripple);
    if(blend<=0.0)return projected;
    float footprint=max(1.0,detailFootprint);
    float gain=friendsProjectedGain(p);
    vec4 shape=friendsProjectedHeight(p,footprint);
    ripple=mix(ripple,friendsOpticalRipple(p,detailFootprint,gain),blend);
    projected.xy=mix(projected.xy,(shape.yz+friendsFineRipple(p,footprint))*gain,blend);
    return projected;
}
#endif
#ifdef VERTEX_SHADER
out vec4 friendsSeaSurface;
out vec3 friendsSeaBase;
#ifndef DH_WATER
out float friendsIceDamping;
#endif
bool friendsMoveSea(inout vec3 pos,float skyLight) {
    friendsSeaBase=vec3(pos.xz,0.0);
    friendsSeaSurface=vec4(0.0);
    #ifndef DH_WATER
    friendsIceDamping=1.0;
    #endif
    #ifdef DH_WATER
    float tolerance=1.15;
    #else
    float tolerance=0.30;
    #endif
    if(abs(pos.y-friendsSeaFrame.y+0.11)>tolerance)return false;
    float range=max(abs(pos.x),abs(pos.z));
    float shore=friendsProjectedShore(pos.xz);
        if(skyLight<0.9) {
        if(range>=46.0)return false;
        vec3 edge=friendsProjectedShoreData(pos.xz);
        float exposed=mix(smoothstep(0.75,1.0,edge.r)*smoothstep(0.0,0.40,edge.b),1.0,smoothstep(32.0,46.0,range));
        if(exposed<0.95)return false;
    }
    float region=friendsProjectedRegion(pos.xz);
    friendsSeaBase.z=1.0;
    friendsSeaSurface.w=shore*region;
    #ifndef DH_WATER
    friendsIceDamping=shore;
    #endif
    // Real relief only in the inspected shoreline window; never deform coarse LODs.
    float end=min(40.0,max(8.0,friendsSeaAppearance.y));
    float mesh=1.0-smoothstep(end*0.55,end,range);
    if(mesh>0.0&&shore>0.0) {
        vec4 shape=friendsProjectedHeight(pos.xz,1.0);
        float tide=friendsSeaFrame.w*smoothstep(1.0/3.0,1.0,region);
        pos.y+=(shape.x*region+tide)*shore*mesh;
    }
    return true;
}
#endif
#endif
