#if defined OVERWORLD && !defined GBUFFERS_COLORWHEEL_TRANSLUCENT
// Height, slope and crest strength come from the same weather-driven spectrum.
#ifdef FRAGMENT_SHADER
in vec4 friendsSeaSurface;
vec3 friendsTiltNormal(vec3 value, vec3 up, vec3 tiltedUp) {
    vec3 axis = cross(up, tiltedUp);
    return normalize(value + cross(axis, value)
        + cross(axis, cross(axis, value)) / max(1.0 + dot(up, tiltedUp), 0.001));
}
#endif
#ifdef VERTEX_SHADER
out vec4 friendsSeaSurface;
uniform sampler2D friendsShoreMap;
uniform vec4 friendsSeaFrame;
uniform vec4 friendsSeaAppearance;
uniform vec4 friendsWave0, friendsWave1, friendsWave2, friendsWave3;
uniform vec4 friendsWave4, friendsWave5, friendsWave6, friendsWave7;

vec2 friendsColumn(ivec2 cell) {
    return texelFetch(friendsShoreMap, cell & ivec2(127), 0).rg;
}
vec4 friendsWaveShape(vec4 component, vec2 pos) {
    float phase = dot(component.xy, pos) + component.z;
    float height = component.w * cos(phase);
    vec2 slope = -component.w * sin(phase) * component.xy;
    return vec4(height, slope, height * dot(component.xy, component.xy));
}
bool friendsMoveSea(inout vec3 pos) {
    float distanceXZ = max(abs(pos.x), abs(pos.z));
    if (distanceXZ >= 46.0 || abs(pos.y - friendsSeaFrame.y + 0.11) > 0.30) return false;
    vec2 grid = pos.xz + friendsSeaFrame.xz;
    ivec2 vertex = ivec2(floor(grid + 0.5));
    vec2 a = friendsColumn(vertex - ivec2(1,1));
    vec2 b = friendsColumn(vertex - ivec2(0,1));
    vec2 c = friendsColumn(vertex - ivec2(1,0));
    vec2 d = friendsColumn(vertex);
    if (max(max(a.r,b.r),max(c.r,d.r)) < 0.5) return false;
    float fade = 1.0 - smoothstep(32.0,46.0,distanceXZ);
    vec4 shape =
        friendsWaveShape(friendsWave0,pos.xz) + friendsWaveShape(friendsWave1,pos.xz) +
        friendsWaveShape(friendsWave2,pos.xz) + friendsWaveShape(friendsWave3,pos.xz) +
        friendsWaveShape(friendsWave4,pos.xz) + friendsWaveShape(friendsWave5,pos.xz) +
        friendsWaveShape(friendsWave6,pos.xz) + friendsWaveShape(friendsWave7,pos.xz);
    float h = friendsSeaFrame.w + shape.x;
    float t = clamp((distanceXZ - 32.0) / 14.0, 0.0, 1.0);
    float fadeDerivative = -6.0 * t * (1.0 - t) / 14.0;
    vec2 distanceGradient = abs(pos.x) > abs(pos.z) ? vec2(sign(pos.x),0.0) : vec2(0.0,sign(pos.z));
    vec2 slope = shape.yz * fade + h * fadeDerivative * distanceGradient;
    float crest = smoothstep(0.15,0.8,shape.x) * smoothstep(0.015,0.10,shape.w);
    friendsSeaSurface = vec4(slope, crest * fade * friendsSeaAppearance.x, 1.0);
    pos.y += h * fade;
    vec2 inland = vec2(b.g + d.g - a.g - c.g, c.g + d.g - a.g - b.g);
    if (h > 0.0 && dot(inland,inland) > 0.1) {
        inland = normalize(inland);
        float reach = min(2.5, 2.0 * h) * fade;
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
