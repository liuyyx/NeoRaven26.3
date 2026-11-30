#version 410 core

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;

layout(location = 0) out vec2 f_TexCoord;

void main() {
    f_TexCoord = UV0;
    gl_Position = vec4(Position.xy, Position.z, 1.0);
}
