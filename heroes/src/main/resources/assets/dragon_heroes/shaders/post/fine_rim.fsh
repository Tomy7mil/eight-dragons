#version 330
#extension GL_ARB_separate_shader_objects : require

// A fine line around whoever glows, outside of the body and never over it: one pixel on a common screen, a little more on a larger one.

uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

void main() {
    fragColor = vec4(0.0);
    if (texture(InSampler, texCoord).a > 0.0) return;
    vec2 oneTexel = 1.0 / InSize;
    float width = clamp(InSize.y / 1080.0, 1.0, 3.0);
    int reach = int(ceil(width));
    float nearest = 100.0;
    for (int x = -reach; x <= reach; x++) {
        for (int y = -reach; y <= reach; y++) {
            float far = length(vec2(float(x), float(y)));
            if (far >= nearest) continue;
            vec4 there = texture(InSampler, texCoord + oneTexel * vec2(float(x), float(y)));
            if (there.a > 0.0) {
                nearest = far;
                fragColor.rgb = there.rgb;
            }
        }
    }
    fragColor.a = clamp(width + 1.0 - nearest, 0.0, 1.0) * 0.85;
}
