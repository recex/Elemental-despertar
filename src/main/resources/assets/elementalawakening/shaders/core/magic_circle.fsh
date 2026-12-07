#version 150

// Circulo magico procedural: aneis de energia que fluem, raios girando, runas e plasma.
// Tudo e calculado na GPU a partir do UV (0..1) e do tempo; a textura do circulo e usada como
// "molde" (as runas desenhadas) e o shader soma energia por cima.

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float GameTime;       // 0..1, volta a cada 20 min de jogo
uniform float FogStart;
uniform float FogEnd;

in vec4 vertexColor;
in vec2 uv;
in float vDist;

out vec4 fragColor;

const float TAU = 6.28318530718;

float hash(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float vnoise2(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash(i);
    float b = hash(i + vec2(1.0, 0.0));
    float c = hash(i + vec2(0.0, 1.0));
    float d = hash(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

float fbm(vec2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 5; i++) {
        v += a * vnoise2(p);
        p = p * 2.03 + vec2(17.1, 9.2);
        a *= 0.5;
    }
    return v;
}

// As texturas dos circulos tem alfa 255 em todos os pixels: o desenho esta no RGB (claro sobre preto,
// feito para blend aditivo). Por isso a mascara das runas e a LUMINANCIA, nao o canal alfa.
float runeMask(vec2 coord) {
    vec3 c = texture(Sampler0, coord).rgb;
    return clamp(dot(c, vec3(0.299, 0.587, 0.114)) * 2.2, 0.0, 1.0);
}

void main() {
    float t = GameTime * 1200.0;               // segundos "reais" aproximados
    vec2 p = uv * 2.0 - 1.0;                   // -1..1, centro em 0
    float r = length(p);
    float ang = atan(p.y, p.x);

    float baseMask = runeMask(uv);             // runas/aneis desenhados no PNG
    vec3 tint = vertexColor.rgb;

    // distorcao suave: o plasma "respira" e empurra as coordenadas
    vec2 warp = vec2(fbm(p * 3.0 + t * 0.35), fbm(p * 3.0 - t * 0.28 + 7.0)) - 0.5;
    float rw = length(p + warp * 0.045);

    // ---- estrutura: o que importa e o CONTRASTE. Entre os aneis o fundo fica quase apagado.
    // aneis concentricos finos que fluem para fora
    float flow = rw * 9.0 - t * 1.4;
    float rings = pow(0.5 + 0.5 * sin(flow * TAU * 0.5), 14.0);          // pico fino, vao escuro
    float ringMask = smoothstep(0.96, 0.84, rw) * smoothstep(0.10, 0.22, rw);

    // raios radiais girando, estreitos
    float spokes = pow(0.5 + 0.5 * cos(ang * 12.0 + t * 1.1 + rw * 4.0), 24.0);
    spokes *= smoothstep(0.90, 0.35, rw) * smoothstep(0.12, 0.34, rw);

    // plasma so em manchas esparsas (nao cobre tudo)
    float plasma = fbm(p * 4.5 + vec2(t * 0.45, -t * 0.35));
    plasma = smoothstep(0.62, 0.95, plasma) * ringMask;

    // aro externo e aro interno: linhas finas e nitidas
    float pulse = 0.8 + 0.2 * sin(t * 3.6);
    float rim = smoothstep(0.035, 0.0, abs(rw - 0.93)) * pulse;
    float rimInner = smoothstep(0.022, 0.0, abs(rw - 0.60 - 0.015 * sin(t * 2.0))) * 0.8;

    // centro quente, pequeno
    float core = smoothstep(0.22, 0.0, r) * (0.6 + 0.4 * pulse);

    float energy = rings * ringMask * 0.50 + spokes * 0.55 + plasma * 0.55 + rim * 1.1 + rimInner + core * 0.9;

    // as runas do PNG ganham brilho extra e um pulso viajando pelo angulo
    float runeGlow = baseMask * (0.9 + 1.4 * pow(0.5 + 0.5 * sin(ang * 3.0 - t * 2.4), 3.0));

    // aberracao cromatica: cada canal amostra um raio ligeiramente diferente
    float ca = 0.010 * smoothstep(0.3, 1.0, r);
    vec3 runes = vec3(
        runeMask(uv + normalize(p + 1e-4) * ca),
        baseMask,
        runeMask(uv - normalize(p + 1e-4) * ca));

    vec3 glow = tint * energy;
    vec3 hot = mix(tint, vec3(1.0), clamp(energy * 0.45, 0.0, 1.0));    // picos vao ao branco
    vec3 col = glow * 0.75 + hot * runes * runeGlow * 1.2;
    col += vec3(1.0) * pow(core, 3.0) * 0.5;

    // curva de tom (Reinhard): impede estourar em 255 sem perder os picos
    col = col / (1.0 + col * 0.55);
    col *= 1.35;

    float alpha = clamp(energy * 0.9 + baseMask * 1.1, 0.0, 1.0) * vertexColor.a;
    alpha *= smoothstep(1.0, 0.94, r);                                 // recorta o quad em circulo

    // neblina do jogo (mesma formula do vanilla)
    float fog = clamp((vDist - FogStart) / max(FogEnd - FogStart, 0.001), 0.0, 1.0);
    alpha *= 1.0 - fog;

    if (alpha < 0.003) discard;
    fragColor = vec4(col, alpha) * ColorModulator;
}
