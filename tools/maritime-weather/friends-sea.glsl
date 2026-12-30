#if defined OVERWORLD && !defined GBUFFERS_COLORWHEEL_TRANSLUCENT
uniform vec4 friendsSeaFrame;
uniform vec4 friendsSeaAppearance;
uniform vec4 friendsSeaRegion;
uniform vec4 friendsSeaPattern;
uniform vec4 friendsWave0, friendsWave1, friendsWave2, friendsWave3;
uniform vec4 friendsWave4, friendsWave5, friendsWave6, friendsWave7;
uniform sampler2D friendsShoreMap;

// Independent, world-anchored packet fields bend crests without moving the mesh sideways.
vec2 friendsPacketCorner(ivec2 cell, uint salt) {
    uint h = uint(cell.x)*1597334677u ^ uint(cell.y)*3812015801u ^ salt;
    h = (h^(h>>16u))*2246822519u;
    h = (h^(h>>13u))*3266489917u;
    h = h^(h>>16u);
    return vec2(h&65535u,h>>16u)*(2.0/65535.0)-1.0;
}
mat3x2 friendsPackets(vec2 pos, int subdivisions, uint salt) {
    float size = 64.0/float(subdivisions);
    vec2 grid = (pos+friendsSeaPattern.zw)/size;
    ivec2 base = ivec2(floor(grid))+ivec2(friendsSeaPattern.xy)*subdivisions;
    vec2 f = fract(grid);
    vec2 u = f*f*f*(f*(f*6.0-15.0)+10.0);
    vec2 du = 30.0*f*f*(f-1.0)*(f-1.0)/size;
    vec2 a=friendsPacketCorner(base,salt), b=friendsPacketCorner(base+ivec2(1,0),salt);
    vec2 c=friendsPacketCorner(base+ivec2(0,1),salt), d=friendsPacketCorner(base+ivec2(1,1),salt);
    return mat3x2(mix(mix(a,b,u.x),mix(c,d,u.x),u.y),
        mix(b-a,d-c,u.y)*du.x,mix(c-a,d-b,u.x)*du.y);
}
vec4 friendsWaveShape(vec4 component, vec2 pos, mat3x2 broad, mat3x2 local,
                     vec2 phaseA, vec2 phaseB, float weight, float footprint) {
    vec2 phaseSlope = component.xy + vec2(dot(phaseA,broad[1])+dot(phaseB,local[1]),
                                         dot(phaseA,broad[2])+dot(phaseB,local[2]));
    float k = length(phaseSlope);
    float retained = 1.0-smoothstep(0.75,2.7,k*footprint);
    if (retained <= 0.0 || abs(component.w) < 0.00001) return vec4(0.0);
    vec2 envelopeWeights = 0.15*normalize(phaseA+vec2(0.001));
    vec2 localWeights = 0.12*normalize(phaseB+vec2(0.001));
    float envelope = 1.0+dot(envelopeWeights,broad[0])+dot(localWeights,local[0]);
    vec2 envelopeSlope=vec2(dot(envelopeWeights,broad[1])+dot(localWeights,local[1]),
                           dot(envelopeWeights,broad[2])+dot(localWeights,local[2]));
    float phase = dot(component.xy,pos)+component.z+dot(phaseA,broad[0])+dot(phaseB,local[0]);
    float c=cos(phase), s=sin(phase);
    // Mild Stokes-like crest sharpening, with its harmonic filtered separately.
    float harmonic = 0.13*(1.0-smoothstep(0.75,2.7,2.0*k*footprint));
    float profile=(c+harmonic*(2.0*c*c-1.0))/1.13;
    float derivative=(-s-4.0*harmonic*c*s)/1.13;
    float base=component.w*retained*weight;
    float height=base*envelope*profile;
    vec2 slope=base*(envelopeSlope*profile+envelope*derivative*phaseSlope);
    return vec4(height,slope,height*k*k);
}
vec4 friendsSpectrum(vec2 pos, float footprint) {
    if (footprint >= 42.0) return vec4(0.0);
    mat3x2 broad = friendsPackets(pos,1,0x9e3779b9u);
    mat3x2 local = friendsPackets(pos,2,0x85ebca6bu);
    vec4 shape=friendsWaveShape(friendsWave0,pos,broad,local,vec2(1.05,0.42),vec2(0.31,-0.46),1.0,footprint)
              +friendsWaveShape(friendsWave1,pos,broad,local,vec2(-0.74,0.94),vec2(-0.49,0.27),1.0,footprint)
              +friendsWaveShape(friendsWave2,pos,broad,local,vec2(0.29,-1.16),vec2(0.51,0.42),1.0,footprint)
              +friendsWaveShape(friendsWave3,pos,broad,local,vec2(-1.04,-0.37),vec2(-0.37,-0.55),1.0,footprint)
              +friendsWaveShape(friendsWave4,pos,broad,local,vec2(0.83,-0.51),vec2(0.37,0.63),0.60,footprint)
              +friendsWaveShape(friendsWave5,pos,broad,local,vec2(0.55,0.91),vec2(-0.68,0.37),0.60,footprint)
              +friendsWaveShape(friendsWave6,pos,broad,local,vec2(-0.91,0.58),vec2(0.46,-0.64),0.48,footprint)
              +friendsWaveShape(friendsWave7,pos,broad,local,vec2(-0.45,-0.88),vec2(-0.51,0.49),0.40,footprint);
    shape.w *= mix(0.10,1.0,smoothstep(-0.4,0.65,broad[0].x+0.45*local[0].y));
    return shape*0.7225*(1.0-smoothstep(24.0,42.0,footprint));
}
float friendsCrest(vec4 shape) {
    return smoothstep(0.15,0.8,shape.x)*smoothstep(0.015,0.10,shape.w)*friendsSeaAppearance.x;
}
float friendsRegionCell(ivec2 cell) {
    float value=texelFetch(friendsShoreMap,cell&ivec2(127),0).a;
    if(abs(value-128.0/255.0)<0.001)return friendsSeaAppearance.w;
    return mix(1.0/3.0,1.0,value);
}
float friendsRegionMask(vec2 pos) {
    vec2 local=pos-friendsSeaRegion.zw;
    if(any(lessThan(local,vec2(8.0)))||any(greaterThan(local,vec2(1008.0))))return friendsSeaAppearance.w;
    vec2 cell=pos/8.0+friendsSeaRegion.xy-0.5;
    ivec2 base=ivec2(floor(cell));vec2 f=fract(cell);
    float a=friendsRegionCell(base),b=friendsRegionCell(base+ivec2(1,0));
    float c=friendsRegionCell(base+ivec2(0,1)),d=friendsRegionCell(base+ivec2(1,1));
    float edge=min(min(local.x,local.y),min(1024.0-local.x,1024.0-local.y));
    return mix(friendsSeaAppearance.w,mix(mix(a,b,f.x),mix(c,d,f.x),f.y),smoothstep(8.0,24.0,edge));
}
#ifdef FRAGMENT_SHADER
vec4 friendsOpticalSurface(vec2 pos, float shoreGain) {
    float footprint=max(length(dFdx(pos)),length(dFdy(pos)));
    if (shoreGain <= 0.001) return vec4(0.0);
    float gain=shoreGain*friendsRegionMask(pos);
    vec4 shape=friendsSpectrum(pos,footprint);
    return vec4(shape.yz*gain,friendsCrest(shape)*gain,gain);
}
vec3 friendsTiltNormal(vec3 value, vec3 up, vec3 tiltedUp) {
    vec3 axis = cross(up, tiltedUp);
    return normalize(value + cross(axis, value)
        + cross(axis, cross(axis, value)) / max(1.0 + dot(up, tiltedUp), 0.001));
}
#ifndef FRIENDS_OPTICS_ONLY
in vec4 friendsSeaSurface;
in vec3 friendsSeaBase;
#ifndef DH_WATER
in float friendsIceDamping;
#endif
vec4 friendsSurfaceDetail() {
    return friendsOpticalSurface(friendsSeaBase.xy, friendsSeaSurface.w * friendsSeaBase.z);
}
#endif
#endif
#ifdef VERTEX_SHADER
out vec4 friendsSeaSurface;
out vec3 friendsSeaBase;
#ifndef DH_WATER
out float friendsIceDamping;
#endif
vec2 friendsColumn(ivec2 cell) {
    return texelFetch(friendsShoreMap, cell & ivec2(127), 0).rg;
}
#ifndef DH_WATER
float friendsIceWeight(float adjacentDistance,float distanceXZ) {
    float edge=smoothstep(0.0,1.0,adjacentDistance);
    return mix(edge,1.0,smoothstep(32.0,46.0,distanceXZ));
}
float friendsIceEdge(ivec2 vertex) {
    float a=texelFetch(friendsShoreMap,(vertex-ivec2(1,1))&ivec2(127),0).b;
    float b=texelFetch(friendsShoreMap,(vertex-ivec2(0,1))&ivec2(127),0).b;
    float c=texelFetch(friendsShoreMap,(vertex-ivec2(1,0))&ivec2(127),0).b;
    float d=texelFetch(friendsShoreMap,vertex&ivec2(127),0).b;
    return friendsIceWeight(min(min(a,b),min(c,d)),0.0);
}
#endif
void friendsResetSea(vec3 pos) {
    friendsSeaSurface=vec4(0.0);
    friendsSeaBase=vec3(pos.xz,0.0);
    #ifndef DH_WATER
    friendsIceDamping=1.0;
    #endif
}
bool friendsMoveSea(inout vec3 pos, float skyLight) {
    friendsResetSea(pos);
    #ifdef DH_WATER
        float tolerance=1.15;
    #else
        float tolerance=0.30;
    #endif
    if (abs(pos.y-friendsSeaFrame.y+0.11)>tolerance) return false;
    float distanceXZ=max(abs(pos.x),abs(pos.z));
    float shoreGain=1.0;
    #ifndef DH_WATER
    float anchor=1.0;
    if (distanceXZ<46.0) {
        ivec2 vertex=ivec2(floor(pos.xz+friendsSeaFrame.xz+0.5));
        vec2 a=friendsColumn(vertex-ivec2(1,1));
        vec2 b=friendsColumn(vertex-ivec2(0,1));
        vec2 c=friendsColumn(vertex-ivec2(1,0));
        vec2 d=friendsColumn(vertex);
        float corners=a.r+b.r+c.r+d.r;
        if (skyLight<0.9 && corners<4.0) return false;
        friendsIceDamping=friendsIceEdge(vertex);
        anchor=smoothstep(3.0,4.0,corners)*friendsIceDamping;
        shoreGain=mix(anchor,1.0,smoothstep(32.0,46.0,distanceXZ));
    } else if (skyLight<0.9) return false;
    #else
    if (skyLight<0.9) return false;
    #endif
    friendsSeaBase=vec3(pos.xz,1.0);
    friendsSeaSurface=vec4(0.0,0.0,0.0,shoreGain);
    #ifndef DH_WATER
    // Fade geometry to the exact native surface before the shoreline scan or the LOD boundary.
    // DH never moves vertices: its coarse quads only receive per-pixel optical waves.
    float meshEnd=max(1.0,friendsSeaAppearance.y);
    float meshGain=1.0-smoothstep(meshEnd*0.52,meshEnd,length(pos.xz));
    if (meshGain>0.0 && anchor>0.0) {
        float waterGain=friendsRegionMask(pos.xz);
        vec4 shape=friendsSpectrum(pos.xz,1.0);
        float tide=friendsSeaFrame.w*smoothstep(1.0/3.0,1.0,waterGain);
        pos.y+=(shape.x*waterGain+tide)*anchor*meshGain;
    }
    #endif
    return true;
}
#endif
#endif
