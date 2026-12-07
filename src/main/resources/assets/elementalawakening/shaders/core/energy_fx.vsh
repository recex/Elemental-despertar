#version 150

in vec3 Position;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec4 vertexColor;
out vec3 localPos;     // posicao no espaco do modelo: o padrao de energia nasce daqui (sem UV)
out vec3 viewPos;
out float vDist;

void main() {
    vec4 vp = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * vp;
    vertexColor = Color;
    localPos = Position;
    viewPos = vp.xyz;
    vDist = length(vp.xyz);
}
