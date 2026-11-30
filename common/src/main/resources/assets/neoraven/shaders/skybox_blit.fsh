#version 410 core

layout(location = 0) in vec2 f_TexCoord;
layout(location = 0) out vec4 fragColor;

uniform sampler2D Sampler0;

void main() {
    fragColor = texture(Sampler0, f_TexCoord);
}
