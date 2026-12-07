#version 150

// Energia procedural para esferas, pilares e feixes (formas sem textura).
// Plasma 3D turbulento + brilho de borda (fresnel aproximado) + nucleo quente que vai ao branco.

uniform vec4 ColorModulator;
uniform float GameTime;
uniform float FogStart;
uniform float FogEnd;

in vec4 vertexColor;
in vec3 localPos;
in vec3 viewPos;
in float vDist;

out vec4 fragColor;

float hash3(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.x + p.y) * p.z);
}

float vnoise3(vec3 p) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float n000 = hash3(i);
    float n100 = hash3(i + vec3(1, 0, 0));
    float n010 = hash3(i + vec3(0, 1, 0));
    float n110 = hash3(i + vec3(1, 1, 0));
    float n001 = hash3(i + vec3(0, 0, 1));
    float n101 = hash3(i + vec3(1, 0, 1));
    float n011 = hash3(i + vec3(0, 1, 1));
    float n111 = hash3(i + vec3(1, 1, 1));
    return mix(mix(mix(n000, n100, f.x), mix(n010, n110, f.x), f.y),
               mix(mix(n001, n101, f.x), mix(n011, n111, f.x), f.y), f.z);
}

float fbm3(vec3 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 4; i++) {
        v += a * vnoise3(p);
        p = p * 2.07 + vec3(11.3, 5.7, 3.1);
        a *= 0.5;
    }
    return v;
}

void main() {
    float t = GameTime * 1200.0;
    vec3 p = localPos;

    // plasma que sobe e gira: dois campos de ruido em direcoes opostas
    float n1 = fbm3(p * 2.4 + vec3(0.0, -t * 0.9, 0.0));
    float n2 = fbm3(p * 4.1 + vec3(t * 0.5, t * 0.3, -t * 0.6));
    float plasma = smoothstep(0.30, 0.85, n1 * 0.65 + n2 * 0.55);

    // veios de energia: linhas finas onde o ruido cruza um valor
    float vein = smoothstep(0.045, 0.0, abs(n1 - 0.52)) * 0.9;

    // borda brilhante: o brilho sobe onde a superficie e vista de raspao
    vec3 dx = dFdx(viewPos);
    vec3 dy = dFdy(viewPos);
    vec3 nrm = normalize(cross(dx, dy));
    float facing = abs(dot(nrm, normalize(-viewPos)));
    float rim = pow(1.0 - clamp(facing, 0.0, 1.0), 2.2);

    float pulse = 0.85 + 0.15 * sin(t * 5.0);
    float energy = (plasma * 0.8 + vein + rim * 0.9) * pulse;

    vec3 tint = vertexColor.rgb;
    vec3 hot = mix(tint, vec3(1.0), clamp(energy * 0.6, 0.0, 1.0));
    vec3 col = mix(tint * 0.35, hot, clamp(energy, 0.0, 1.0)) * (0.7 + energy * 0.9);
    col = col / (1.0 + col * 0.5);
    col *= 1.3;

    float alpha = clamp(vertexColor.a * (0.35 + energy * 0.9), 0.0, 1.0);

    float fog = clamp((vDist - FogStart) / max(FogEnd - FogStart, 0.001), 0.0, 1.0);
    alpha *= 1.0 - fog;

    if (alpha < 0.003) discard;
    fragColor = vec4(col, alpha) * ColorModulator;
}
