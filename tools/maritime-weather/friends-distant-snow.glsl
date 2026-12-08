#if defined FRAGMENT_SHADER && defined OVERWORLD
uniform sampler2D friendsDistantSnowMap;
uniform float friendsDistantSnowReady;
uniform vec3 friendsDistantSnowScale;

void friendsApplyDistantSnow(inout vec4 color,vec3 worldPos,vec3 worldNormal,float sky,int material) {
    if(friendsDistantSnowReady<0.5 || sky<0.7 || worldNormal.y<0.35) return;
    bool natural=material==DH_BLOCK_GRASS || material==DH_BLOCK_DIRT || material==DH_BLOCK_STONE
        || material==DH_BLOCK_DEEPSLATE || material==DH_BLOCK_SAND || material==DH_BLOCK_TERRACOTTA
        || material==DH_BLOCK_LEAVES;
    if(!natural) return;
    float snow=0.0;
    for(int layer=0;layer<3;layer++) {
        float scale=friendsDistantSnowScale[layer];
        vec2 cell=floor(worldPos.xz/scale);
        vec4 data=texelFetch(friendsDistantSnowMap,ivec2(mod(cell,256.0))+ivec2(layer*256,0),0);
        if(any(greaterThan(abs(data.xy-cell),vec2(0.25)))) continue;
        // Do not paint visible cave floors or the underside of overhangs.
        if(abs(worldPos.y-data.w)>max(6.0,scale*0.25)) return;
        snow=data.z; break;
    }
    if(snow<=0.0) return;
    // At distance use a continuous albedo mix, avoiding subpixel snow grain shimmer.
    float coverage=clamp(snow*1.35,0.0,1.0)*smoothstep(0.35,0.8,worldNormal.y);
    color.rgb=mix(color.rgb,vec3(0.88,0.92,0.96),coverage);
}
#endif
