#if defined OVERWORLD && !defined GBUFFERS_COLORWHEEL_TRANSLUCENT
// Height, slope and crest strength come from the same weather-driven spectrum.
uniform vec4 friendsSeaFrame;
uniform vec4 friendsSeaAppearance;
uniform vec4 friendsWave0, friendsWave1, friendsWave2, friendsWave3;

// Two broad world-anchored fields bend the distant wave trains into groups.
// Their camera phases are reduced on the CPU, retaining precision far from spawn.
vec4 friendsWaveShape(vec4 component, vec2 pos, mat2 jacobian,
                     float envelope, vec2 envelopeSlope, float footprint) {
    vec2 phaseSlope = transpose(jacobian) * component.xy;
    float retained = 1.0 - smoothstep(1.0, 3.0, length(phaseSlope) * footprint);
    if (retained <= 0.0) return vec4(0.0);
    float phase = dot(component.xy, pos) + component.z;
    float base = component.w * retained;
    float height = base * envelope * cos(phase);
    // Include group and transition derivatives so normals follow the displaced surface.
    vec2 slope = base * (envelopeSlope * cos(phase) - envelope * sin(phase) * phaseSlope);
    return vec4(height, slope, height * dot(phaseSlope, phaseSlope));
}
vec4 friendsSpectrum(vec2 pos, float footprint) {
    float distanceXZ = length(pos);
    float t = clamp((distanceXZ - 96.0) / 160.0, 0.0, 1.0);
    float groupMask = t * t * (3.0 - 2.0 * t);
    mat2 jacobian = mat2(1.0);
    float envelope = 1.0;
    vec2 envelopeSlope = vec2(0.0);
    if (groupMask > 0.0) {
        vec2 groupK0 = vec2(0.0091, 0.0057);
        vec2 groupK1 = vec2(-0.0043, 0.0109);
        vec2 phase = vec2(dot(groupK0, pos), dot(groupK1, pos)) + friendsSeaAppearance.yz;
        vec2 groupSin = sin(phase), groupCos = cos(phase);
        vec2 maskSlope = (6.0 * t * (1.0 - t) / 160.0) * pos / max(distanceXZ, 0.001);
        vec2 offset = vec2(4.0, 3.0) * groupSin;
        jacobian += outerProduct(offset, maskSlope) + groupMask * mat2(
            vec2(4.0 * groupCos.x * groupK0.x, 3.0 * groupCos.y * groupK1.x),
            vec2(4.0 * groupCos.x * groupK0.y, 3.0 * groupCos.y * groupK1.y));
        float variation = dot(vec2(0.16, 0.10), groupSin);
        envelope += groupMask * variation;
        envelopeSlope = maskSlope * variation + groupMask *
            (0.16 * groupCos.x * groupK0 + 0.10 * groupCos.y * groupK1);
        pos += groupMask * offset;
    }
    vec4 shape = friendsWaveShape(friendsWave0,pos,jacobian,envelope,envelopeSlope,footprint)
               + friendsWaveShape(friendsWave1,pos,jacobian,envelope,envelopeSlope,footprint)
               + friendsWaveShape(friendsWave2,pos,jacobian,envelope,envelopeSlope,footprint)
               + friendsWaveShape(friendsWave3,pos,jacobian,envelope,envelopeSlope,footprint);
    return shape * 0.85;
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
        #ifndef DH_WATER
        shape *= friendsIceDamping;
        #endif
        result.xyz = mix(result.xyz, vec3(shape.yz, friendsCrest(shape)), distant);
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
    if (abs(pos.y - friendsSeaFrame.y + 0.11) > tolerance || skyLight < 0.9) return false;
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
    if (nearMask <= 0.0) return false;
    #ifndef DH_WATER
    friendsIceDamping=distanceXZ<46.0?friendsIceEdge(vertex,distanceXZ):1.0;
    nearMask *= friendsIceDamping;
    #endif
    // Same geometry filter in vanilla and DH: no jump at the renderer boundary.
    vec4 shape = friendsSpectrum(pos.xz, max(1.0,length(pos.xz)/64.0));
    float h = friendsSeaFrame.w + shape.x;
    friendsSeaBase = vec3(pos.xz,1.0);
    friendsSeaSurface = vec4(shape.yz * nearMask, friendsCrest(shape) * nearMask, 1.0);
    pos.y += h * nearMask;
    vec2 inland = vec2(b.g + d.g - a.g - c.g, c.g + d.g - a.g - b.g);
    if (h > 0.0 && dot(inland,inland) > 0.1) {
        inland = normalize(inland);
        float reach = min(2.5, 2.0 * h) * nearMask * (1.0-smoothstep(32.0,46.0,distanceXZ));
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
