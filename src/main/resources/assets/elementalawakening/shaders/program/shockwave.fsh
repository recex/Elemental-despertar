#version 150

// Onda de choque em tela cheia: um anel que se expande distorce a imagem (refracao),
// separa as cores (aberracao cromatica), clareia a frente da onda e escurece as bordas (vinheta).

uniform sampler2D DiffuseSampler;

uniform vec2 OutSize;
uniform float Progress;   // 0 -> 1 durante o efeito
uniform vec2 Center;      // centro da onda na tela (0..1)
uniform float Strength;   // 0 = desligado, 1 = forte
uniform vec3 Tint;        // cor do elemento

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec2 uv = texCoord;
    float aspect = OutSize.x / max(OutSize.y, 1.0);

    vec2 d = uv - Center;
    d.x *= aspect;
    float dist = length(d);

    // raio da frente da onda: cresce rapido e desacelera
    float radius = 1.35 * (1.0 - pow(1.0 - clamp(Progress, 0.0, 1.0), 2.2));
    float width = 0.10 + 0.12 * Progress;
    // entra rapido (nao existe com Progress=0) e so some perto do fim: a onda fica visivel por quase todo o trajeto
    float fadeIn = smoothstep(0.0, 0.06, Progress);
    float fadeOut = 1.0 - smoothstep(0.55, 1.0, Progress);
    float fade = fadeIn * fadeOut * Strength;

    // perfil da onda: pico na frente, decai atras
    float x = (dist - radius) / width;
    float ring = exp(-x * x * 2.0);
    float wake = smoothstep(0.0, -1.2, x) * 0.35 * exp(x * 0.8);   // rastro suave atras da frente

    vec2 dir = dist > 1e-4 ? d / dist : vec2(0.0);
    dir.x /= aspect;
    float push = (ring + wake) * 0.045 * fade;

    // aberracao cromatica proporcional a forca local
    float ca = push * 0.55;
    float r = texture(DiffuseSampler, uv - dir * (push + ca)).r;
    float g = texture(DiffuseSampler, uv - dir * push).g;
    float b = texture(DiffuseSampler, uv - dir * (push - ca)).b;
    vec3 col = vec3(r, g, b);

    // clarao na frente da onda, na cor do elemento
    col += Tint * ring * 0.22 * fade;
    col = mix(col, col * 1.15 + Tint * 0.03, ring * fade);

    // vinheta que respira junto com o efeito
    float v = smoothstep(1.25, 0.35, length((uv - 0.5) * vec2(aspect, 1.0)));
    col *= mix(1.0, 0.72 + 0.28 * v, fade * 0.8);

    fragColor = vec4(col, 1.0);
}
