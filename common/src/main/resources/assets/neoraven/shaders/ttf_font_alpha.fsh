#version 410 core

layout(location = 0) in vec4 v_Color;
layout(location = 1) in vec2 v_TexCoord;

uniform sampler2D Sampler0;

layout(location = 0) out vec4 f_Color;

void main() {
    float coverage = texture(Sampler0, v_TexCoord).a;
    f_Color = vec4(v_Color.rgb, v_Color.a * coverage);
    if (f_Color.a < 0.004) {
        discard;
    }
}
