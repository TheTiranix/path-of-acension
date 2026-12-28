#version 150

uniform sampler2D Sampler0; // la imagen
uniform sampler2D Sampler1; // la profundidad
uniform vec4 Heat; // cuanto calor, cuanto rayo, segundos, ancho sobre alto
uniform vec2 Sun;  // donde cae el sol en la pantalla
uniform vec2 Depth; // los dos numeros de la proyeccion que devuelven la distancia

in vec2 uv;

out vec4 fragColor;

float away(vec2 p) {
    return Depth.y / (texture(Sampler1, p).r * 2.0 - 1.0 + Depth.x);
}

bool sky(vec2 p) {
    return texture(Sampler1, p).r > 0.99999;
}

void main() {
    float dist = sky(uv) ? 120.0 : away(uv);
    float hot = Heat.x * (0.45 * smoothstep(9.0, 45.0, dist) + 1.75 * smoothstep(35.0, 230.0, dist)); // a lo lejos, el doble que antes, y ahi se queda
    vec3 color;
    if (hot > 0.002) {
        float t = Heat.z;
        // el aire caliente sube: ondas acostadas que van para arriba
        vec2 shift = vec2(sin(uv.y * 210.0 - t * 5.0 + sin(uv.x * 31.0 + t * 1.1) * 2.0) + 0.6 * sin(uv.y * 97.0 - t * 3.3 + uv.x * 40.0), 0.5 * sin(uv.x * 83.0 + uv.y * 60.0 - t * 4.1)) * 0.0011 * hot;
        float r = 0.0017 * hot;
        vec2 taps[5] = vec2[](vec2(0.0), vec2(r, r * 0.6), vec2(-r, r * 0.6), vec2(r * 0.6, -r), vec2(-r * 0.6, -r));
        vec3 sum = vec3(0.0);
        float count = 0.0;
        for (int i = 0; i < 5; i++) {
            vec2 p = clamp(uv + shift + taps[i] * vec2(1.0, Heat.w), 0.001, 0.999);
            if (sky(p) || away(p) > dist * 0.5) { // que no se corra encima lo que esta cerca
                sum += texture(Sampler0, p).rgb;
                count += 1.0;
            }
        }
        color = count > 0.0 ? sum / count : texture(Sampler0, uv).rgb;
    } else {
        color = texture(Sampler0, uv).rgb;
    }
    if (Heat.y > 0.01) {
        vec2 to = Sun - uv, stretch = vec2(Heat.w, 1.0);
        float off = length(to * stretch);
        float reach = exp(-off * 2.1);
        if (reach > 0.02) {
            float seen = 0.0, noise = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453);
            for (int i = 0; i < 18; i++) { // cuanto del camino hasta el sol esta despejado
                vec2 p = uv + to * (float(i) + noise) / 18.0;
                if (p.x < 0.0 || p.y < 0.0 || p.x > 1.0 || p.y > 1.0 || sky(p)) {
                    seen += 1.0 / 18.0;
                }
            }
            float a = atan(to.y, to.x * Heat.w);
            float beams = 0.5 + 0.5 * sin(a * 9.0 + Heat.z * 0.10) * sin(a * 23.0 - Heat.z * 0.07) + 0.25 * sin(a * 41.0 + Heat.z * 0.05);
            color += vec3(1.0, 0.80, 0.50) * Heat.y * reach * seen * seen * (0.10 + 0.34 * max(beams, 0.0)) * smoothstep(0.0, 0.22, off);
        }
    }
    fragColor = vec4(color, 1.0);
}
