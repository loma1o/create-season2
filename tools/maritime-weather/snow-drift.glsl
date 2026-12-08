// RoofMap stores the free vertical interval as (ceiling, floor, snow base, snow pace).
// Test the receiving column too: starting at step 1 would jump over closed glass.
bool friendsDriftGap(vec4 gap, float height, float level) {
    return gap.y <= height + 0.6 && gap.x >= level + 1.0;
}
