"""En que tick termina el golpe de cada criatura de otros mods, leido de su animacion de ataque: el daño entra ahi (core/HitTiming), no cuando empieza a moverse.

Uso: python tools/gen_hit_timing.py <carpeta de mods>    Salida: data/tcorigenes/golpes.json
Son las criaturas hechas con MCreator y GeckoLib, que lastiman apenas arranca la animacion. Las demas usan el tiempo del golpe comun (6 ticks) o el que ya trae su mod.
"""
import json
import math
import os
import re
import struct
import sys
import zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "..", "src", "main", "resources")
OUT = os.path.join(RES, "data", "tcorigenes", "golpes.json")
LEAST, MOST = 5, 16  # el golpe comun se repite cada 20


def strings(b):
    """Los textos de una clase compilada."""
    n, i, k, out = struct.unpack(">H", b[8:10])[0], 10, 1, []
    while k < n:
        tag = b[i]
        i += 1
        if tag == 1:
            size = struct.unpack(">H", b[i:i + 2])[0]
            out.append(b[i + 2:i + 2 + size].decode("utf8", "replace"))
            i += 2 + size
        elif tag in (7, 8, 16, 19, 20):
            i += 2
        elif tag == 15:
            i += 3
        elif tag in (5, 6):
            i += 8
            k += 1
        else:
            i += 4
        k += 1
    return out


def num(v):
    try:
        return float(v)
    except (TypeError, ValueError):
        return 0.0


def vec(v):
    while isinstance(v, dict):
        v = v.get("vector", v.get("post", v.get("pre", [0, 0, 0])))
    return [num(x) for x in v] if isinstance(v, list) else [num(v)] * 3


def at(keys, t):
    if t <= keys[0][0]:
        return keys[0][1]
    for (a, x), (b, y) in zip(keys, keys[1:]):
        if t <= b:
            f = (t - a) / (b - a) if b > a else 1
            return [p + (q - p) * f for p, q in zip(x, y)]
    return keys[-1][1]


def strike(anim):
    """Cuando el brazo llega al final del golpe: donde empieza el tramo que lo lleva de vuelta a la pose de descanso (todo en cero)."""
    tracks = []
    for bone in anim.get("bones", {}).values():
        for kind, weight in (("rotation", 1.0), ("position", 4.0)):
            move = bone.get(kind)
            if isinstance(move, dict) and "vector" not in move:
                keys = sorted((num(t), [weight * x for x in vec(v)]) for t, v in move.items() if re.match(r"^[\d.]+$", t))
                if keys:
                    tracks.append(keys)
    times = []
    for t in sorted({t for k in tracks for t, _ in k}):
        if not times or t - times[-1] > 0.06:
            times.append(t)
    pose = lambda t: [at(k, t) for k in tracks]
    size = lambda p: sum(math.dist(v, [0] * len(v)) for v in p)
    parts = [(a, b, sum(math.dist(p, q) for p, q in zip(pose(a), pose(b))) / (b - a)) for a, b in zip(times, times[1:])]
    parts = [p for p in parts if p[2] > 4.0]
    if not parts:
        return None
    if len(parts) > 1 and (size(pose(parts[-1][1])) < 0.25 * max(size(pose(t)) for t in times) or parts[-1][2] < 0.6 * max(p[2] for p in parts)):
        parts.pop()
    return max(LEAST, min(MOST, round(parts[-1][1] * 20)))


def main(mods):
    # las nuestras (realm/RealmCreature): cuando cierran la boca o baja el brazo, mirado en Blockbench
    table = {"tcorigenes:rape_abisal": 7, "tcorigenes:pez_pelicano": 15, "tcorigenes:centinela": 6, "tcorigenes:chatarrero": 7, "tcorigenes:traje_vacio": 9}
    for jar in sorted(os.listdir(mods)):
        if not jar.endswith(".jar"):
            continue
        z = zipfile.ZipFile(os.path.join(mods, jar))
        names = z.namelist()
        entities = [n for n in names if n.endswith("Entity.class") and b"attackingPredicate" in z.read(n)]
        if not entities:
            continue
        ids = {s for n in names if re.search(r"init/\w+ModEntities\.class$", n) for s in strings(z.read(n))}
        spaces = {n.split("/")[1] for n in names if re.match(r"assets/[^/]+/animations/", n)}
        for n in entities:
            name = n.split("/")[-1][:-len("Entity.class")]
            snake = re.sub(r"(?<=[a-z0-9])(?=[A-Z])", "_", name).lower()
            found = [i for i in ids if i.replace("_", "") == snake.replace("_", "")]
            model = [m for m in names if m.endswith("/" + name + "Model.class")]
            files = [s for m in model for s in strings(z.read(m)) if s.endswith(".animation.json")]
            if not found or not files:
                print("sin datos:", jar[:20], name, found, files)
                continue
            used = strings(z.read(n))
            for space in spaces:
                path = f"assets/{space}/{files[0]}"
                if path not in names:
                    continue
                anims = json.loads(z.read(path).decode("utf8", "replace")).get("animations", {})
                hits = [k for k in anims if k in used and re.search("at+ac?k|hit|punch|slash|bite|melee|ata(q|$)|sweep|claw|smash|swipe", k, re.I)]
                when = strike(anims[hits[0]]) if hits else None
                if when:
                    table[f"{space}:{found[0]}"] = when
                else:
                    print("sin golpe:", space, name, [k for k in anims if k in used])
    with open(OUT, "w", encoding="utf8", newline="\n") as f:
        json.dump(dict(sorted(table.items())), f, indent=1)
        f.write("\n")
    print(len(table), "criaturas")


main(sys.argv[1])
