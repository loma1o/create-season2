// RoofMap stores the free vertical interval as (ceiling, floor, snow base, snow pace).
// Test the receiving column too: starting at step 1 would jump over closed glass.
bool friendsDriftGap(vec4 gap, float height, float level) {
    return gap.y <= height + 0.6 && gap.x >= level + 1.0;
}

uniform sampler2D AwPaneMap;
uniform float AwPaneReady;

// Analytic segment/box test. Parallel wind must not turn a zero component into NaN.
bool friendsPaneAxis(float origin, float direction, float low, float high, inout vec2 interval) {
    if (abs(direction) < 0.000001) return origin >= low && origin <= high;
    float a = (low - origin) / direction;
    float b = (high - origin) / direction;
    interval.x = max(interval.x, min(a, b));
    interval.y = min(interval.y, max(a, b));
    return interval.x <= interval.y;
}

bool friendsPaneBox(vec3 origin, vec3 direction, vec3 low, vec3 high, float distance) {
    vec2 interval = vec2(0.0, distance);
    return friendsPaneAxis(origin.x, direction.x, low.x, high.x, interval)
        && friendsPaneAxis(origin.y, direction.y, low.y, high.y, interval)
        && friendsPaneAxis(origin.z, direction.z, low.z, high.z, interval);
}

// Only refine the starting column immediately below partial glass. Full blocks,
// unknown data and other levels keep AW's conservative vertical-gap requirement.
bool friendsPaneOpening(vec2 start, float height, vec2 upwind) {
    if (AwPaneReady < 0.5) return false;
    ivec2 at = ivec2(mod(floor(start), 256.0));
    vec4 meta = texelFetch(AwPaneMap, at, 0);
    vec2 window = floor(floor(start) / 256.0) + AwRoofCam.xz;
    if (abs(meta.x - window.x) + abs(meta.y - window.y) > 0.5
        || meta.w <= meta.z || abs(height - meta.z) > 0.6) return false;
    vec2 local = fract(start);
    vec2 edge = mix(local, vec2(1.0) - local, step(vec2(0.0), upwind));
    vec2 exitAt = edge / max(abs(upwind), vec2(0.000001));
    float distance = min(exitAt.x, exitAt.y);
    vec3 origin = vec3(local.x, height + 0.002, local.y);
    vec3 direction = vec3(upwind.x, 0.5, upwind.y);
    for (int i = 1; i <= 4; i++) {
        vec4 rectangle = texelFetch(AwPaneMap, at + ivec2(i * 256, 0), 0);
        if (rectangle.z <= rectangle.x || rectangle.w <= rectangle.y) continue;
        if (friendsPaneBox(origin, direction, vec3(rectangle.x, meta.z, rectangle.y),
                vec3(rectangle.z, meta.w, rectangle.w), distance)) return false;
    }
    return true;
}
