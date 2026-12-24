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
    """The Stoker (128x128), on client/StokerModel's boxes: charred, riveted iron; a firebox body with a barred grate
    glowing from within; a hooded head with two hot eye slits; heavy fists with fire in their seams; a sooty chimney
    with embers at its mouth."""
    rnd = random.Random(31)
    iron, plate, rivet, soot = (62, 52, 50), (88, 74, 68), (128, 110, 96), (34, 30, 30)
    glow, hot, ember = (255, 140, 36), (255, 228, 140), (190, 60, 16)
    img = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    px = img.load()

    def faces(u, v, w, h, d):
        # Minecraft's layout for a box: top and bottom along the first row, then the four sides; "front" faces -z.
        return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
                "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}

    def iron_face(x0, y0, w, h, base=iron, rivets=True):
        for x in range(x0, x0 + w):
            for y in range(y0, y0 + h):
                edge = x in (x0, x0 + w - 1) or y in (y0, y0 + h - 1)
                px[x, y] = shade(plate if edge else base, 1 + rnd.uniform(-0.07, 0.07))
        if rivets and w > 3 and h > 3:
            for x, y in ((x0 + 1, y0 + 1), (x0 + w - 2, y0 + 1), (x0 + 1, y0 + h - 2), (x0 + w - 2, y0 + h - 2)):
                px[x, y] = rivet + (255,)

    def box(u, v, w, h, d, base=iron):
        for name, (x0, y0, fw, fh) in faces(u, v, w, h, d).items():
            iron_face(x0, y0, fw, fh, base)
        return faces(u, v, w, h, d)

    # The firebox: a grate across its front, glowing hottest low in the middle.
    body = box(0, 0, 20, 22, 14)
    fx, fy, _, _ = body["front"]
    for x in range(fx + 3, fx + 17):
        for y in range(fy + 9, fy + 19):
            heat = 1.0 - abs(x - (fx + 9.5)) / 9.0 - (fy + 18 - y) / 16.0
            px[x, y] = (hot if heat > 0.55 else glow if heat > 0.15 else ember) + (255,)
    for x in range(fx + 3, fx + 17):
        px[x, fy + 8] = plate + (255,)
        px[x, fy + 19] = plate + (255,)
        px[x, fy + 13] = soot + (255,)
    for x in range(fx + 4, fx + 17, 3):
        for y in range(fy + 9, fy + 19):
            px[x, y] = soot + (255,)
    for x in range(fx + 3, fx + 17):  # a dark band above the grate, as on a stove
        for y in (fy + 4, fy + 5):
            px[x, y] = shade(iron, 0.7)
    # The head: a hood with two eye slits.
    head = box(68, 0, 10, 7, 8, base=shade(iron, 0.85)[:3])
    hx, hy, _, _ = head["front"]
    for x in (hx + 1, hx + 2, hx + 3, hx + 6, hx + 7, hx + 8):
        px[x, hy + 3] = hot + (255,)
        px[x, hy + 4] = glow + (255,)
    for x in range(hx, hx + 10):
        px[x, hy + 1] = plate + (255,)
    # The chimney: sooty, banded, embers in its mouth.
    chimney = box(104, 0, 6, 14, 6, base=soot)
    for name in ("right", "front", "left", "back"):
        x0, y0, w, h = chimney[name]
        for y in range(y0 + 3, y0 + h, 4):
            for x in range(x0, x0 + w):
                px[x, y] = plate + (255,)
    tx, ty, _, _ = chimney["top"]
    for x in range(tx + 1, tx + 5):
        for y in range(ty + 1, ty + 5):
            px[x, y] = (glow if 2 <= x - tx <= 3 and 2 <= y - ty <= 3 else (12, 10, 10)) + (255,)
    # The arms: a band at the elbow, then fists of heavy dark iron with fire in the seams of their knuckles.
    for u in (0, 24):
        arm = box(u, 36, 6, 18, 6)
        for name in ("right", "front", "left", "back"):
            x0, y0, w, h = arm[name]
            for x in range(x0, x0 + w):
                px[x, y0 + 9] = plate + (255,)
    for u in (0, 32):
        fist = box(u, 64, 8, 9, 8, base=shade(soot, 1.35)[:3])
        for name in ("right", "front", "left", "back"):
            x0, y0, w, h = fist[name]
            for x in range(x0, x0 + w):
                px[x, y0 + 4] = (glow if name == "front" or x % 2 else ember) + (255,)
    # The legs: a band at the knee and dark feet.
    for u in (48, 76):
        leg = box(u, 36, 7, 14, 7)
        for name in ("right", "front", "left", "back"):
            x0, y0, w, h = leg[name]
            for x in range(x0, x0 + w):
                px[x, y0 + 5] = plate + (255,)
                for y in range(y0 + h - 3, y0 + h):
                    px[x, y] = shade(soot, 1.3)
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
