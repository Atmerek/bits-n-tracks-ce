void flw_instanceVertex(in FlwInstance instance) {
    float elapsed = clamp(float(int(flw_ticks) - instance.stamp) + flw_partialTick - instance.timing.x, 0.0, instance.timing.y);
    float place = instance.along.x + instance.along.y * elapsed;
    float spread = instance.spread;
    float ahead = 2.0 * flw_vertexPos.z - 1.0;
    float t = spread == 0.0 ? flw_vertexPos.z : clamp(place + max(spread, 0.0) * ahead, 0.0, 1.0);
    bool shown = spread > 0.0 ? place + spread > 0.0 && place - spread < 1.0 : place > 0.0 && place <= 1.0;
    vec3 start = instance.originFrom + flw_vertexPos.x * instance.acrossFrom + flw_vertexPos.y * instance.upFrom;
    vec3 end = instance.originTo + flw_vertexPos.x * instance.acrossTo + flw_vertexPos.y * instance.upTo;
    vec3 across = mix(instance.acrossFrom, instance.acrossTo, t);
    vec3 up = mix(instance.upFrom, instance.upTo, t);
    vec3 run = end - start;
    vec3 position = mix(start, end, t) + instance.drift * elapsed;
    if (spread < 0.0) {
        vec3 tangent = cross(across, up);
        float reach = length(tangent);
        tangent = reach > 1.0e-9 ? tangent / reach : normalize(run);
        run = dot(tangent, instance.originTo - instance.originFrom) < 0.0 ? -tangent : tangent;
        position -= spread * ahead * run;
    }
    vec3 normal = flw_vertexNormal.x * cross(up, run) + flw_vertexNormal.y * cross(run, across) + flw_vertexNormal.z * cross(across, up);
    float size = length(normal);
    flw_vertexNormal = size > 1.0e-6 ? normal / size : vec3(0.0, 1.0, 0.0);
    flw_vertexPos = vec4(shown ? position : instance.originFrom, 1.0);
    flw_vertexTexCoord.y = mix(instance.textureV.x, instance.textureV.y, flw_vertexTexCoord.y) + instance.timing.z * elapsed;
    flw_vertexLight = max(mix(vec2(instance.lightFrom), vec2(instance.lightTo), t) / 256.0, flw_vertexLight);
}
