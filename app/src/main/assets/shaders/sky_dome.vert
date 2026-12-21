#version 300 es
precision highp float;

layout(location = 0) in vec3 aPosition;

uniform mat4 uViewProj;
uniform vec3 uCameraPos;

out vec3 vDir;

void main() {
    vDir = normalize(aPosition);
    vec4 wp = vec4(aPosition + uCameraPos, 1.0);
    gl_Position = uViewProj * wp;
}
