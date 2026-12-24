"""Draws some of the companion mod's textures: the Fold's ash and ashstone, Ada's relay, the Stoker and Entropy's
orders to it.

Run from the repo's root: python3 tools/gen/textures.py
It writes into mod/src/main/resources/assets/eternalblade2/textures/. Change this script, not the PNG files.
"""
import os
import random
from PIL import Image

TEXTURES = os.path.join(os.path.dirname(__file__), "../../mod/src/main/resources/assets/eternalblade2/textures")
OUT = os.path.join(TEXTURES, "block")


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c) + (255,)


def save(img, name, folder="block"):
    out = os.path.join(TEXTURES, folder)
    os.makedirs(out, exist_ok=True)
    img.save(os.path.join(out, name + ".png"))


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


def stoker():
    """The Stoker, on the blaze's model layout (64x32): a head of charred, riveted iron with a furnace's face (two hot
    eyes over a barred mouth) and a vent on top, and rods of glowing coal."""
    rnd = random.Random(31)
    iron, plate, rivet = (58, 48, 46), (84, 70, 64), (122, 104, 92)
    glow, hot, ember = (255, 150, 40), (255, 224, 130), (196, 66, 18)
    img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    px = img.load()

    def iron_box(x0, y0, w, h):
        for x in range(x0, x0 + w):
            for y in range(y0, y0 + h):
                edge = x in (x0, x0 + w - 1) or y in (y0, y0 + h - 1)
                px[x, y] = shade(plate if edge else iron, 1 + rnd.uniform(-0.08, 0.08))
        for x, y in ((x0 + 1, y0 + 1), (x0 + w - 2, y0 + 1), (x0 + 1, y0 + h - 2), (x0 + w - 2, y0 + h - 2)):
            px[x, y] = rivet + (255,)

    # The head: an 8x8x8 box from (0, 0): top, bottom, then right, front, left and back.
    for x0, y0 in ((8, 0), (16, 0), (0, 8), (8, 8), (16, 8), (24, 8)):
        iron_box(x0, y0, 8, 8)
    for x in range(10, 14):  # the vent on top
        for y in (2, 4, 6):
            px[x, y] = glow + (255,)
    for x in (9, 10, 13, 14):  # the face: eyes...
        px[x, 10] = hot + (255,)
        px[x, 11] = glow + (255,)
    for x in range(9, 15):  # ...and a barred mouth
        for y in (13, 14):
            px[x, y] = (iron if x in (10, 12) else glow) + (255,)
    # The rods: 2x8x2 boxes from (0, 16), glowing coal with cracks of fire.
    for x in range(0, 8):
        for y in range(16, 26):
            if y < 18 and not (2 <= x < 6):
                continue
            base = (40, 34, 32) if rnd.random() < 0.6 else ember
            px[x, y] = shade(base, 1 + rnd.uniform(-0.1, 0.1))
    for _ in range(10):
        px[rnd.randrange(8), rnd.randrange(18, 26)] = glow + (255,)
    save(img, "stoker", "entity")


def orders():
    """Entropy's orders: a folded sheet of grey vellum, lines of violet writing, sealed in violet."""
    sheet, ink, seal = (196, 188, 176), (110, 70, 170), (150, 80, 220)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for x in range(3, 13):
        for y in range(2, 14):
            edge = x in (3, 12) or y in (2, 13)
            px[x, y] = shade(sheet, 0.62 if edge else (0.92 if x == 7 else 1.0))
    for y in (4, 6, 8):
        for x in range(5, 11):
            if (x + y) % 5:
                px[x, y] = ink + (255,)
    for x in range(9, 13):
        for y in range(10, 14):
            if (x - 10.5) ** 2 + (y - 11.5) ** 2 <= 3:
                px[x, y] = seal + (255,)
    px[10, 11] = shade(seal, 1.4)
    save(img, "stoker_orders", "item")


ash()
ashstone()
relay()
stoker()
orders()
