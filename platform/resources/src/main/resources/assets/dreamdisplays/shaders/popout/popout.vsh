#version 150

in vec2 pos;
in vec2 uv;

out vec2 vUv;

void main() {
    gl_Position = vec4(pos, 0.0, 1.0);
    vUv = uv;
}
