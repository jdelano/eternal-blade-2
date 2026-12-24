"""Draws some of the companion mod's block textures (16x16): the Fold's ash and ashstone, and Ada's relay.

Run from the repo's root: python3 tools/gen/blocks.py
It writes into mod/src/main/resources/assets/eternalblade2/textures/block/. Change this script, not the PNG files.
"""
import os
import random
from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), "../../mod/src/main/resources/assets/eternalblade2/textures/block")


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c) + (255,)


def save(img, name):
    os.makedirs(OUT, exist_ok=True)
    img.save(os.path.join(OUT, name + ".png"))


def ash():
    """Fine grey ash, like sand gone cold: a speckle of charcoal flecks and a few pale ones."""
    rnd = random.Random(11)
    base = (168, 163, 156)
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            px[x, y] = shade(base, 1 + rnd.uniform(-0.06, 0.06))
    for _ in range(14):
        px[rnd.randrange(16), rnd.randrange(16)] = shade(base, rnd.uniform(0.62, 0.78))
    for _ in range(8):
        px[rnd.randrange(16), rnd.randrange(16)] = shade(base, rnd.uniform(1.1, 1.16))
    save(img, "ash")


def ashstone():
    """Ash pressed into rock: darker grey in faint layers, pitted here and there."""
    rnd = random.Random(23)
    base = (104, 101, 98)
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    # Layers a few pixels thick, each a shade off the last.
    bands, y = [], 0
    while len(bands) < 16:
        f = 1 + rnd.uniform(-0.07, 0.07)
        bands += [f] * rnd.randint(2, 4)
    for x in range(16):
        for y in range(16):
            px[x, y] = shade(base, bands[y] + rnd.uniform(-0.04, 0.04))
    for _ in range(5):
        x, y = rnd.randrange(16), rnd.randrange(16)
        px[x, y] = shade(base, 0.76)
        px[(x + 1) % 16, y] = shade(base, 0.84)
    for _ in range(6):
        px[rnd.randrange(16), rnd.randrange(16)] = shade(base, 1.14)
    save(img, "ashstone")


def relay():
    """Ada's relay: a steel cabinet with a receiver ring on each side, dull until it's powered, then Ada's blue."""
    frame, panel, plate = (112, 117, 130), (46, 49, 60), (62, 66, 78)
    for lit in (False, True):
        ring = (90, 170, 255) if lit else (72, 84, 104)
        core = (210, 236, 255) if lit else (92, 104, 124)
        img = Image.new("RGBA", (16, 16))
        px = img.load()
        for x in range(16):
            for y in range(16):
                edge = x in (0, 15) or y in (0, 15)
                px[x, y] = frame + (255,) if edge else panel + (255,)
        for x in range(1, 15):
            px[x, 1] = shade(frame, 0.8)
            px[x, 14] = shade(frame, 0.7)
        for x in range(16):
            for y in range(16):
                d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
                if 3.2 <= d <= 4.6:
                    px[x, y] = ring + (255,)
                elif d < 1.8:
                    px[x, y] = core + (255,)
        for y in range(3, 13):
            if px[7, y][:3] == panel:
                px[7, y] = shade(frame, 0.55)
        save(img, "relay_side_lit" if lit else "relay_side")
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            px[x, y] = frame + (255,) if x in (0, 15) or y in (0, 15) else (plate if (x + y) % 4 else shade(plate, 0.7)[:3]) + (255,)
    save(img, "relay_top")


ash()
ashstone()
relay()
