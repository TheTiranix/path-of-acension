"""Los sonidos de la rata humana, sintetizados (nada grabado): chillido al lastimarse, chillidos sueltos y el mordisqueo al comer. Escribe assets/tcorigenes/sounds/rata/*.ogg y sus entradas en sounds.json."""
import json, os
import numpy as np, soundfile as sf

SR = 44100
OUT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'tcorigenes')
rng = np.random.default_rng(7)


def chillido(dur, f0, f1, arco, aspero, temblor=0.0):
    """Un silbido finito que sube y baja (arco), con dos armonicos y un poco de aire."""
    n = int(SR * dur); t = np.linspace(0, 1, n)
    f = f0 + (f1 - f0) * t + arco * np.sin(np.pi * t) + temblor * np.sin(2 * np.pi * 38 * t * dur)
    fase = 2 * np.pi * np.cumsum(f) / SR
    aire = np.convolve(rng.normal(size=n), [1, -1.6, 0.8], 'same')
    onda = np.sin(fase) + 0.32 * np.sin(2 * fase + 0.4) + 0.10 * np.sin(3 * fase) + aspero * aire * np.abs(np.sin(fase * 0.5))
    return onda * np.minimum(1, t / 0.08) * np.minimum(1, (1 - t) / 0.35) ** 1.3


def pega(pista, onda, en, vol=1.0):
    i = int(SR * en); pista[i:i + len(onda)] += onda[:max(0, len(pista) - i)] * vol


def guarda(nombre, pista, pico):
    pista = pista / np.max(np.abs(pista)) * pico; ruta = os.path.join(OUT, 'sounds', 'rata'); os.makedirs(ruta, exist_ok=True)
    sf.write(os.path.join(ruta, nombre + '.ogg'), pista.astype('float32'), SR, format='OGG', subtype='VORBIS')


for i in range(4):  # lastimada: uno largo que cae, a veces con otro corto atras
    p = np.zeros(int(SR * 0.42)); f = rng.uniform(3100, 3700); pega(p, chillido(rng.uniform(.16, .22), f, f * .72, 900, .10, 160), 0.0)
    if i % 2:
        pega(p, chillido(.08, f * .9, f * .8, 500, .08), .25, .55)
    guarda(f'herida_{i}', p, .55)
for i in range(6):  # suelta: dos a cuatro cortitos, como si hablara sola
    p = np.zeros(int(SR * 0.6)); en = 0.0
    for _ in range(rng.integers(2, 5)):
        d = rng.uniform(.035, .075); f = rng.uniform(3600, 5200); pega(p, chillido(d, f, f * rng.uniform(.85, 1.2), rng.uniform(200, 800), .05), en, rng.uniform(.6, 1)); en += d + rng.uniform(.03, .09)
    guarda(f'chillido_{i}', p, .42)
for i in range(5):  # comiendo: dientes chiquitos raspando algo duro, muy rapido
    p = np.zeros(int(SR * 0.26)); en = 0.004
    while en < .2:
        d = rng.uniform(.010, .018); n = int(SR * d); t = np.linspace(0, 1, n); ruido = np.convolve(rng.normal(size=n), [1, -1.2, .4], 'same')
        golpe = ruido * np.exp(-t * 6) + .7 * np.sin(2 * np.pi * rng.uniform(1500, 2600) * t * d) * np.exp(-t * 9); pega(p, golpe, en, rng.uniform(.55, 1)); en += d + rng.uniform(.012, .026)
    guarda(f'mordisco_{i}', p, .5)

ruta = os.path.join(OUT, 'sounds.json'); datos = json.load(open(ruta, encoding='utf-8'))
for clave, base, n, sub in [('rat.hurt', 'herida', 4, 'subtitles.tcorigenes.rat.hurt'), ('rat.squeak', 'chillido', 6, 'subtitles.tcorigenes.rat.squeak'), ('rat.eat', 'mordisco', 5, 'subtitles.tcorigenes.rat.eat')]:
    datos[clave] = {'subtitle': sub, 'sounds': [{'name': f'tcorigenes:rata/{base}_{i}'} for i in range(n)]}
open(ruta, 'w', encoding='utf-8', newline='\n').write(json.dumps(datos, indent=2, ensure_ascii=False) + '\n')
