#ifdef FRIENDS_MAKEUP
vec4 friendsMakeupSurface(vec3 rasterPosition,out vec2 p,out float detailFootprint) {
    p=friendsMaterialPoint(rasterPosition);
    detailFootprint=max(0.02,max(length(dFdx(p)),length(dFdy(p))));
    if(friendsSeaBase.z<0.5)return vec4(0.0);
    float gain=friendsProjectedGain(p);
    vec4 shape=friendsProjectedHeight(p,max(1.0,detailFootprint));
    return vec4(shape.yz*gain,gain,1.0);
}
vec2 friendsMakeupRipple(sampler2D noiseTexture,vec2 worldPoint,float seaHeight,
                        float footprint,float distance,float phase,float turbulence,float gain) {
    if(friendsSeaAppearance.z<1.5||gain<=0.0)return vec2(0.0);
    vec2 p=worldPoint-seaHeight*0.2;
    float mediumFade=1.0-smoothstep(0.35,2.2,footprint);
    float fineFade=1.0-smoothstep(0.10,0.65,footprint);
    float broadFade=1.0-smoothstep(1.4,5.0,footprint);
    float closeFade=1.0-smoothstep(24.0,48.0,distance);
    vec2 slope=vec2(0.0);
    if(broadFade>0.0)slope+=(texture2DLod(noiseTexture,p*0.03125-phase,0.0).rg-0.5)*broadFade;
    if(mediumFade*closeFade>0.0)slope+=(texture2DLod(noiseTexture,p*0.05+vec2(phase),0.0).rg-0.5)*mediumFade*closeFade;
    if(fineFade*closeFade>0.0)slope+=(texture2DLod(noiseTexture,p*0.125+vec2(phase,-phase),0.0).rg-0.5)*0.66*fineFade*closeFade;
    slope*=0.40*gain/max(turbulence,0.30);
    return slope*min(1.0,0.18/max(length(slope),0.0001));
}
vec3 friendsMakeupSafeRay(vec3 ray,vec3 up) {
    ray=normalize(ray);
    up=normalize(up);
    float y=dot(ray,up), d=y-0.025;
    float above=0.025+0.5*(d+sqrt(d*d+0.0016));
    return normalize(ray+up*(above-y));
}
bool friendsMakeupBelowPlane(vec2 uv,float depth,mat4 inverseProjection,mat4 inverseView) {
    if(depth>=0.9999)return false;
    vec4 hit=inverseProjection*vec4(uv*2.0-1.0,depth*2.0-1.0,1.0);
    if(abs(hit.w)<0.00001)return false;
    vec3 scene=(inverseView*vec4(hit.xyz/hit.w,1.0)).xyz;
    return scene.y<friendsSeaFrame.y-0.02;
}
#endif
