#version 330
#extension GL_ARB_separate_shader_objects : require

#if defined(PER_FACE_LIGHTING) || !defined(NO_CARDINAL_LIGHTING)
#include <minecraft:light.glsl>
#endif
#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>
#include <minecraft:sample_lightmap.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in ivec2 UV1;
layout(location = 4) in ivec2 UV2;
layout(location = 5) in vec3 Normal;
layout(location = 6) in vec2 UV3;

uniform sampler2D EpicSkinning;
#if !defined(NO_OVERLAY) && !defined(OIT_ALPHA_ONLY)
uniform sampler2D Sampler1;
#endif
#if !defined(EMISSIVE) && !defined(OIT_ALPHA_ONLY)
uniform sampler2D Sampler2;
#endif

layout(location = 0) out float sphericalVertexDistance;
layout(location = 1) out float cylindricalVertexDistance;
#ifdef PER_FACE_LIGHTING
layout(location = 2) out vec4 vertexPerFaceColorBack;
layout(location = 3) out vec4 vertexPerFaceColorFront;
#else
layout(location = 2) out vec4 vertexColor;
#endif
#ifndef EMISSIVE
layout(location = 4) out vec4 lightMapColor;
#endif
#ifndef NO_OVERLAY
layout(location = 5) out vec4 overlayColor;
#endif
layout(location = 6) out vec2 texCoord0;
#ifdef GLINT
layout(location = 7) out vec2 texCoordGlint;
#endif

vec4 skinRow(ivec2 entry, int row) {
    return texelFetch(EpicSkinning, entry + ivec2(row, 0), 0);
}

void main() {
    int index = int(UV3.x);
    int stride = textureSize(EpicSkinning, 0).x / 6;
    ivec2 skin = ivec2(6 * (index % stride), index / stride);
    vec4 position = vec4(Position, 1.0);
    vec3 transformed = vec3(dot(skinRow(skin, 0), position),
        dot(skinRow(skin, 1), position), dot(skinRow(skin, 2), position));

    gl_Position = ProjMat * ModelViewMat * vec4(transformed, 1.0);
    sphericalVertexDistance = fog_spherical_distance(transformed);
    cylindricalVertexDistance = fog_cylindrical_distance(transformed);

#if defined(PER_FACE_LIGHTING) || !defined(NO_CARDINAL_LIGHTING)
    vec4 firstNormalRow = skinRow(skin, 3);
    vec3 normal = vec3(dot(firstNormalRow.xyz, Normal),
        dot(skinRow(skin, 4).xyz, Normal), dot(skinRow(skin, 5).xyz, Normal));
    if (firstNormalRow.w > 0.5 && dot(normal, normal) > 0.0) {
        normal = normalize(normal);
    }
    // Match the packed, signed normals in Minecraft's standard entity format.
    normal = trunc(clamp(normal, -1.0, 1.0) * 127.0) / 127.0;
#endif
#ifdef PER_FACE_LIGHTING
    vec2 light = minecraft_compute_light(Light0_Direction, Light1_Direction, normal);
    vertexPerFaceColorBack = minecraft_mix_light_separate(-light, Color);
    vertexPerFaceColorFront = minecraft_mix_light_separate(light, Color);
#elif defined(NO_CARDINAL_LIGHTING)
    vertexColor = Color;
#else
    vertexColor = minecraft_mix_light(Light0_Direction, Light1_Direction, normal, Color);
#endif

#if !defined(EMISSIVE) && !defined(OIT_ALPHA_ONLY)
    lightMapColor = sample_lightmap(Sampler2, UV2);
#endif
#if !defined(NO_OVERLAY) && !defined(OIT_ALPHA_ONLY)
    overlayColor = texelFetch(Sampler1, UV1, 0);
#endif

    texCoord0 = UV0;
#ifdef APPLY_TEXTURE_MATRIX
    texCoord0 = (TextureMat * vec4(UV0, 0.0, 1.0)).xy;
#endif
#ifdef GLINT
    texCoordGlint = (TextureMat * vec4(UV0, 0.0, 1.0)).xy;
#endif
}
