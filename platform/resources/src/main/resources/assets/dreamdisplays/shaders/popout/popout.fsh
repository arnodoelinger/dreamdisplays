#version 150

uniform sampler2D tex;
uniform vec4 crop;

in vec2 vUv;

out vec4 fragColor;

void main() {
    fragColor = texture(tex, crop.xy + vUv * crop.zw);
}
