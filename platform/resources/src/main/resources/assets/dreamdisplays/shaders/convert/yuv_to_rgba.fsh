#version 150

uniform sampler2D PlaneY;
uniform sampler2D PlaneU;
uniform sampler2D PlaneV;

out vec4 fragColor;

void main() {
    vec2 chroma = gl_FragCoord.xy * 0.5 / vec2(textureSize(PlaneU, 0));
    float y = (texelFetch(PlaneY, ivec2(gl_FragCoord.xy), 0).r - 0.0625) * 1.164384;
    float u = texture(PlaneU, chroma).r - 0.5;
    float v = texture(PlaneV, chroma).r - 0.5;
    vec3 rgb = vec3(
        y + 1.792741 * v,
        y - 0.213249 * u - 0.532909 * v,
        y + 2.112402 * u
    );
    fragColor = vec4(clamp(rgb, 0.0, 1.0), 1.0);
}
