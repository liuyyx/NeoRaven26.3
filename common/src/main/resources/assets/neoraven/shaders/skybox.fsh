#version 410 core

#include <minecraft:dynamictransforms.glsl>

layout(location = 0) in vec2 vUv;
layout(location = 1) in vec4 vParams;

layout(location = 0) out vec4 fragColor;

// 3D value noise from the original Onyx sky shader. The screen UV maps to a forward
// hemisphere, which keeps the clouds continuous instead of screen-space tiles.
vec4 hash4(vec4 px, vec4 py, vec4 pz) {
    px = fract(px * 0.3183099 + 0.1);
    py = fract(py * 0.3183099 + 0.1);
    pz = fract(pz * 0.3183099 + 0.1);
    px *= 17.0;
    py *= 17.0;
    pz *= 17.0;
    return fract(px * py * pz * (px + py + pz));
}

float skyNoise3(vec3 x) {
    vec3 i = floor(x);
    vec3 f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    vec4 cornerX = i.x + vec4(0.0, 1.0, 0.0, 1.0);
    vec4 cornerY = i.y + vec4(0.0, 0.0, 1.0, 1.0);
    vec4 plane = mix(hash4(cornerX, cornerY, vec4(i.z)),
                     hash4(cornerX, cornerY, vec4(i.z + 1.0)), f.z);
    vec2 row = mix(plane.xz, plane.yw, f.x);
    return mix(row.x, row.y, f.y);
}

float skyFbm3(vec3 p, int octaves) {
    float value = 0.0;
    float amplitude = 0.5;
    for (int i = 0; i < 6; i++) {
        if (i >= octaves) break;
        value += amplitude * skyNoise3(p);
        p = p * 2.0 + vec3(37.1, 17.7, 29.3);
        amplitude *= 0.5;
    }
    return value / (1.0 - exp2(-float(octaves)));
}

float starHash(vec3 p) {
    return fract(sin(dot(p, vec3(127.1, 311.7, 74.7))) * 43758.5453123);
}

void main() {
    float time = ModelOffset.x;
    float preset = floor(ModelOffset.y);
    float strikeInterval = max(1.0, fract(ModelOffset.y) * 100.0);
    float speed = ModelOffset.z;
    float scale = max(1.0, vParams.r * 20.0);
    float strikeChance = clamp(vParams.g, 0.0, 1.0);
    float strikeGlow = max(0.1, vParams.b * 3.0);
    float intensity = clamp(ColorModulator.a, 0.0, 1.0);
    int octaves = int(clamp(vParams.a * 6.0, 1.0, 6.0));
    vec3 base = ColorModulator.rgb;

    // Map the screen ray through the camera rotation so the cloud field stays world-locked.
    vec3 cameraDir = vec3((vUv - 0.5) * vec2(2.0, 1.5), 1.0);
    vec3 dir = normalize(transpose(mat3(ModelViewMat)) * cameraDir);
    vec3 color;

    if (preset < 0.5) {
        float rotation = time * speed * 0.012;
        mat2 skyRotation = mat2(cos(rotation), -sin(rotation), sin(rotation), cos(rotation));
        dir.xz = skyRotation * dir.xz;
        vec3 q = dir * (scale * 0.48);
        float f1 = skyFbm3(q + vec3(time * speed * 0.06, time * speed * 0.02, 0.0), octaves);
        float f2 = skyFbm3(q + f1 * 0.8 + vec3(1.7, 9.2, 3.3) + time * speed * 0.05, octaves);
        vec3 deep = base * 0.22;
        vec3 mid = base * 0.55;
        vec3 accent = base * 0.95;
        vec3 glow = mix(base, vec3(1.0), 0.6);
        color = deep;
        color = mix(color, mid, clamp(f1 * 1.25, 0.0, 1.0));
        color = mix(color, accent, clamp(pow(f2, 1.5) * 1.4, 0.0, 0.85));
        float highlight = pow(clamp(f1 * f2 * 2.6, 0.0, 1.0), 2.2);
        color = mix(color, glow, clamp(highlight, 0.0, 0.6));
    } else if (preset < 1.5) {
        vec3 p = dir * scale;
        p.x += time * speed * 0.08;
        float storm = skyFbm3(p, octaves);
        float flash = starHash(vec3(floor(vUv * scale * 1.7), floor(time / strikeInterval)));
        flash = smoothstep(1.0 - strikeChance, 1.0, flash);
        flash *= 0.35 + 0.65 * sin(time * 19.0 + flash * 6.28);
        color = mix(base * 0.06, base * 0.9, smoothstep(0.2, 0.8, storm * intensity));
        color += vec3(0.82, 0.9, 1.0) * max(0.0, flash) * strikeGlow * 0.8;
    } else {
        vec3 cell = floor(dir * (scale * 18.0));
        float star = starHash(cell);
        float twinkle = 0.55 + 0.45 * sin(time * 2.3 + star * 40.0);
        float stars = smoothstep(0.992 - intensity * 0.01, 1.0, star) * twinkle;
        float halo = pow(max(0.0, 1.0 - length(vUv - 0.5) * 2.1), 3.0);
        color = base * (0.08 + halo * 0.55 * intensity);
        color += vec3(0.85, 0.92, 1.0) * stars * 2.2;
        color += base * skyFbm3(dir * (scale * 0.65) + vec3(time * 0.02, 0.0, 0.0), octaves) * 0.16;
    }

    float elevation = clamp(dir.y * 0.5 + 0.5, 0.0, 1.0);
    color *= 0.78 + 0.22 * elevation;
    fragColor = vec4(color * (1.0 + intensity * 0.25), 1.0);
}
