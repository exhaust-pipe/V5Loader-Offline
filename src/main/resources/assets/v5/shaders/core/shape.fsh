#version 330
#extension GL_ARB_separate_shader_objects : require

#ifdef V5_IMAGE
uniform sampler2D Sampler0;
#endif

layout(location = 0) in vec4 tint;
layout(location = 1) in vec2 localPos;
layout(location = 2) in vec2 halfSize;
layout(location = 3) in vec4 radii;
layout(location = 4) in float edge;

layout(location = 0) out vec4 fragColor;

void main() {
    vec2 corners = localPos.y < 0.0 ? radii.xy : radii.wz;
    float radius = localPos.x < 0.0 ? corners.x : corners.y;
    vec2 q = abs(localPos) - halfSize + radius;
    float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
    float feather = max(fwidth(d), 0.0001);
    vec4 color = tint;
#ifdef V5_IMAGE
    color *= texture(Sampler0, clamp(0.5 + 0.5 * localPos / halfSize, 0.0, 1.0));
#elif defined(V5_CHECKER)
    vec2 tile = floor((localPos + halfSize) / edge);
    color.rgb *= (64.0 + 51.0 * mod(tile.x + tile.y, 2.0)) / 255.0;
#elif defined(V5_HUE)
    float h = 0.5 + 0.5 * localPos.x / halfSize.x;
    color.rgb *= clamp(abs(mod(h * 6.0 + vec3(0.0, 4.0, 2.0), 6.0) - 3.0) - 1.0, 0.0, 1.0);
#else
    // A positive width is a stroke. A negative width feathers the fill for a shadow.
    if (edge > 0.0) d = abs(d) - 0.5 * edge;
    feather = max(feather, -edge);
#endif
    color.a *= clamp(0.5 - d / feather, 0.0, 1.0);
    if (color.a <= 0.0) discard;
    fragColor = color;
}
