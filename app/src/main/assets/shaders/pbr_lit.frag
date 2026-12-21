#version 300 es
precision highp float;

in vec3 vWorldPos;
in vec3 vNormal;
in vec2 vUv;

uniform vec3 uCameraPos;
uniform vec3 uBaseColor;
uniform vec3 uEmissive;
uniform float uRoughness;
uniform float uUseTexture;
uniform float uAlphaCutoff;
uniform vec2 uUvScale;
uniform sampler2D uAlbedoTex;

uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform vec3 uSkyFillColor;
uniform vec3 uGroundFillColor;
uniform vec3 uFogColor;
uniform float uFogDensity;
uniform float uUnlit;

out vec4 fragColor;

void main() {
    vec4 tex = vec4(1.0);
    if (uUseTexture > 0.5) {
        tex = texture(uAlbedoTex, vUv * uUvScale);
        if (tex.a < uAlphaCutoff) {
            discard;
        }
    }

    vec3 albedo = uBaseColor * tex.rgb;
    if (uUnlit > 0.5) {
        float dist = length(uCameraPos - vWorldPos);
        float fogFactor = 1.0 - exp(-uFogDensity * uFogDensity * dist * dist);
        vec3 col = mix(albedo + uEmissive, uFogColor, clamp(fogFactor * 0.45, 0.0, 1.0));
        fragColor = vec4(col, tex.a);
        return;
    }

    vec3 N = normalize(vNormal);
    vec3 L = normalize(uSunDir);
    vec3 V = normalize(uCameraPos - vWorldPos);
    vec3 H = normalize(L + V);

    // Warm directional key light + cool hemisphere fill
    float ndl = max(dot(N, L), 0.0);
    float hemi = N.y * 0.5 + 0.5;
    vec3 ambient = mix(uGroundFillColor, uSkyFillColor, hemi) * albedo;
    vec3 diffuse = uSunColor * ndl * albedo;

    // Soft Blinn-Phong specular scaled by roughness (clamped base avoids pow(0,y) NaN on mobile GPUs)
    float shininess = mix(96.0, 8.0, clamp(uRoughness, 0.05, 1.0));
    float specBase = max(dot(N, H), 0.0001);
    float specAmt = pow(specBase, shininess) * (1.0 - uRoughness * 0.72) * 0.42;
    vec3 specular = uSunColor * specAmt;

    // Subtle rim light for architectural separation
    float rimBase = max(1.0 - max(dot(N, V), 0.0), 0.0001);
    float rim = pow(rimBase, 3.0) * 0.14;
    vec3 color = ambient + diffuse + specular + uSkyFillColor * rim + uEmissive;

    // Exponential squared horizon fog matched to pastel sunset sky
    float dist = length(uCameraPos - vWorldPos);
    float fogFactor = 1.0 - exp(-uFogDensity * uFogDensity * dist * dist);
    color = mix(color, uFogColor, clamp(fogFactor, 0.0, 1.0));

    // Gentle filmic-like tone curve
    color = color / (color + vec3(0.85));
    color = pow(max(color, vec3(0.0001)), vec3(1.0 / 2.2));
    fragColor = vec4(color, 1.0);
}
