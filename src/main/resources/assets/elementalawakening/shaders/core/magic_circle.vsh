#version 150

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;     // overlay (nao usado: o formato de entidade exige declarar todos os atributos)
in ivec2 UV2;     // lightmap (nao usado: o circulo e emissivo)
in vec3 Normal;   // nao usado

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec4 vertexColor;
out vec2 uv;
out float vDist;

void main() {
    vec4 viewPos = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * viewPos;
    vertexColor = Color;
    uv = UV0;
    vDist = length(viewPos.xyz);
}
