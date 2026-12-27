#version 330

uniform sampler2D DiffuseSampler;

in vec2 texCoord;
out vec4 fragColor;

layout(std140) uniform MotionBlurConfig {
    vec2 Velocity;
    float Samples;
    float Jitter;
};

float veyraNoise(vec2 p) {
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715))));
}

void main() {
    int count = clamp(int(Samples), 2, 24);
    if (dot(Velocity, Velocity) < 1e-9) {
        fragColor = vec4(textureLod(DiffuseSampler, texCoord, 0.0).rgb, 1.0);
        return;
    }

    float jitter = (veyraNoise(gl_FragCoord.xy) - 0.5) * Jitter;
    vec3 accumulated = vec3(0.0);
    float totalWeight = 0.0;

    for (int i = 0; i < count; i++) {
        float t = (float(i) + 0.5 + jitter) / float(count) - 0.5;
        float weight = 1.0 - abs(t) * 2.0;
        vec2 sampleUv = clamp(texCoord + Velocity * t, vec2(0.001), vec2(0.999));
        accumulated += textureLod(DiffuseSampler, sampleUv, 0.0).rgb * weight;
        totalWeight += weight;
    }

    vec3 color = totalWeight > 0.0
        ? accumulated / totalWeight
        : textureLod(DiffuseSampler, texCoord, 0.0).rgb;
    fragColor = vec4(color, 1.0);
}
