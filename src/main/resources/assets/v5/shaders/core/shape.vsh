#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in ivec2 UV1;
layout(location = 4) in ivec2 UV2;
layout(location = 5) in float LineWidth;

layout(location = 0) out vec4 tint;
layout(location = 1) out vec2 localPos;
layout(location = 2) out vec2 halfSize;
layout(location = 3) out vec4 radii;
layout(location = 4) out float edge;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    tint = Color * ColorModulator;
    localPos = UV0;
    halfSize = abs(UV0) - 1.0;
#ifndef V5_CHECKER
    halfSize -= 0.5 * abs(LineWidth);
#endif
    radii = vec4(UV1, UV2) / 16.0;
    edge = LineWidth;
}
