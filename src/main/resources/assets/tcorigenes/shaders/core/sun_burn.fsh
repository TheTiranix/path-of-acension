#version 150

uniform sampler2D Sampler0; // la imagen
uniform vec4 Burn;  // cuanto se quemo, cuanto encandila, segundos, ancho sobre alto
uniform float Lids; // 1: ojos cerrados
uniform vec4 Spot0; // x, y desde el centro en alturas de pantalla; cuanto; hace cuantos segundos
uniform vec4 Spot1;
uniform vec4 Spot2;
uniform vec4 Spot3;
uniform vec4 Spot4;
uniform vec4 Spot5;

in vec2 uv;

out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}

/** No pow: con un negativo la placa devuelve basura y queda todo negro. */
float sq(float v) {
    return v * v;
}

vec3 look(vec2 p) {
    return texture(Sampler0, clamp(p, 0.001, 0.999)).rgb;
}

void main() {
    vec4 spots[6] = vec4[6](Spot0, Spot1, Spot2, Spot3, Spot4, Spot5);
    float burn = Burn.x, glare = Burn.y, time = Burn.z;
    vec2 wide = vec2(Burn.w, 1.0), p = (uv - 0.5) * wide;
    float dark = 0.0, ring = 0.0, halo = 0.0, age = 0.0, most = 0.0;
    vec2 pull = vec2(0.0), sun = vec2(0.0);
    for (int i = 0; i < 6; i++) {
        float s = spots[i].z;
        if (s <= 0.002) {
            continue;
        }
        vec2 at = spots[i].xy, off = p - at;
        float d = max(length(off), 0.0001);
        vec2 n = off / d;
        float r = (0.080 + 0.095 * s) * (1.0 + 0.34 * (noise(vec2(n.x * 1.5 + 9.0 + at.x * 30.0, n.y * 1.5 + time * 0.35 + at.y * 9.0)) - 0.5) + 0.16 * (noise(vec2(n.x * 4.0 + 30.0, n.y * 4.0 + time * 0.8)) - 0.5));
        // las hebras que salen del borde, como las de un iris
        float fiber = noise(vec2(n.x * 13.0 + at.x * 50.0, n.y * 13.0 + d * 9.0)) * noise(vec2(n.x * 27.0, n.y * 27.0 + 7.0 - d * 14.0)) * 2.2, q = d / r;
        dark = max(dark, sqrt(s) * (1.0 - smoothstep(0.55, 1.04 + 0.42 * fiber, q)));
        ring = max(ring, s * (exp(-sq((q - 1.02) / 0.13)) * (0.35 + 0.9 * fiber) + 0.9 * fiber * exp(-max(q - 1.0, 0.0) * 2.6) * smoothstep(0.85, 1.05, q)));
        float near = s * exp(-q * q * 0.16);
        if (near >= halo) {
            halo = near;
            age = spots[i].w;
        }
        pull += n * s * exp(-sq((q - 1.1) / 0.5)) * 0.018;
        if (s / (1.0 + spots[i].w) > most) { // el que se esta quemando ahora
            most = s / (1.0 + spots[i].w);
            sun = at;
        }
    }
    // lo que se sigue viendo: corrido cerca de la quemadura, lloroso, borroso y lavado
    vec2 c = uv - pull / wide + 0.0022 * burn * vec2(sin(uv.y * 23.0 + time * 1.9) * sin(uv.x * 9.0 - time), sin(uv.x * 17.0 - time * 1.6));
    float blur = 0.0048 * burn + 0.010 * halo * burn;
    vec3 color = vec3(0.0);
    for (int k = 0; k < 9; k++) {
        float a = float(k) * 2.4;
        color += look(c + vec2(cos(a), sin(a)) / wide * sqrt(float(k) / 8.0) * blur);
    }
    color /= 9.0;
    float split = (0.0030 * burn + 0.006 * halo * burn) / Burn.w;
    color.r = mix(color.r, look(c + vec2(split, 0.0)).r, 0.6);
    color.b = mix(color.b, look(c - vec2(split, 0.0)).b, 0.6);
    float light = dot(color, vec3(0.30, 0.59, 0.11));
    color = mix(color, light * vec3(1.02, 0.98, 0.90), 0.45 * burn);
    color += max(light - 0.55, 0.0) * vec3(1.0, 0.93, 0.78) * 0.5 * burn; // la luz fuerte duele

    // la quemadura: primero brilla, despues pasa por verde y violeta, y queda casi negra
    float f1 = smoothstep(0.6, 2.0, age), f2 = smoothstep(3.0, 6.0, age), f3 = smoothstep(9.0, 15.0, age);
    vec3 tint = mix(mix(mix(vec3(1.0, 0.93, 0.62), vec3(0.30, 0.62, 0.36), f1), vec3(0.42, 0.13, 0.40), f2), vec3(0.10, 0.07, 0.16), f3);
    float grit = noise(vec2(p.x * 70.0 + time * 3.0, p.y * 70.0 - time * 2.0)) * noise(vec2(p.x * 31.0 - time, p.y * 31.0 + time * 1.7));
    vec3 core = tint * (0.10 + 0.30 * (1.0 - light)) * (1.0 - 0.45 * dark) + tint * max(grit - 0.38, 0.0) * 0.9;
    color = mix(color, mix(vec3(1.0, 0.97, 0.86), core, f1), min(dark * 1.02, 0.985));
    // el borde: una brasa que se apaga
    float ember = 1.0 - smoothstep(5.0, 14.0, age), tremble = 0.80 + 0.20 * sin(time * 6.0 + p.x * 40.0) * sin(time * 4.3 + p.y * 37.0);
    color += ring * tremble * mix(vec3(0.50, 0.34, 0.62), vec3(1.0, 0.46, 0.10), ember) * (0.22 + 0.62 * ember) * (0.2 + 0.8 * f1) + halo * tint * 0.10;

    // la pupila se cierra: oscurece desde afuera
    color *= 1.0 - smoothstep(0.34, 0.80, length(p * vec2(0.86, 1.0))) * (0.62 * burn + 0.35 * glare);
    if (glare > 0.003) {
        vec2 off = p - sun;
        float d = max(length(off), 0.0001);
        vec2 n = off / d;
        float rays = 0.35 + 1.5 * noise(vec2(n.x * 5.0 + 3.0, n.y * 5.0 + time * 0.6)) * noise(vec2(n.x * 12.0, n.y * 12.0 + time * 0.9 + 5.0));
        color = mix(color, vec3(1.0, 0.97, 0.86), clamp(glare * 1.25 * exp(-d * (3.4 - 3.0 * glare)) * (0.62 + 0.62 * rays * exp(-d * 0.8)), 0.0, 1.0));
    }
    float lid = 0.5 - Lids * 0.62, open = abs(p.y) + 0.10 * sq(p.x / Burn.w * 2.0) * Lids;
    color *= Lids > 0.002 ? 1.0 - smoothstep(lid - 0.03, lid + 0.05, open) : 1.0;
    fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
