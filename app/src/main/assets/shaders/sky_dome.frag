#version 300 es
precision highp float;

in vec3 vDir;

uniform float uTime;
uniform vec3 uHorizon;
uniform vec3 uMid;
uniform vec3 uZenith;
uniform vec3 uLower;
uniform vec3 uSunDir;

out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x),
        mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x),
        f.y
    );
}

void main() {
    vec3 d = normalize(vDir);
    float h = d.y;
    vec3 col = mix(uLower, uHorizon, smoothstep(-0.28, 0.03, h));
    col = mix(col, uMid, smoothstep(0.03, 0.34, h));
    col = mix(col, uZenith, smoothstep(0.32, 0.85, h));

    if (h > -0.05) {
        vec2 cuv = d.xz / (max(h, 0.08) + 0.14) * 1.35 + vec2(uTime * 0.008, uTime * 0.003);
        float c1 = noise(cuv * 2.1);
        float c2 = noise(cuv * 4.4 + 2.7);
        float cloud = smoothstep(0.47, 0.78, c1 * 0.7 + c2 * 0.3)
            * smoothstep(-0.04, 0.12, h)
            * smoothstep(0.7, 0.2, h);
        vec3 cloudCol = mix(
            vec3(0.99, 0.87, 0.88),
            vec3(1.0, 0.96, 0.92),
            clamp(dot(d, normalize(uSunDir)) * 0.5 + 0.5, 0.0, 1.0)
        );
        col = mix(col, cloudCol, cloud * 0.6);
    }

    float sunAmt = max(dot(d, normalize(uSunDir)), 0.0);
    col += vec3(1.0, 0.86, 0.72) * pow(max(sunAmt, 0.0001), 14.0) * 0.42;
    col += vec3(1.0, 0.95, 0.88) * smoothstep(0.996, 0.999, sunAmt) * 0.52;

    fragColor = vec4(col, 1.0);
}
