#version 150

in vec2 fragCoord;
in vec2 pixelCoord;
in vec2 texCoord;
in vec2 rectSize;
in vec4 cornerRadii;
in float guiScale;
in float blurRadius;
in vec2 texelSize;
in vec4 tintColor;
in vec2 resolution;

out vec4 fragColor;

uniform sampler2D Sampler0;

const float PI2 = 6.28318530718;
const float STEP = PI2 / 16.0;

float cornerRadiusAt(vec2 p, vec4 r) {
    if (p.x >= 0.0) {
        return (p.y >= 0.0) ? r.z : r.y;
    }
    return (p.y >= 0.0) ? r.w : r.x;
}

float roundedBoxSDF(vec2 p, vec2 b, vec4 r) {
    float cr = cornerRadiusAt(p, r);
    vec2 q = abs(p) - b + vec2(cr);
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - cr;
}

float sdfAlpha(vec2 p, vec2 halfSize, vec4 radii) {
    float dist = roundedBoxSDF(p, halfSize, radii);
    float aa = max(fwidth(dist), 1.0 / guiScale);
    return 1.0 - smoothstep(-aa, aa, dist);
}

void main() {
    vec2 halfSize = rectSize * 0.5;
    vec2 center = pixelCoord - halfSize;

    float maxRadius = min(halfSize.x, halfSize.y);
    vec4 radii = clamp(cornerRadii, vec4(0.0), vec4(maxRadius));

    vec4 r = vec4(radii.x, radii.y, radii.z, radii.w);

    vec2 dx = dFdx(center) * 0.25;
    vec2 dy = dFdy(center) * 0.25;

    float alpha = 0.0;
    alpha += sdfAlpha(center + dx + dy, halfSize, r);
    alpha += sdfAlpha(center - dx + dy, halfSize, r);
    alpha += sdfAlpha(center + dx - dy, halfSize, r);
    alpha += sdfAlpha(center - dx - dy, halfSize, r);
    alpha *= 0.25;

    if (alpha < 0.01) {
        discard;
    }

    vec2 multiplier = blurRadius / resolution;

    vec3 average = texture(Sampler0, texCoord).rgb;
    for (float d = 0.0; d < PI2; d += STEP) {
        for (float i = 0.2; i <= 1.0; i += 0.2) {
            average += texture(Sampler0, texCoord + vec2(cos(d), sin(d)) * multiplier * i).rgb;
        }
    }
    average /= 80.0;

    vec3 finalColor = mix(average, tintColor.rgb, tintColor.a);

    fragColor = vec4(finalColor, alpha);
}
