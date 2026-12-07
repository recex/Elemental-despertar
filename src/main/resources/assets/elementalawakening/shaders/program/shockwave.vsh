#version 150

// Vertex proprio do pos-processamento (nao depende de nenhum arquivo do jogo vanilla).
// Desenha um retangulo cobrindo a tela; ProjMat e a matriz ortografica que o PostPass fornece.

in vec4 Position;

uniform mat4 ProjMat;
uniform vec2 OutSize;

out vec2 texCoord;

void main() {
    vec4 outPos = ProjMat * vec4(Position.xy, 0.0, 1.0);
    gl_Position = vec4(outPos.xy, 0.2, 1.0);
    texCoord = Position.xy / OutSize;
}
