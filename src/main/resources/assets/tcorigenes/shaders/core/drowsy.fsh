#version 150

uniform sampler2D Sampler0; // la imagen
uniform vec4 Drowsy; // cuanto se ve mal, cuanto cerro los ojos, segundos, ancho sobre alto

in vec2 uv;

out vec4 fragColor;

vec3 look(vec2 p) {
    return texture(Sampler0, clamp(p, 0.001, 0.999)).rgb;
}

/** Los ojos no terminan de enfocar: un poco mas borroso hacia los bordes, y va y viene. */
vec3 soft(vec2 p, float radius) {
    vec3 color = vec3(0.0);
    for (int k = 0; k < 9; k++) {
        float a = float(k) * 2.4;
        color += look(p + vec2(cos(a) / Drowsy.w, sin(a)) * sqrt(float(k) / 8.0) * radius);
    }
    return color / 9.0;
}

void main() {
    float bad = Drowsy.x, lids = Drowsy.y, time = Drowsy.z;
    vec2 p = (uv - 0.5) * vec2(Drowsy.w, 1.0);
    float edge = smoothstep(0.10, 0.85, length(p)), drift = 0.5 + 0.5 * sin(time * 0.55) * sin(time * 0.23 + 1.0);
    vec2 c = uv + bad * 0.0030 * vec2(sin(uv.y * 7.0 + time * 0.8), sin(uv.x * 6.0 - time * 0.6));
    float radius = bad * (0.0016 + 0.0070 * edge) * (0.45 + 0.9 * drift);
    vec2 apart = vec2(bad * bad * 0.011 * drift / Drowsy.w, 0.0); // vista doble
    vec3 color = mix(soft(c - apart, radius), soft(c + apart, radius), 0.42);
    float light = dot(color, vec3(0.30, 0.59, 0.11));
    color = mix(color, vec3(light), 0.38 * bad) * (1.0 - 0.50 * bad * edge);
    // los parpados: el de arriba baja mas que el de abajo
    float bow = 0.16 * p.x * p.x / (Drowsy.w * Drowsy.w) * 4.0 * lids;
    float top = 0.5 - lids * 0.72 - bow, bottom = 0.5 - lids * 0.46 - bow;
    if (lids > 0.002) {
        color *= (1.0 - smoothstep(top - 0.05, top + 0.05, p.y)) * (1.0 - smoothstep(bottom - 0.05, bottom + 0.05, -p.y));
    }
    fragColor = vec4(color, 1.0);
}
