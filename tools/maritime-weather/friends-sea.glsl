#if defined OVERWORLD && !defined GBUFFERS_COLORWHEEL_TRANSLUCENT
uniform sampler2D friendsShoreMap;
uniform vec4 friendsSeaFrame;
uniform vec4 friendsWave0, friendsWave1, friendsWave2, friendsWave3;
uniform vec4 friendsWave4, friendsWave5, friendsWave6, friendsWave7;

vec2 friendsColumn(ivec2 cell) {
    return texelFetch(friendsShoreMap, cell & ivec2(127), 0).rg;
}
float friendsHeight(vec4 component, vec2 pos) {
    return component.w * cos(dot(component.xy, pos) + component.z);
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
    float h = friendsSeaFrame.w +
        friendsHeight(friendsWave0,pos.xz) + friendsHeight(friendsWave1,pos.xz) +
        friendsHeight(friendsWave2,pos.xz) + friendsHeight(friendsWave3,pos.xz) +
        friendsHeight(friendsWave4,pos.xz) + friendsHeight(friendsWave5,pos.xz) +
        friendsHeight(friendsWave6,pos.xz) + friendsHeight(friendsWave7,pos.xz);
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
