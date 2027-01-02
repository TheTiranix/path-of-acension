#version 150

uniform sampler2D Sampler0; // la imagen
uniform vec4 Mad; // cuanto, segundos, ancho sobre alto

in vec2 uv;

out vec4 fragColor;

vec3 look(vec2 p) {
    return texture(Sampler0, clamp(p, 0.001, 0.999)).rgb;
}

void main() {
    float bad = Mad.x, time = Mad.y;
    vec2 p = (uv - 0.5) * vec2(Mad.z, 1.0);
    float far = length(p), beat = pow(0.5 + 0.5 * sin(time * 2.6), 6.0);
    // el mundo gira sobre si mismo, respira y se ondula
    float turn = bad * 0.16 * sin(time * 0.37) * smoothstep(0.05, 0.9, far);
    p = mat2(cos(turn), -sin(turn), sin(turn), cos(turn)) * p * (1.0 - bad * 0.05 * beat - bad * 0.07 * sin(time * 0.6) * far);
    p += bad * 0.014 * vec2(sin(p.y * 9.0 + time * 1.7) + 0.5 * sin(p.y * 23.0 - time * 2.9), cos(p.x * 8.0 - time * 1.3));
    vec2 c = p / vec2(Mad.z, 1.0) + 0.5, apart = normalize(p + 0.0001) * bad * (0.004 + 0.016 * far * (0.6 + beat)) / vec2(Mad.z, 1.0);
    vec3 color = vec3(look(c + apart).r, look(c).g, look(c - apart).b);
    color = mix(color, look(c + vec2(0.035 * sin(time * 0.9), 0.02 * cos(time * 0.7)) * bad), 0.28 * bad); // alguien mas mira por tus ojos
    float light = dot(color, vec3(0.30, 0.59, 0.11));
    color = mix(color, vec3(light) * vec3(0.95, 0.72, 1.05), 0.45 * bad);
    color *= 1.0 - bad * smoothstep(0.28, 0.95, far) * (0.75 + 0.25 * beat);
    fragColor = vec4(color, 1.0);
}
