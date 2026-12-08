uniform sampler2D DiffuseSampler0;
uniform float Intensity;
in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec4 scene = texture(DiffuseSampler0, texCoord);
    vec2 offset = texCoord - 0.5;
    float edge = smoothstep(0.06, 0.46, dot(offset, offset)) * clamp(Intensity, 0.0, 1.0);
    vec3 frost = scene.rgb * vec3(0.86, 0.94, 1.0) + vec3(0.035, 0.04, 0.05);
    fragColor = vec4(mix(scene.rgb, frost, edge * 0.45), scene.a);
}
