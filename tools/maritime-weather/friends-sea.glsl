#if defined OVERWORLD && !defined GBUFFERS_COLORWHEEL_TRANSLUCENT
// Height, slope and crest strength come from the same weather-driven spectrum.
uniform vec4 friendsSeaFrame;
uniform vec4 friendsSeaAppearance;
uniform vec4 friendsSeaRegion;
uniform vec4 friendsSeaPattern;
uniform vec4 friendsWave0, friendsWave1, friendsWave2, friendsWave3;

// Smooth random wave packets on a world-anchored integer lattice. Four integer hashes,
// no texture fetches and no extra short-wave components. Camera origin is split on the CPU.
vec2 friendsPacketCorner(ivec2 cell) {
    uint h=uint(cell.x)*1597334677u ^ uint(cell.y)*3812015801u ^ 0x9e3779b9u;
    h=(h^(h>>16u))*2246822519u;
    h=(h^(h>>13u))*3266489917u;
    h=h^(h>>16u);
    return vec2(h&65535u,h>>16u)*(2.0/65535.0)-1.0;
}
mat3x2 friendsPackets(vec2 pos) {
    vec2 grid=(pos+friendsSeaPattern.zw)/64.0;
    ivec2 base=ivec2(floor(grid))+ivec2(friendsSeaPattern.xy);
    vec2 f=fract(grid);
    vec2 u=f*f*f*(f*(f*6.0-15.0)+10.0);
    vec2 du=30.0*f*f*(f-1.0)*(f-1.0)/64.0;
    vec2 a=friendsPacketCorner(base),b=friendsPacketCorner(base+ivec2(1,0));
    vec2 c=friendsPacketCorner(base+ivec2(0,1)),d=friendsPacketCorner(base+ivec2(1,1));
    return mat3x2(mix(mix(a,b,u.x),mix(c,d,u.x),u.y),
        mix(b-a,d-c,u.y)*du.x,mix(c-a,d-b,u.x)*du.y);
}
vec4 friendsWaveShape(vec4 component, vec2 pos, mat2 jacobian, mat3x2 packet,
                     vec2 amplitudeWeight, vec2 phaseWeight, float footprint) {
    vec2 phaseSlope=transpose(jacobian)*component.xy
        +vec2(dot(phaseWeight,packet[1]),dot(phaseWeight,packet[2]));
    float retained=1.0-smoothstep(1.0,3.0,length(phaseSlope)*footprint);
    if(retained<=0.0)return vec4(0.0);
    float phase=dot(component.xy,pos)+component.z+dot(phaseWeight,packet[0]);
    float envelope=1.0+dot(amplitudeWeight,packet[0]);
    vec2 envelopeSlope=vec2(dot(amplitudeWeight,packet[1]),dot(amplitudeWeight,packet[2]));
    float base=component.w*retained;
    float height=base*envelope*cos(phase);
    vec2 slope=base*(envelopeSlope*cos(phase)-envelope*sin(phase)*phaseSlope);
    return vec4(height,slope,height*dot(phaseSlope,phaseSlope));
}
vec4 friendsSpectrum(vec2 pos, float footprint) {
    mat3x2 packet=friendsPackets(pos);
    vec2 offset=vec2(6.0,5.0)*packet[0];
    mat2 jacobian=mat2(1.0)+mat2(
        vec2(6.0*packet[1].x,5.0*packet[1].y),
        vec2(6.0*packet[2].x,5.0*packet[2].y));
    pos+=offset;
    // Independent envelopes/phases break coherent rows without adding little bumps.
    vec4 shape=friendsWaveShape(friendsWave0,pos,jacobian,packet,vec2(0.28,0.10),vec2(0.0,0.65),footprint)
              +friendsWaveShape(friendsWave1,pos,jacobian,packet,vec2(-0.20,0.24),vec2(-0.8,0.0),footprint)
              +friendsWaveShape(friendsWave2,pos,jacobian,packet,vec2(0.18,-0.22),vec2(0.5,0.4),footprint)
              +friendsWaveShape(friendsWave3,pos,jacobian,packet,vec2(-0.24,-0.14),vec2(0.55,-0.65),footprint);
    // Foam forms in patches, rather than painting every crest into an uninterrupted stripe.
    shape.w*=mix(0.2,1.0,smoothstep(-0.4,0.6,packet[0].x+0.2*packet[0].y));
    // Keep the 0.7 sea profile across packs and DH, including the original attenuation.
    return shape*0.7225;
}
float friendsCrest(vec4 shape) {
    return smoothstep(0.15,0.8,shape.x) * smoothstep(0.015,0.10,shape.w) * friendsSeaAppearance.x;
}
#ifdef FRAGMENT_SHADER
in vec4 friendsSeaSurface;
in vec3 friendsSeaBase;
#ifndef DH_WATER
in float friendsIceDamping;
#endif
vec4 friendsSurfaceDetail() {
    vec4 result = friendsSeaSurface;
    float distant = smoothstep(64.0,128.0,length(friendsSeaBase.xy));
    // Per-pixel slopes keep coarse DH quads visibly moving even when geometry is sparse.
    float footprint = max(length(dFdx(friendsSeaBase.xy)), length(dFdy(friendsSeaBase.xy)));
    if (distant > 0.0 && friendsSeaBase.z > 0.5) {
        vec4 shape = friendsSpectrum(friendsSeaBase.xy, footprint);
        result.xyz = mix(result.xyz, vec3(shape.yz, friendsCrest(shape)) * result.w, distant);
    }
    return result;
}
vec3 friendsTiltNormal(vec3 value, vec3 up, vec3 tiltedUp) {
    vec3 axis = cross(up, tiltedUp);
    return normalize(value + cross(axis, value)
        + cross(axis, cross(axis, value)) / max(1.0 + dot(up, tiltedUp), 0.001));
}
#endif
#ifdef VERTEX_SHADER
out vec4 friendsSeaSurface;
out vec3 friendsSeaBase;
#ifndef DH_WATER
out float friendsIceDamping;
#endif
uniform sampler2D friendsShoreMap;

float friendsRegionCell(ivec2 cell) {
    // Unknown cells use the view-origin biome; known inland has one-third wave height.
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
vec2 friendsColumn(ivec2 cell) {
    return texelFetch(friendsShoreMap, cell & ivec2(127), 0).rg;
}
#ifndef DH_WATER
float friendsIceWeight(float adjacentDistance,float distanceXZ) {
    float edge=smoothstep(0.0,1.0,adjacentDistance);
    return mix(edge,1.0,smoothstep(32.0,46.0,distanceXZ));
}
float friendsIceEdge(ivec2 vertex,float distanceXZ) {
    float a=texelFetch(friendsShoreMap,(vertex-ivec2(1,1))&ivec2(127),0).b;
    float b=texelFetch(friendsShoreMap,(vertex-ivec2(0,1))&ivec2(127),0).b;
    float c=texelFetch(friendsShoreMap,(vertex-ivec2(1,0))&ivec2(127),0).b;
    float d=texelFetch(friendsShoreMap,vertex&ivec2(127),0).b;
    return friendsIceWeight(min(min(a,b),min(c,d)),distanceXZ);
}
#endif
bool friendsMoveSea(inout vec3 pos, float skyLight) {
    float distanceXZ = max(abs(pos.x), abs(pos.z));
    #ifdef DH_WATER
        float tolerance = 1.15; // DH quantizes the fluid surface to block heights.
    #else
        float tolerance = 0.30;
    #endif
    if (abs(pos.y - friendsSeaFrame.y + 0.11) > tolerance) return false;
    vec2 grid = pos.xz + friendsSeaFrame.xz;
    ivec2 vertex = ivec2(floor(grid + 0.5));
    vec2 a=vec2(1.0,0.0), b=a, c=a, d=a;
    float nearMask = 1.0;
    if (distanceXZ < 46.0) {
        a = friendsColumn(vertex - ivec2(1,1));
        b = friendsColumn(vertex - ivec2(0,1));
        c = friendsColumn(vertex - ivec2(1,0));
        d = friendsColumn(vertex);
        nearMask = mix(max(max(a.r,b.r),max(c.r,d.r)), 1.0, smoothstep(32.0,46.0,distanceXZ));
    }
    float waterGain = friendsRegionMask(pos.xz);
    // Keep the water mesh attached to non-beach shores. Shared vertices use the same columns.
    float waterCorners = a.r + b.r + c.r + d.r;
    // On the near mesh the live height map identifies exposed water even
    // when the pack attenuates its sky light. Keep roofs and distant caves dry.
    if (skyLight < 0.9 && (distanceXZ >= 46.0 || waterCorners < 4.0)) return false;
    float beach = max(max(a.g,b.g),max(c.g,d.g));
    float coastalAnchor = mix(smoothstep(3.0,4.0,waterCorners),1.0,
                            smoothstep(32.0,46.0,distanceXZ));
    float tideGain = smoothstep(1.0/3.0, 1.0, waterGain) * coastalAnchor;
    if (nearMask <= 0.0) return false;
    #ifndef DH_WATER
    friendsIceDamping=distanceXZ<46.0?friendsIceEdge(vertex,distanceXZ):1.0;
    nearMask *= friendsIceDamping;
    #endif
    // Same geometry filter in vanilla and DH: no jump at the renderer boundary.
    vec4 shape = friendsSpectrum(pos.xz, max(1.0,length(pos.xz)/64.0));
    float tide = friendsSeaFrame.w * tideGain * nearMask;
    nearMask *= max(coastalAnchor, beach * (1.0-smoothstep(32.0,46.0,distanceXZ)));
    float wave = shape.x * waterGain;
    friendsSeaBase = vec3(pos.xz,1.0);
    friendsSeaSurface = vec4(shape.yz * nearMask * waterGain, friendsCrest(shape) * nearMask * waterGain, nearMask * waterGain);
    pos.y += wave * nearMask + tide;
    vec2 inland = vec2(b.g + d.g - a.g - c.g, c.g + d.g - a.g - b.g);
    if (wave > 0.0 && dot(inland,inland) > 0.1) {
        inland = normalize(inland);
        float reach = min(2.5, 2.0 * wave) * nearMask * (1.0-smoothstep(32.0,46.0,distanceXZ));
        float allowed = 0.0;
        for (int stepIndex = 1; stepIndex <= 6; ++stepIndex) {
            float stepLength = reach * float(stepIndex) / 6.0;
            if (friendsColumn(ivec2(floor(vec2(vertex) + inland * stepLength))).g < 0.5) break;
            allowed = stepLength;
        }
        pos.xz += inland * allowed;
    }
    return true;
}
#endif
#endif
