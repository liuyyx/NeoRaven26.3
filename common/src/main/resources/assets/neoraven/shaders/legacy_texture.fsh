#version 410 core

layout(location = 0) in vec4 f_Color;
layout(location = 1) in vec2 f_TexCoord;
layout(location = 0) out vec4 fragColor;

uniform sampler2D Sampler0;

void main() {
    vec4 color = texture(Sampler0, f_TexCoord) * f_Color;
    if (color.a < 0.0039) {
        discard;
    }
    fragColor = color;
}
