"""Draws some of the companion mod's textures: the Fold's ash and ashstone, Ada's relay, the generals (the Stoker and the
Quartermaster and the Drowned Smith), Entropy's orders to them and the Quartermaster's key, and the Static Sea's stilled water and foam
and its Stillwater effect, the Drowned Foundry's Remaker, the Cinderfields' cinders, and the Crucible Lord and the
Crucible's feed valves; and the menus' copy of the pack's key art.

Run from the repo's root: python3 tools/gen/textures.py
It writes into mod/src/main/resources/assets/eternalblade2/textures/. Change this script, not the PNG files.
"""
import math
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


def orders(name="stoker_orders", seal=(150, 80, 220)):
    """Entropy's orders to a general: a folded sheet of grey vellum, lines of violet writing, sealed in the general's
    colour."""
    sheet, ink = (196, 188, 176), (110, 70, 170)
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
    save(img, name, "item")


def quartermaster():
    """The Quartermaster (128x128), on client/QuartermasterModel's boxes: a dark oak strongbox banded and riveted in
    iron, a brass lock plate; two pale crates on its back; a brass head with one violet lens under a violet cap; dark
    iron arms and legs with brass joints; a brass key with a violet stone in its bow; a violet ledger edged in brass."""
    rnd = random.Random(47)
    oak, oak_dark, band, rivet = (86, 58, 36), (58, 38, 24), (66, 66, 74), (156, 156, 168)
    brass, brass_dark, brass_light = (184, 138, 60), (120, 86, 34), (232, 196, 110)
    crate, crate_dark = (164, 124, 74), (112, 80, 44)
    iron, iron_dark = (64, 62, 70), (40, 38, 46)
    violet, violet_dark, lens, lens_hot = (84, 46, 120), (52, 28, 76), (176, 112, 244), (244, 228, 255)
    leather, page = (98, 48, 138), (222, 212, 190)
    img = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    px = img.load()

    def faces(u, v, w, h, d):
        return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
                "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}

    def fill(x0, y0, w, h, color, jitter=0.06, edge=None):
        for x in range(x0, x0 + w):
            for y in range(y0, y0 + h):
                c = edge if edge and (x in (x0, x0 + w - 1) or y in (y0, y0 + h - 1)) else color
                px[x, y] = shade(c, 1 + rnd.uniform(-jitter, jitter))

    def box(u, v, w, h, d, color, edge=None):
        f = faces(u, v, w, h, d)
        for (x0, y0, fw, fh) in f.values():
            fill(x0, y0, fw, fh, color, edge=edge)
        return f

    def sides(f):
        return [f[n] for n in ("right", "front", "left", "back")]

    # The strongbox: planks running across, iron bands near the top and bottom and up its corners, rivets on the bands.
    body = box(0, 0, 18, 18, 12, oak)
    for x0, y0, w, h in sides(body):
        for y in range(y0 + 3, y0 + h, 4):
            for x in range(x0, x0 + w):
                px[x, y] = shade(oak_dark, 1.0)
        for y in (y0 + 1, y0 + 2, y0 + h - 3, y0 + h - 2):
            for x in range(x0, x0 + w):
                px[x, y] = shade(band, 1 + rnd.uniform(-0.05, 0.05))
        for x in (x0, x0 + w - 1):
            for y in range(y0, y0 + h):
                px[x, y] = shade(band, 0.9)
        for x in range(x0 + 2, x0 + w - 1, 3):
            px[x, y0 + 1] = rivet + (255,)
            px[x, y0 + h - 2] = rivet + (255,)
    for name in ("top", "bottom"):
        x0, y0, w, h = body[name]
        for x in range(x0, x0 + w):
            for y in (y0, y0 + h - 1):
                px[x, y] = shade(band, 0.9)
    # The lock plate: brass, a dark keyhole, a violet glint.
    plate = box(60, 0, 5, 6, 1, brass, edge=brass_dark)
    x0, y0, _, _ = plate["front"]
    px[x0 + 2, y0 + 2] = (20, 14, 10, 255)
    px[x0 + 2, y0 + 3] = (20, 14, 10, 255)
    px[x0 + 1, y0 + 1] = brass_light + (255,)
    px[x0 + 3, y0 + 4] = lens + (255,)
    # The crates on its back: pale boards, a dark frame and a brace corner to corner on each side.
    for u, v, w, h, d in ((0, 30, 16, 12, 8), (48, 30, 12, 10, 7)):
        f = box(u, v, w, h, d, crate, edge=crate_dark)
        for (x0, y0, fw, fh) in f.values():
            for i in range(max(fw, fh)):
                x = x0 + round(i * (fw - 1) / max(1, max(fw, fh) - 1))
                y = y0 + round(i * (fh - 1) / max(1, max(fw, fh) - 1))
                px[x, y] = shade(crate_dark, 1.05)
            for y in range(y0 + 2, y0 + fh - 1, 3):
                px[x0 + fw // 2, y] = shade(crate_dark, 1.2)
    # The head: brass, darker at its edges, a seam across where a face would be.
    head = box(72, 0, 9, 8, 9, brass, edge=brass_dark)
    for x0, y0, w, h in sides(head):
        for x in range(x0 + 1, x0 + w - 1):
            px[x, y0 + h - 3] = shade(brass_dark, 1.1)
    # The lens: a brass rim round a violet glow, white-hot at its heart.
    lens_box = box(108, 0, 4, 4, 2, brass_dark)
    x0, y0, _, _ = lens_box["front"]
    for x in range(x0, x0 + 4):
        for y in range(y0, y0 + 4):
            inner = x0 < x < x0 + 3 and y0 < y < y0 + 3
            px[x, y] = (lens_hot if inner else lens) + (255,)
    # The cap: violet cloth, a brass band round its foot; the visor darker.
    cap = box(86, 17, 10, 2, 10, violet)
    for x0, y0, w, h in sides(cap):
        for x in range(x0, x0 + w):
            px[x, y0 + h - 1] = brass + (255,)
    box(86, 47, 8, 1, 3, violet_dark)
    # The arms: dark iron, a brass band at the elbow; the hands with brass knuckles.
    for u in (0, 20):
        arm = box(u, 50, 5, 16, 5, iron, edge=iron_dark)
        for x0, y0, w, h in sides(arm):
            for x in range(x0, x0 + w):
                px[x, y0 + 7] = brass + (255,)
                px[x, y0 + 8] = brass_dark + (255,)
    for u in (0, 24):
        hand = box(u, 71, 6, 7, 6, iron_dark)
        for x0, y0, w, h in sides(hand):
            for x in range(x0, x0 + w, 2):
                px[x, y0 + 1] = brass + (255,)
    # The legs: iron, a brass band at the knee, dark feet.
    for u in (40, 68):
        leg = box(u, 51, 7, 12, 7, iron, edge=iron_dark)
        for x0, y0, w, h in sides(leg):
            for x in range(x0, x0 + w):
                px[x, y0 + 4] = brass + (255,)
                for y in range(y0 + h - 3, y0 + h):
                    px[x, y] = shade(iron_dark, 0.9)
    # The key: brass shaft and bit, the bow's faces with a violet stone in the middle.
    box(0, 84, 2, 2, 19, brass, edge=brass_dark)
    box(42, 84, 2, 5, 4, brass, edge=brass_dark)
    box(54, 84, 2, 3, 2, brass, edge=brass_dark)
    bow = box(62, 84, 2, 8, 8, brass, edge=brass_dark)
    for name in ("right", "left"):
        x0, y0, w, h = bow[name]
        for x in range(x0 + 2, x0 + w - 2):
            for y in range(y0 + 2, y0 + h - 2):
                px[x, y] = (lens if 3 <= x - x0 <= 4 and 3 <= y - y0 <= 4 else (24, 16, 12)) + (255,)
    # The ledger: violet leather covers, brass corners, pale page edges.
    ledger = box(82, 84, 2, 10, 9, leather)
    for name in ("right", "left"):
        x0, y0, w, h = ledger[name]
        for x, y in ((x0, y0), (x0 + w - 1, y0), (x0, y0 + h - 1), (x0 + w - 1, y0 + h - 1)):
            px[x, y] = brass + (255,)
        for y in range(y0 + 2, y0 + h - 2):
            px[x0 + w // 2, y] = shade(leather, 0.8)
    for name in ("front", "back", "top", "bottom"):
        x0, y0, w, h = ledger[name]
        for x in range(x0, x0 + w):
            for y in range(y0, y0 + h):
                px[x, y] = shade(page, 1 + rnd.uniform(-0.05, 0.05)) if name != "back" else shade(leather, 0.85)
    save(img, "quartermaster", "entity")


def key():
    """The Quartermaster's key: a brass key, its bow round a violet stone."""
    brass, dark, light, stone = (184, 138, 60), (110, 78, 30), (236, 200, 116), (176, 112, 244)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for x in range(2, 8):
        for y in range(2, 8):
            d = (x - 4.5) ** 2 + (y - 4.5) ** 2
            if d <= 8.5:
                px[x, y] = (stone if d <= 1.5 else dark if d > 5.5 else brass) + (255,)
    for i in range(6, 13):
        px[i, i] = brass + (255,)
        px[i + 1, i] = dark + (255,)
    px[6, 6] = light + (255,)
    for x, y in ((11, 13), (12, 14), (13, 12), (14, 13), (10, 12)):
        px[x, y] = brass + (255,)
    px[13, 13] = dark + (255,)
    save(img, "quartermaster_key", "item")


def stilled():
    """The Static Sea's frozen waves: stilled water, clear blue glass with the streaks of its motion caught in it, and
    stilled foam, the white of a crest gone solid. Both partly see-through, so the game draws them translucent."""
    rnd = random.Random(53)
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            streak = 0.5 + 0.5 * math.sin((x * 0.9 + y * 0.35) + math.sin(y * 0.7) * 1.4)
            base = (70 + int(40 * streak), 128 + int(40 * streak), 168 + int(30 * streak))
            alpha = 150 + int(50 * streak) + rnd.randint(-8, 8)
            px[x, y] = tuple(max(0, min(255, c + rnd.randint(-5, 5))) for c in base) + (alpha,)
    for _ in range(9):
        x, y = rnd.randrange(16), rnd.randrange(16)
        px[x, y] = (214, 236, 246, 220)
    save(img, "stilled_water")
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            bubble = 0.5 + 0.5 * math.sin(x * 1.7 + math.cos(y * 1.3) * 2.0) * math.cos(y * 1.1 + x * 0.4)
            shade_ = int(214 + 36 * bubble) + rnd.randint(-6, 6)
            blue = min(255, shade_ + 8)
            alpha = 255 if bubble > 0.35 else 205
            px[x, y] = (min(255, shade_ - 6), min(255, shade_), blue, alpha)
    save(img, "stilled_foam")


def stillwater_icon():
    """The Stillwater effect's icon (18x18): a figure sinking under a flat, still surface, drawn in the sea's blues."""
    img = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    px = img.load()
    water, deep, surface, body = (63, 106, 128), (30, 52, 66), (180, 214, 230), (226, 232, 236)
    for x in range(2, 16):
        for y in range(4, 16):
            px[x, y] = (water if y < 10 else deep) + (255,)
        px[x, 3] = surface + (255,)
    for x, y in ((8, 7), (9, 7), (8, 8), (9, 8), (8, 9), (9, 9), (7, 10), (10, 10), (8, 11), (9, 11), (7, 12), (10, 12)):
        px[x, y] = body + (255,)
    for x, y in ((8, 13), (9, 14), (8, 15)):
        px[x, y] = surface + (255,)
    save(img, "stillwater", "mob_effect")


def remaker():
    """The Remaker: a casing of dark iron framed in bronze, violet seams; on its front a porthole on the unmaking run
    backwards, a violet swirl, glowing while it works; a grate on top."""
    rnd = random.Random(61)
    iron, iron_dark, bronze, bronze_dark = (46, 44, 54), (28, 26, 34), (176, 132, 62), (110, 80, 34)
    violet, violet_deep, glow = (166, 100, 236), (48, 18, 90), (244, 226, 255)

    def casing():
        img = Image.new("RGBA", (16, 16))
        px = img.load()
        for x in range(16):
            for y in range(16):
                edge = x in (0, 15) or y in (0, 15)
                px[x, y] = shade(bronze_dark if edge else iron, 1 + rnd.uniform(-0.06, 0.06))
        for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
            px[x, y] = bronze + (255,)
        return img, px

    img, px = casing()
    for y in range(2, 14):
        px[7, y] = violet_deep + (255,)
        px[8, y] = (violet if y % 4 == 0 else violet_deep) + (255,)
    save(img, "remaker_side")
    img, px = casing()
    for y in range(3, 13, 2):
        for x in range(3, 13):
            px[x, y] = iron_dark + (255,)
    save(img, "remaker_top")
    for name, lit in (("remaker_front", False), ("remaker_front_on", True)):
        img, px = casing()
        for x in range(16):
            for y in range(16):
                dx, dy = x - 7.5, y - 7.5
                d = math.hypot(dx, dy)
                if d > 6.2:
                    continue
                if d > 5.2:
                    px[x, y] = bronze + (255,)
                    continue
                swirl = 0.5 + 0.5 * math.sin(math.atan2(dy, dx) * 2 + d * 1.3)
                if lit:
                    c = glow if d < 1.3 else tuple(int(violet[i] * (0.6 + 0.4 * swirl) + glow[i] * 0.2 * swirl) for i in range(3))
                else:
                    c = tuple(int(violet_deep[i] * (0.7 + 0.6 * swirl)) for i in range(3))
                px[x, y] = tuple(min(255, v) for v in c) + (255,)
        save(img, name)


def tide_veil():
    """The Drowned Foundry's tide veil: a thin, bright shimmer of blue and violet, mostly see-through, rippling down."""
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            ripple = 0.5 + 0.5 * math.sin(y * 0.8 + math.sin(x * 0.6) * 1.8)
            r, g, b = int(120 + 60 * ripple), int(170 + 50 * ripple), 245
            px[x, y] = (r, g, b, int(60 + 70 * ripple))
    for x in range(0, 16, 5):
        for y in range(16):
            px[(x + y // 3) % 16, y] = (220, 200, 255, 150)
    save(img, "tide_veil")


def drowned_smith():
    """The Drowned Smith (128x128), on client/DrownedSmithModel's boxes: dark riveted iron under a scorched leather
    apron; a diving helmet of verdigris copper, mottled with patina and a little bare copper, small dark portholes on
    its sides and a violet one glowing on its front; copper pauldrons; a hammer of iron on a dark haft; kelp."""
    rnd = random.Random(67)
    iron, iron_dark, rivet = (58, 58, 66), (36, 36, 42), (120, 124, 130)
    verdigris, patina, copper = (78, 146, 124), (46, 98, 86), (172, 100, 62)
    brass, violet, glow = (176, 132, 62), (166, 100, 236), (244, 226, 255)
    leather, leather_dark, stitch = (106, 70, 44), (70, 44, 28), (150, 118, 80)
    wood, kelp, kelp_dark = (60, 42, 30), (70, 122, 52), (44, 84, 36)
    img = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    px = img.load()

    def faces(u, v, w, h, d):
        return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
                "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}

    def box(u, v, w, h, d, paint):
        f = faces(u, v, w, h, d)
        for name, (x0, y0, fw, fh) in f.items():
            for x in range(x0, x0 + fw):
                for y in range(y0, y0 + fh):
                    px[x, y] = paint(x - x0, y - y0, fw, fh, name) + (255,)
        return f

    def plain(color, edge=None, jitter=0.07):
        def paint(x, y, w, h, name):
            c = edge if edge and (x in (0, w - 1) or y in (0, h - 1)) else color
            return shade(c, 1 + rnd.uniform(-jitter, jitter))[:3]
        return paint

    def copper_skin(x, y, w, h, name):
        r = rnd.random()
        c = copper if r < 0.06 else patina if r < 0.4 else verdigris
        return shade(c, 1 + rnd.uniform(-0.08, 0.08))[:3]

    def iron_skin(x, y, w, h, name):
        if (x in (1, w - 2)) and (y in (1, h - 2)) and w > 4 and h > 4:
            return rivet
        if y in (2, h - 3) and h > 8:
            return shade(copper, 0.8)[:3]
        return shade(iron if 0 < x < w - 1 and 0 < y < h - 1 else iron_dark, 1 + rnd.uniform(-0.06, 0.06))[:3]

    box(0, 0, 20, 16, 12, iron_skin)
    def apron(x, y, w, h, name):
        if name != "front":
            return shade(leather_dark, 1.0)[:3]
        if x in (0, w - 1) or y == h - 1:
            return stitch if (x + y) % 2 else leather_dark
        scorch = rnd.random() < 0.08
        return shade(leather_dark if scorch else leather, 1 + rnd.uniform(-0.08, 0.08))[:3]
    box(64, 0, 18, 14, 1, apron)
    helmet = box(0, 28, 12, 12, 12, copper_skin)
    for name in ("right", "left", "back"):
        x0, y0, w, h = helmet[name]
        for x in range(x0, x0 + w):
            px[x, y0 + 1] = brass + (255,)
            px[x, y0 + h - 2] = brass + (255,)
        if name != "back":
            for x in range(x0 + 4, x0 + 8):
                for y in range(y0 + 4, y0 + 8):
                    ring = x in (x0 + 4, x0 + 7) or y in (y0 + 4, y0 + 7)
                    px[x, y] = (brass if ring else (18, 30, 34)) + (255,)
    def porthole(x, y, w, h, name):
        if name != "front":
            return brass
        if x in (0, w - 1) or y in (0, h - 1):
            return brass
        return glow if 2 <= x <= 3 and 2 <= y <= 3 else violet
    box(102, 0, 6, 6, 1, porthole)
    box(116, 0, 2, 2, 2, plain(brass))
    for u, v in ((48, 28), (0, 52)):
        box(u, v, 7, 16, 7, iron_skin)
    for u, v in ((76, 28), (28, 52)):
        box(u, v, 8, 8, 8, lambda x, y, w, h, name: (copper if y == 1 and x % 2 == 0 else shade(iron_dark, 1 + rnd.uniform(-0.06, 0.06))[:3]))
    def leg(x, y, w, h, name):
        if y >= h - 4:
            return shade(leather_dark, 1 + rnd.uniform(-0.06, 0.06))[:3]
        return shade(iron if 0 < x < w - 1 else iron_dark, 1 + rnd.uniform(-0.06, 0.06))[:3]
    for u, v in ((60, 52), (88, 52)):
        box(u, v, 7, 12, 7, leg)
    box(0, 75, 2, 2, 22, plain(wood, jitter=0.1))
    def hammer(x, y, w, h, name):
        if x in (0, w - 1) or y in (0, h - 1):
            return shade(iron_dark, 0.9)[:3]
        if name in ("front", "back") and 2 <= x < w - 2 and h // 2 - 1 <= y <= h // 2:
            return violet
        return copper_skin(x, y, w, h, name) if y == 2 else shade(iron, 1 + rnd.uniform(-0.06, 0.06))[:3]
    box(48, 75, 10, 8, 8, hammer)
    box(84, 75, 1, 8, 1, lambda x, y, w, h, name: kelp_dark if (y + x) % 3 == 0 else kelp)
    box(88, 75, 8, 4, 9, lambda x, y, w, h, name: rivet if (x in (1, w - 2) and y == 1) else copper_skin(x, y, w, h, name))
    save(img, "drowned_smith", "entity")


def cinders():
    """The Cinderfields' ground: dark cinders, black and rust-brown, a few still glowing."""
    rnd = random.Random(71)
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            r = rnd.random()
            c = (30, 24, 24) if r < 0.4 else (58, 42, 36) if r < 0.75 else (82, 56, 44) if r < 0.95 else (150, 60, 24)
            px[x, y] = shade(c, 1 + rnd.uniform(-0.08, 0.08))
    for _ in range(4):
        x, y = rnd.randrange(16), rnd.randrange(16)
        px[x, y] = (230, 120, 40, 255)
    save(img, "cinders")


def crucible_lord(crusted=False):
    """The Crucible Lord (128x128), on client/CrucibleLordModel's boxes: a crucible of dark iron, riveted, banded and
    streaked with rust and drips of cooled metal, its top a pool of molten metal; a figure of molten metal risen from it,
    orange and yellow in a net of dark crust, with crusted plates on its shoulders and burning eyes; iron legs; a ladle
    of iron, its cup glowing. Crusted (its feeds shut), the metal has gone dark, a few red cracks still glowing."""
    rnd = random.Random(73)
    iron, iron_dark, rivet, rust = (52, 50, 54), (32, 30, 34), (110, 108, 112), (112, 62, 38)
    band = (78, 74, 78)
    if crusted:
        hot, hotter, white, crust = (130, 40, 22), (170, 62, 26), (196, 90, 40), (40, 34, 34)
    else:
        hot, hotter, white, crust = (236, 108, 24), (252, 170, 44), (255, 236, 150), (70, 34, 24)
    img = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    px = img.load()

    def faces(u, v, w, h, d):
        return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
                "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}

    def box(u, v, w, h, d, paint):
        for name, (x0, y0, fw, fh) in faces(u, v, w, h, d).items():
            for x in range(x0, x0 + fw):
                for y in range(y0, y0 + fh):
                    px[x, y] = paint(x - x0, y - y0, fw, fh, name) + (255,)

    def j(c, amount=0.07):
        return shade(c, 1 + rnd.uniform(-amount, amount))[:3]

    # Molten metal: bright, in a net of crust; crusted, mostly crust with a few red cracks.
    def molten(x, y, w, h, name):
        r = rnd.random()
        if crusted:
            return j(hotter) if r < 0.05 else j(hot) if r < 0.16 else j(crust, 0.12)
        return j(white) if r < 0.08 else j(crust, 0.1) if r < 0.2 else j(hotter) if r < 0.55 else j(hot)

    def iron_skin(x, y, w, h, name):
        if name == "top":
            return molten(x, y, w, h, name)
        if w > 6 and h > 6 and x in (1, w - 2) and y % 4 == 1:
            return rivet
        if h > 8 and y in (2, h - 3):
            return j(band)
        if name != "bottom" and h > 8 and y > 3 and rnd.random() < 0.04:
            return j(rust, 0.1)
        drip = name not in ("top", "bottom") and h > 8 and y < 5 and (x * 7) % 11 == 0
        if drip:
            return j(hot if not crusted else crust)
        return j(iron if 0 < x < w - 1 and 0 < y < h - 1 else iron_dark, 0.06)

    box(0, 0, 20, 14, 20, iron_skin)
    rim = lambda x, y, w, h, name: j(band if y == 0 else iron_dark, 0.06)
    box(0, 34, 22, 3, 1, rim)
    box(84, 0, 1, 3, 20, rim)
    box(48, 34, 4, 2, 3, lambda x, y, w, h, name: molten(x, y, w, h, name) if name == "top" else j(iron_dark))
    box(0, 40, 12, 16, 8, molten)

    def head(x, y, w, h, name):
        if name == "front" and y in (3, 4) and x in (1, 2, 5, 6):
            return white if not crusted else hotter
        if name == "front" and y == 6 and 2 <= x <= 5:
            return j(crust)
        return molten(x, y, w, h, name)
    box(40, 40, 8, 8, 8, head)
    box(72, 40, 5, 16, 5, molten)
    box(92, 40, 5, 16, 5, molten)
    box(112, 40, 4, 10, 4, lambda x, y, w, h, name: j(iron if 0 < x < w - 1 else iron_dark, 0.06) if y < h - 2 else j(rivet, 0.05))
    box(64, 64, 6, 3, 6, lambda x, y, w, h, name: j(crust if not crusted else iron_dark, 0.12) if rnd.random() > 0.1 else j(hot))
    box(0, 64, 2, 2, 18, lambda x, y, w, h, name: j(iron_dark, 0.08))
    box(40, 64, 6, 4, 6, lambda x, y, w, h, name: molten(x, y, w, h, name) if name == "top" else j(iron, 0.06))
    save(img, "crucible_lord_crusted" if crusted else "crucible_lord", "entity")


def feed_valve():
    """The Crucible's feed valves (16x16 fronts, set in Fold brick): an iron plate with a spout, a wheel on it. Open,
    the spout's mouth glows with molten metal; shut, it's dark, the wheel turned a quarter."""
    for state in ("open", "closed"):
        rnd = random.Random(79)
        img = Image.new("RGBA", (16, 16))
        px = img.load()
        for x in range(16):
            for y in range(16):
                edge = x in (0, 15) or y in (0, 15)
                c = (34, 32, 36) if edge else (64, 62, 66)
                if not edge and (x, y) in ((2, 2), (13, 2), (2, 13), (13, 13)):
                    c = (120, 118, 122)
                px[x, y] = shade(c, 1 + rnd.uniform(-0.07, 0.07))
        for x in range(5, 11):
            for y in range(8, 14):
                mouth = 6 <= x <= 9 and 9 <= y <= 12
                if state == "open":
                    c = (255, 220, 120) if mouth and 7 <= x <= 8 and 10 <= y <= 11 else (240, 120, 30) if mouth else (40, 36, 38)
                else:
                    c = (24, 22, 24) if mouth else (40, 36, 38)
                px[x, y] = shade(c, 1 + rnd.uniform(-0.05, 0.05))
        wheel = (170, 60, 40) if state == "open" else (110, 64, 50)
        cx, cy = 7.5, 5.0
        for x in range(16):
            for y in range(10):
                d = math.hypot(x - cx, y - cy)
                spoke = (abs(x - cx) < 0.6 or abs(y - cy) < 0.6) if state == "open" else abs(abs(x - cx) - abs(y - cy)) < 0.8
                if 2.6 <= d <= 3.6 or (d < 2.6 and spoke):
                    px[x, y] = shade(wheel, 1 + rnd.uniform(-0.08, 0.08))
        save(img, "feed_valve_" + state)
        if state == "open":
            # Called (the Crucible Lord's trial): a numeral, I to IV, blazing over the wheel.
            numerals = {1: [7], 2: [6, 9], 3: [5, 7, 9], 4: [5, 6, 8, 10]}
            for n, columns in numerals.items():
                called = img.copy()
                cpx = called.load()
                for x in range(3, 13):
                    for y in range(1, 9):
                        cpx[x, y] = shade((90, 40, 20), 1 + rnd.uniform(-0.05, 0.05))
                for x in columns:
                    for y in range(2, 8):
                        if n == 4 and x in (8, 10):
                            # The V: two strokes meeting at the foot.
                            vx = 8 + (y - 2) // 3 if x == 8 else 10 - (y - 2) // 3
                            cpx[vx, y] = shade((255, 240, 170), 1.0)
                        else:
                            cpx[x, y] = shade((255, 240, 170), 1.0)
                save(called, "feed_valve_call_%d" % n)


def menu_art():
    """The pack's key art behind the menus a FancyMenu layout doesn't reach (client/MenuArt): the loading screen's
    image, config/fml/eternal-blade-2-loading.png, scaled to 1280x720. Change that image, not this copy."""
    art = Image.open(os.path.join(os.path.dirname(__file__), "../../config/fml/eternal-blade-2-loading.png")).convert("RGB")
    save(art.resize((1280, 720), Image.LANCZOS), "menu_art", "gui")


def glow():
    """The Glow's blocks: fused ash, ash melted to a pale greenish glass, crazed with fine cracks; glow crystal, a pale
    green crystal that light shows through (its texture's part-clear pixels make it draw translucent), brighter at
    its facets' edges; and a glow shard, a few slivers of the same crystal standing up out of the ground."""
    rnd = random.Random(83)
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            px[x, y] = shade((196, 208, 196), 1 + rnd.uniform(-0.05, 0.05))
    # Crazing: a few random walks of darker, greener lines, a glint along some.
    for _ in range(5):
        x, y = rnd.randrange(16), rnd.randrange(16)
        for _ in range(rnd.randrange(6, 14)):
            px[x, y] = shade((150, 172, 156), 1 + rnd.uniform(-0.05, 0.05))
            if rnd.random() < 0.25:
                px[(x + 1) % 16, y] = (232, 244, 232, 255)
            x = (x + rnd.choice((-1, 0, 1))) % 16
            y = (y + rnd.choice((0, 1))) % 16
    save(img, "fused_ash")

    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            edge = x in (0, 15) or y in (0, 15)
            facet = (x + y) % 11 == 0 or (x - y) % 13 == 0
            if edge:
                c, a = (214, 255, 222), 235
            elif facet:
                c, a = (176, 246, 196), 200
            else:
                c, a = (110, 222, 156), 150
            v = 1 + rnd.uniform(-0.06, 0.06)
            px[x, y] = shade(c, v)[:3] + (a,)
    save(img, "glow_crystal")

    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for base, top, lean in ((4, 4, -1), (8, 1, 0), (11, 6, 1)):
        for y in range(top, 16):
            x = base + (lean * (16 - y)) // 6
            for dx in (0, 1):
                if y == top and dx == 1:
                    continue
                c = (214, 255, 222) if dx == 0 else (110, 222, 156)
                px[x + dx, y] = shade(c, 1 + rnd.uniform(-0.05, 0.05))
    save(img, "glow_shard")


def glow_sickness_icon():
    """The Glow sickness effect's icon (18x18): a crystal shard giving off rays of pale green light."""
    img = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    px = img.load()
    bright, mid, dark = (214, 255, 222), (110, 222, 156), (46, 120, 82)
    for y in range(4, 15):
        half = 1 if y < 7 or y > 12 else 2
        for x in range(9 - half, 9 + half):
            px[x, y] = (bright if x == 9 - half else mid) + (255,)
    px[8, 3] = bright + (255,)
    for x0, y0, dx, dy in ((4, 4, -1, -1), (13, 4, 1, -1), (3, 10, -1, 0), (14, 10, 1, 0), (5, 15, -1, 1), (12, 15, 1, 1)):
        for k in range(2):
            px[x0 + dx * k, y0 + dy * k] = (mid if k == 0 else dark) + (255,)
    save(img, "glow_sickness", "mob_effect")


def gardener():
    """The Gardener (128x128), on client/GardenerModel's boxes: a body of woven withies, pale and dark strands
    crossing, green vine wound through; a crystal heart glowing pale green in its chest; a hood like a closed bud,
    green-grey petals overlapping, a slit of light for eyes; a ruff of pink-white petals; a flower on each shoulder;
    long wicker arms and legs, roots splayed at the feet; a hook of dark iron on an ash-pale haft."""
    rnd = random.Random(89)
    withy, withy_dark, vine, vine_dark = (150, 118, 78), (92, 68, 44), (86, 130, 66), (52, 88, 44)
    petal, petal_dark, bud, bud_dark = (236, 196, 210), (196, 140, 168), (120, 150, 112), (78, 104, 74)
    crystal, glow, iron, iron_dark, haft = (110, 222, 156), (214, 255, 222), (70, 72, 78), (40, 40, 46), (196, 184, 160)
    img = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    px = img.load()

    def faces(u, v, w, h, d):
        return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
                "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}

    def box(u, v, w, h, d, paint):
        for name, (x0, y0, fw, fh) in faces(u, v, w, h, d).items():
            for x in range(x0, x0 + fw):
                for y in range(y0, y0 + fh):
                    px[x, y] = paint(x - x0, y - y0, fw, fh, name) + (255,)

    def j(c, a=0.07):
        return shade(c, 1 + rnd.uniform(-a, a))[:3]

    # Woven withies: strands crossing on the diagonal, a vine wound through now and then.
    def wicker(x, y, w, h, name):
        if (x + 2 * y) % 9 == 0 and rnd.random() < 0.8:
            return j(vine if rnd.random() < 0.7 else vine_dark)
        strand = ((x + y) // 2) % 2 == 0
        return j(withy if strand else withy_dark, 0.1)

    box(0, 0, 10, 16, 6, wicker)
    box(36, 0, 4, 4, 1, lambda x, y, w, h, n: glow if 1 <= x <= 2 and 1 <= y <= 2 else crystal)
    def ruff(x, y, w, h, name):
        return j(petal if (x * 3 + y) % 4 else petal_dark)
    box(32, 24, 10, 3, 10, ruff)
    def head(x, y, w, h, name):
        if name == "front" and y == 5 and 1 <= x <= 6:
            return glow if 2 <= x <= 5 else crystal
        overlap = (y + (x // 3) * 2) % 4 == 0
        return j(bud_dark if overlap else bud)
    box(0, 24, 8, 10, 8, head)
    box(0, 44, 4, 18, 4, wicker)
    box(16, 44, 4, 18, 4, wicker)
    box(32, 44, 5, 20, 5, wicker)
    box(52, 44, 5, 20, 5, wicker)
    box(72, 44, 4, 4, 4, lambda x, y, w, h, n: (255, 236, 150) if (x, y) in ((1, 1), (2, 2)) else j(petal if (x + y) % 2 else petal_dark))
    box(88, 44, 7, 2, 7, lambda x, y, w, h, n: j(withy_dark if (x + y) % 3 else vine_dark, 0.1))
    box(0, 70, 2, 2, 26, lambda x, y, w, h, n: j(haft, 0.06))
    def blade(x, y, w, h, name):
        edge = (name in ("front", "back") and (x == 0 or y == h - 1)) or name == "bottom"
        return (200, 204, 210) if edge else j(iron if y > 1 else iron_dark)
    box(60, 70, 1, 8, 6, blade)
    save(img, "gardener", "entity")

    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    stems = [(3, 15, 1), (7, 15, -1), (10, 15, 1), (13, 15, -1), (5, 15, 0), (11, 15, 0)]
    for x0, y0, lean in stems:
        x = x0
        for y in range(y0, 3 + rnd.randrange(4), -1):
            if 0 <= x < 16:
                px[x, y] = j(vine_dark if y % 3 else vine) + (255,)
                if y % 3 == 0:
                    tx = x + (1 if (x + y) % 2 else -1)
                    if 0 <= tx < 16:
                        px[tx, y] = (176, 246, 196, 255)
            if y % 4 == 0:
                x += lean
    save(img, "thornbriar")


def beastmaster():
    """The Beastmaster (128x128), on client/BeastmasterModel's boxes: a leather jerkin, stitched and studded, under a
    mantle of shaggy grey-brown fur; a wolf's skull for a helm, bone-white and cracked, dark eye sockets with a glint of
    amber, curling horns of dark horn; thick arms bound in leather; fur leggings; a whip of plaited dark leather."""
    rnd = random.Random(97)
    leather, leather_dark, stitch, stud = (110, 74, 48), (72, 46, 30), (170, 140, 96), (150, 150, 156)
    fur, fur_dark, fur_light = (112, 100, 86), (70, 62, 54), (150, 138, 120)
    bone, bone_dark, horn, horn_dark, amber = (226, 218, 196), (170, 160, 136), (66, 56, 48), (40, 34, 30), (236, 168, 60)
    img = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    px = img.load()

    def faces(u, v, w, h, d):
        return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
                "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}

    def box(u, v, w, h, d, paint):
        for name, (x0, y0, fw, fh) in faces(u, v, w, h, d).items():
            for x in range(x0, x0 + fw):
                for y in range(y0, y0 + fh):
                    px[x, y] = paint(x - x0, y - y0, fw, fh, name) + (255,)

    def j(c, a=0.07):
        return shade(c, 1 + rnd.uniform(-a, a))[:3]

    def jerkin(x, y, w, h, name):
        if name == "front" and x in (w // 2 - 1, w // 2) and y % 3 == 1:
            return stud
        if x in (0, w - 1) or y == h - 1:
            return stitch if (x + y) % 2 else leather_dark
        if y in (h // 2, h // 2 + 1):
            return j(leather_dark)
        return j(leather)

    def shag(x, y, w, h, name):
        r = rnd.random()
        streak = (x * 3 + y * 2) % 5 == 0
        return j(fur_light if r < 0.15 else fur_dark if streak or r < 0.35 else fur, 0.1)

    box(0, 0, 18, 18, 12, jerkin)
    box(0, 100, 22, 8, 14, shag)
    def skull(x, y, w, h, name):
        if name == "front":
            if y in (3, 4) and x in (2, 3, 6, 7):
                return amber if (x in (3, 6) and y == 3) else (20, 16, 14)
            if (x + 2 * y) % 7 == 0 and y > 1:
                return bone_dark
        return j(bone if (x + y) % 5 else bone_dark, 0.05)
    box(0, 30, 10, 9, 10, skull)
    def snout(x, y, w, h, name):
        if name == "front" and y >= h - 2 and x % 2 == 0:
            return (245, 240, 228)
        if name == "front" and y == 1 and x in (1, 4):
            return (20, 16, 14)
        return j(bone, 0.05)
    box(40, 30, 6, 5, 5, snout)
    box(64, 30, 6, 2, 2, lambda x, y, w, h, n: j(horn if x % 2 else horn_dark))
    box(80, 30, 2, 5, 2, lambda x, y, w, h, n: j(horn if y % 2 else horn_dark))
    def arm(x, y, w, h, name):
        if y < 6:
            return shag(x, y, w, h, name)
        if (y - 6) % 4 == 0:
            return stitch
        return j(leather_dark if (x + y) % 3 == 0 else leather)
    box(0, 50, 6, 18, 6, arm)
    box(24, 50, 6, 18, 6, arm)
    box(48, 50, 2, 2, 6, lambda x, y, w, h, n: j(leather_dark))
    box(64, 50, 1, 12, 1, lambda x, y, w, h, n: (60, 40, 28) if y % 2 else (40, 26, 18))
    def leg(x, y, w, h, name):
        if y >= h - 3:
            return j(leather_dark)
        return shag(x, y, w, h, name)
    box(0, 76, 7, 16, 7, leg)
    box(28, 76, 7, 16, 7, leg)
    save(img, "beastmaster", "entity")


def sentry():
    """The Bastion's sentries (16x16, fold/SentryBlock): a box of dark riveted iron; its front a plate with the
    bolt-thrower's slit across it and an eye over it, red while it's Entropy's and blue once turned; its top the
    thrower's limbs and string."""
    rnd = random.Random(103)
    iron, iron_dark, rivet = (70, 72, 80), (40, 42, 48), (130, 132, 140)

    def plate(px, edge=True):
        for x in range(16):
            for y in range(16):
                rim = edge and (x in (0, 15) or y in (0, 15))
                c = iron_dark if rim else iron
                if not rim and (x, y) in ((2, 2), (13, 2), (2, 13), (13, 13)):
                    c = rivet
                px[x, y] = shade(c, 1 + rnd.uniform(-0.07, 0.07))

    for state, eye, glow in (("entropy", (220, 40, 30), (255, 140, 90)), ("turned", (40, 120, 230), (150, 220, 255))):
        img = Image.new("RGBA", (16, 16))
        px = img.load()
        plate(px)
        for x in range(3, 13):
            for y in (9, 10):
                px[x, y] = shade((14, 12, 14), 1 + rnd.uniform(-0.05, 0.05))
        for x in range(2, 14):
            px[x, 8] = shade(iron_dark, 1.0)
            px[x, 11] = shade(iron_dark, 1.0)
        for x in range(6, 10):
            for y in range(4, 7):
                px[x, y] = glow if (x in (7, 8) and y == 5) else eye
        save(img, "sentry_front_" + state)
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    plate(px)
    for y in range(4, 12, 3):
        for x in range(1, 15):
            if (x + y) % 5:
                px[x, y] = shade(iron_dark, 1 + rnd.uniform(-0.05, 0.05))
    save(img, "sentry_side")
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    plate(px)
    wood, string = (96, 70, 46), (200, 196, 180)
    for x in range(1, 15):
        bend = int(round(abs(x - 7.5) ** 2 / 14))
        px[x, 4 + bend] = shade(wood, 1 + rnd.uniform(-0.08, 0.08))
        px[x, 5 + bend] = shade(wood, 0.8)
    for x in range(2, 14):
        px[x, 9] = string
    for y in range(4, 15):
        px[7, y] = shade(wood, 0.9)
        px[8, y] = shade(wood, 1.0)
    save(img, "sentry_top")


def siegebreaker():
    """The Siegebreaker (128x128), on client/SiegebreakerModel's boxes: riveted iron plate, darkened and streaked with
    rust, its seams picked out; Entropy's sigil in dull red on its chest and shield; a shut helm, its visor slit glowing
    red; banded legs; a mortar tube of blackened iron; the hammer's haft of iron-shod oak and its ram head."""
    rnd = random.Random(107)
    iron, iron_dark, iron_light, rust, rivet = (86, 88, 96), (50, 52, 58), (120, 122, 130), (118, 72, 44), (150, 152, 160)
    sigil, glow, glow_hot, oak = (150, 40, 36), (230, 50, 30), (255, 170, 110), (92, 66, 42)
    img = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    px = img.load()

    def faces(u, v, w, h, d):
        return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
                "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}

    def box(u, v, w, h, d, paint):
        for name, (x0, y0, fw, fh) in faces(u, v, w, h, d).items():
            for x in range(x0, x0 + fw):
                for y in range(y0, y0 + fh):
                    px[x, y] = paint(x - x0, y - y0, fw, fh, name) + (255,)

    def j(c, a=0.07):
        return shade(c, 1 + rnd.uniform(-a, a))[:3]

    def plate(x, y, w, h, name, rows=6):
        if x in (0, w - 1) or y in (0, h - 1):
            return j(iron_dark)
        if y % rows == 0:
            return rivet if x % 3 == 1 else j(iron_dark)
        r = rnd.random()
        if r < 0.06:
            return j(rust, 0.12)
        streak = (x * 7 + y * 3) % 11 == 0 and y % rows > rows // 2
        return j(rust if streak else iron if r > 0.2 else iron_light, 0.08)

    def ring_sigil(x, y, w, h, cx, cy, r):
        d = math.hypot(x - cx, y - cy)
        return (r - 1.0 <= d <= r) or (abs((x - cx) - (y - cy)) < 0.8 and d < r)

    def torso(x, y, w, h, name):
        if name == "front" and ring_sigil(x, y, w, h, w / 2 - 0.5, h / 2 - 1, 4.5):
            return j(sigil, 0.06)
        return plate(x, y, w, h, name, 5)

    box(0, 0, 22, 20, 14, torso)

    def helm(x, y, w, h, name):
        if name == "front" and y in (4, 5) and 1 <= x <= w - 2:
            return glow_hot if (y == 4 and x in (3, 6)) else glow
        if name == "front" and x in (w // 2 - 1, w // 2) and y > 5:
            return j(iron_dark)
        if name == "top" and x in (w // 2 - 1, w // 2):
            return j(sigil, 0.05)
        return plate(x, y, w, h, name, 4)

    box(76, 0, 10, 11, 10, helm)
    box(0, 36, 8, 20, 8, lambda x, y, w, h, n: j(iron_dark) if y % 5 == 4 else plate(x, y, w, h, n, 5))
    box(32, 36, 8, 18, 8, lambda x, y, w, h, n: j(iron_dark) if y % 5 == 4 else plate(x, y, w, h, n, 5))

    def shield(x, y, w, h, name):
        if name == "front":
            if x in (0, 1, w - 2, w - 1) or y in (0, 1, h - 2, h - 1):
                return rivet if (x + y) % 4 == 0 else j(iron_dark)
            if ring_sigil(x, y, w, h, w / 2 - 0.5, h / 2 - 2, 7.5):
                return j(sigil, 0.06)
            if y % 8 == 0:
                return j(iron_dark)
            return j(iron if rnd.random() > 0.08 else rust, 0.08)
        return j(iron_dark)

    box(64, 36, 26, 32, 2, shield)
    box(0, 72, 8, 14, 8, lambda x, y, w, h, n: j(iron_dark) if y in (5, 6) else plate(x, y, w, h, n, 4))
    box(32, 72, 8, 14, 8, lambda x, y, w, h, n: j(iron_dark) if y in (5, 6) else plate(x, y, w, h, n, 4))
    box(0, 96, 2, 2, 16, lambda x, y, w, h, n: j(iron_dark) if x % 5 == 0 else j(oak, 0.1))
    box(40, 96, 8, 8, 8, lambda x, y, w, h, n: (j(iron_light) if n == "front" and (x + y) % 3 == 0 else plate(x, y, w, h, n, 3)))

    def tube(x, y, w, h, name):
        if name == "top":
            return (16, 14, 14) if 1 <= x <= w - 2 and 1 <= y <= h - 2 else j(iron_dark)
        return j(iron_dark if y % 4 else rivet, 0.06)

    box(76, 72, 6, 12, 6, tube)
    box(76, 96, 10, 5, 10, lambda x, y, w, h, n: plate(x, y, w, h, n, 3))
    save(img, "siegebreaker", "entity")


def wayfinder(echo=False):
    """The Wayfinder (128x128), on client/WayfinderModel's boxes: a long robe of dusk blue, trimmed in faded gold, a
    darker cloak down its back, a leather satchel; a deep hood, open in front on a face of shadow with two pale lights
    for eyes; long sleeves; a staff of banded dark wood with a lantern at its head, its glass alight with a cold flame.
    An echo (wayfinder_echo) is the same in every way but that its lantern is dark."""
    rnd = random.Random(109)
    robe, robe_dark, trim, cloak = (54, 60, 82), (38, 42, 58), (176, 150, 92), (32, 36, 50)
    shadow, eye, leather, wood, band = (10, 10, 14), (170, 245, 235), (104, 72, 46), (82, 60, 40), (120, 118, 110)
    glass = (30, 38, 42) if echo else (150, 240, 228)
    glass_hot = (40, 50, 54) if echo else (230, 255, 250)
    img = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    px = img.load()

    def faces(u, v, w, h, d):
        return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
                "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}

    def box(u, v, w, h, d, paint):
        for name, (x0, y0, fw, fh) in faces(u, v, w, h, d).items():
            for x in range(x0, x0 + fw):
                for y in range(y0, y0 + fh):
                    c = paint(x - x0, y - y0, fw, fh, name)
                    px[x, y] = c if len(c) == 4 else c + (255,)

    def j(c, a=0.06):
        return shade(c, 1 + rnd.uniform(-a, a))[:3]

    def cloth(x, y, w, h, name, base=robe):
        fold = (x * 5 + y) % 9 == 0
        return j(robe_dark if fold else base, 0.05)

    def skirt(x, y, w, h, name):
        if y >= h - 2 and name not in ("top", "bottom"):
            return trim if (x + y) % 2 else j(robe_dark)
        if name == "front" and x in (w // 2 - 1, w // 2):
            return j(trim, 0.08)
        return cloth(x, y, w, h, name)

    box(0, 0, 12, 14, 8, skirt)

    def torso(x, y, w, h, name):
        if name == "front":
            if x in (w // 2 - 1, w // 2):
                return j(trim, 0.08)
            if y == 6 and 2 <= x <= w - 3:
                return j(leather)
        return cloth(x, y, w, h, name)

    box(44, 0, 10, 12, 6, torso)
    box(80, 0, 12, 24, 1, lambda x, y, w, h, n: (trim if (x + y) % 2 else j(cloak)) if y >= h - 1 else j(cloak if (x * 3 + y) % 7 else robe_dark, 0.05))
    box(84, 42, 3, 5, 5, lambda x, y, w, h, n: j(leather if y else band))

    def face(x, y, w, h, name):
        if name == "front" and y == 4 and x in (2, 5):
            return eye
        return j(shadow, 0.1)

    box(0, 24, 8, 8, 8, face)

    def hood(x, y, w, h, name):
        if name == "front" and 1 <= x <= w - 2 and y >= 2:
            return (0, 0, 0, 0)
        if name == "bottom":
            return (0, 0, 0, 0)
        if name == "front" and (x in (0, w - 1) or y in (0, 1)):
            return j(trim, 0.08) if y == 1 or x in (0, w - 1) else j(robe_dark)
        return cloth(x, y, w, h, name, robe_dark)

    box(32, 24, 8, 8, 8, hood)

    def sleeve(x, y, w, h, name):
        if y >= h - 2:
            return trim if (x + y) % 2 else j(robe_dark)
        if y >= h - 4 and name == "bottom":
            return j((150, 140, 130))
        return cloth(x, y, w, h, name)

    box(0, 42, 5, 13, 5, sleeve)
    box(24, 42, 5, 13, 5, sleeve)
    box(48, 42, 2, 34, 2, lambda x, y, w, h, n: j(band) if y % 9 == 0 else j(wood, 0.1))

    def lantern(x, y, w, h, name):
        if name in ("top", "bottom"):
            return j((40, 40, 44))
        if x in (0, w - 1) or y in (0, h - 1):
            return j((44, 44, 48))
        return glass_hot if (x, y) == (2, 2) else glass

    box(60, 42, 5, 5, 5, lantern)
    save(img, "wayfinder_echo" if echo else "wayfinder", "entity")


def seam():
    """The Seam's blocks: seamstone, the Fold's wall, near-black glassy stone with a violet cast, flecked, crossed by
    a few hair-fine seams of pale light; and the rift (animated, 16 frames), a crack in that wall with home glimpsed
    through it: blue sky paling to the horizon, white clouds drifting across, a sun, green hills below."""
    rnd = random.Random(113)
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            c = (30, 22, 38) if rnd.random() > 0.12 else (46, 36, 58)
            px[x, y] = shade(c, 1 + rnd.uniform(-0.08, 0.08))
    x, y = rnd.randint(0, 15), 0
    while y < 16:
        px[x % 16, y] = (186, 164, 230)
        if rnd.random() < 0.3 and y + 1 < 16:
            px[x % 16, y + 1] = (120, 100, 170)
        x += rnd.choice((-1, 0, 1))
        y += 1
    for _ in range(5):
        px[rnd.randint(0, 15), rnd.randint(0, 15)] = (90, 76, 120)
    save(img, "seamstone")
    frames = 16
    sheet = Image.new("RGBA", (16, 16 * frames))
    clouds = [(rnd.randint(0, 15), rnd.randint(1, 6), rnd.randint(3, 6)) for _ in range(4)]
    hills = [9 + int(round(2 * math.sin(x / 16 * 2 * math.pi) + 1.2 * math.sin(x / 16 * 6 * math.pi + 1))) for x in range(16)]
    for f in range(frames):
        px = sheet.load()
        for x in range(16):
            for y in range(16):
                t = y / 15
                c = (int(96 + 120 * t), int(160 + 70 * t), 255)
                if math.hypot(x - 12, y - 3) < 1.8:
                    c = (255, 250, 210)
                for cx, cy, cw in clouds:
                    dx = (x - cx - f) % 16
                    if dx < cw and abs(y - cy) <= (1 if dx in (0, cw - 1) else 1.5):
                        c = (250, 252, 255) if y <= cy else (226, 232, 244)
                if y >= hills[x]:
                    depth = y - hills[x]
                    c = (110, 186, 80) if depth == 0 else (78, 150, 56) if depth < 3 else (60, 122, 44)
                px[x, y + 16 * f] = c + (255,)
    save(sheet, "rift")
    with open(os.path.join(TEXTURES, "block", "rift.png.mcmeta"), "w") as fh:
        fh.write('{\n  "animation": {\n    "frametime": 6,\n    "interpolate": true\n  }\n}\n')


def herald(silent=False):
    """The Herald (128x128), on client/HeraldModel's boxes: pale ash-white robes, frayed, darker at their folds and
    tattered edges, faint violet runes down their front; a light burning violet-white in its chest; a smooth grey mask
    with a slit of the same light across it; dark antenna spines with lit tips; long pale arms; two violet ribbons
    marked with runes. Struck dumb (herald_silent), its chest, slit and tips are dark."""
    rnd = random.Random(127)
    robe, robe_dark, edge, rune = (204, 200, 192), (150, 146, 140), (110, 106, 102), (150, 110, 220)
    mask, metal, ribbon = (170, 168, 172), (52, 50, 60), (100, 60, 150)
    light = (60, 56, 64) if silent else (236, 220, 255)
    glow = (40, 38, 46) if silent else (180, 140, 255)
    img = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    px = img.load()

    def faces(u, v, w, h, d):
        return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
                "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}

    def box(u, v, w, h, d, paint):
        for name, (x0, y0, fw, fh) in faces(u, v, w, h, d).items():
            for x in range(x0, x0 + fw):
                for y in range(y0, y0 + fh):
                    c = paint(x - x0, y - y0, fw, fh, name)
                    px[x, y] = c if len(c) == 4 else c + (255,)

    def j(c, a=0.05):
        return shade(c, 1 + rnd.uniform(-a, a))[:3]

    def cloth(x, y, w, h, name, frayed=False):
        if frayed and y >= h - 2 and (x * 3 + y) % 4 == 0:
            return (0, 0, 0, 0)
        if frayed and y >= h - 2:
            return j(edge)
        if name == "front" and x == w // 2 and y % 3 == 1:
            return j(rune, 0.08)
        return j(robe_dark if (x * 5 + y * 2) % 9 == 0 else robe)

    box(0, 0, 10, 14, 6, lambda x, y, w, h, n: cloth(x, y, w, h, n))
    box(34, 0, 4, 4, 1, lambda x, y, w, h, n: glow if x in (0, w - 1) or y in (0, h - 1) else light)
    box(0, 22, 10, 8, 6, lambda x, y, w, h, n: cloth(x, y, w, h, n))
    box(34, 22, 7, 8, 4, lambda x, y, w, h, n: cloth(x, y, w, h, n, True))
    box(58, 22, 3, 6, 2, lambda x, y, w, h, n: cloth(x, y, w, h, n, True))

    def face(x, y, w, h, name):
        if name == "front" and y == 4 and 1 <= x <= w - 2:
            return light if 2 <= x <= w - 3 else glow
        return j(mask if (x + y) % 6 else (150, 148, 154))

    box(0, 40, 8, 8, 8, face)
    box(34, 40, 1, 7, 1, lambda x, y, w, h, n: (light if y == 0 else j(metal)) if n != "bottom" else j(metal))
    box(0, 58, 3, 16, 3, lambda x, y, w, h, n: cloth(x, y, w, h, n) if y < 12 else j(mask))
    box(14, 58, 3, 16, 3, lambda x, y, w, h, n: cloth(x, y, w, h, n) if y < 12 else j(mask))
    box(28, 58, 4, 3, 4, lambda x, y, w, h, n: j(mask))
    box(48, 40, 3, 22, 1, lambda x, y, w, h, n: (0, 0, 0, 0) if y >= h - 1 and x == 1 else (j(rune, 0.1) if y % 5 == 2 and x == 1 else j(ribbon)))
    save(img, "herald_silent" if silent else "herald", "entity")


def spire_bits():
    """The Herald's glyph (an item, only its look in flight): a rune of violet-white light, a ring crossed by strokes;
    and the Signal Spire's transmitter: a dark metal box, its front a dish of rings round a lens, dark until it's lit,
    then burning violet-white; conduits up its sides; a grille on top."""
    rnd = random.Random(131)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for x in range(16):
        for y in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            stroke = abs(x - y) < 0.8 or abs(x + y - 15) < 0.8 or abs(x - 7.5) < 0.6
            if 5.2 <= d <= 6.6 or (d < 5.2 and stroke):
                px[x, y] = (240, 226, 255, 255) if d < 2.2 or 5.6 <= d <= 6.2 else (176, 120, 255, 255)
    save(img, "glyph", "item")
    metal, metal_dark = (60, 56, 70), (34, 32, 42)
    for state in ("unlit", "lit"):
        img = Image.new("RGBA", (16, 16))
        px = img.load()
        for x in range(16):
            for y in range(16):
                d = math.hypot(x - 7.5, y - 7.5)
                c = metal_dark if x in (0, 15) or y in (0, 15) else metal
                if 2.5 < d < 6.5 and int(d * 2) % 2 == 0:
                    c = (84, 80, 96)
                if d <= 2.5:
                    c = ((250, 240, 255) if d < 1.2 else (190, 150, 255)) if state == "lit" else (20, 18, 26)
                px[x, y] = shade(c, 1 + rnd.uniform(-0.05, 0.05))
        save(img, "transmitter_front_" + state)
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            c = metal_dark if x in (0, 15) or y in (0, 15) else metal
            if x in (4, 11):
                c = (110, 80, 160)
            px[x, y] = shade(c, 1 + rnd.uniform(-0.05, 0.05))
    save(img, "transmitter_side")
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            c = metal_dark if x in (0, 15) or y in (0, 15) or y % 3 == 0 else metal
            px[x, y] = shade(c, 1 + rnd.uniform(-0.05, 0.05))
    save(img, "transmitter_top")


def box(px, u, v, w, h, d, fill):
    """Paints a model box's six faces, laid out as Minecraft unwraps a box from (u, v): fill(face, x, y, width, height)."""
    faces = {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
             "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}
    for face, (x0, y0, fw, fh) in faces.items():
        for fx in range(fw):
            for fy in range(fh):
                px[x0 + fx, y0 + fy] = fill(face, fx, fy, fw, fh)


def trial_pieces():
    """The trials' pieces: wards (a plate of Fold stone carved with a ring, gold when held) and the Stokehold's vent
    grates (embers under iron bars, steam-pale when held), the bank (a font of Fold stone round a violet well), the sun
    lamp's pedestal, a charge (a violet-gold spark) and the sun lamp, and the charge on the screen."""
    rnd = random.Random(80)
    stone, stone_dark = (44, 40, 52), (28, 25, 34)
    for lit in (False, True):
        img = Image.new("RGBA", (16, 16))
        px = img.load()
        for x in range(16):
            for y in range(16):
                d = math.hypot(x - 7.5, y - 7.5)
                c = stone_dark if x in (0, 15) or y in (0, 15) else stone
                if 4.6 < d < 6.4:
                    c = (255, 214, 110) if lit else (92, 78, 120)
                elif d < 1.8:
                    c = (255, 244, 200) if lit else (70, 60, 92)
                elif lit and d < 4.6:
                    c = (150, 120, 70)
                px[x, y] = shade(c, 1 + rnd.uniform(-0.06, 0.06))
        save(img, "ward_plate" + ("_lit" if lit else ""))
        img = Image.new("RGBA", (16, 16))
        px = img.load()
        for x in range(16):
            for y in range(16):
                if x in (0, 15) or y in (0, 15):
                    c = (58, 56, 60)
                elif x % 3 == 0:
                    c = (84, 82, 88)
                else:
                    c = (200, 210, 220) if lit else ((230, 110, 30) if rnd.random() < 0.6 else (150, 50, 20))
                px[x, y] = shade(c, 1 + rnd.uniform(-0.08, 0.08))
        save(img, "ward_vent" + ("_lit" if lit else ""))
        img = Image.new("RGBA", (16, 16))
        px = img.load()
        for x in range(16):
            for y in range(16):
                d = math.hypot(x - 7.5, y - 7.5)
                c = stone_dark if x in (0, 15) or y in (0, 15) or d > 7.2 else stone
                if d < 5.0:
                    c = (60, 30, 90) if not lit else ((200, 140, 255) if d < 2.5 else (130, 70, 200))
                elif d < 6.0:
                    c = (110, 100, 130)
                px[x, y] = shade(c, 1 + rnd.uniform(-0.06, 0.06))
        save(img, "bank_top" + ("_lit" if lit else ""))
        img = Image.new("RGBA", (16, 16))
        px = img.load()
        for x in range(16):
            for y in range(16):
                d = math.hypot(x - 7.5, y - 7.5)
                c = stone_dark if x in (0, 15) or y in (0, 15) else stone
                if 3.0 < d < 4.4:
                    c = (110, 100, 130)
                if lit and d < 3.0:
                    c = (255, 236, 150) if d < 1.8 else (240, 190, 80)
                px[x, y] = shade(c, 1 + rnd.uniform(-0.06, 0.06))
        save(img, "pedestal_top" + ("_full" if lit else "_empty"))
    for name, band in (("ward_side", (92, 78, 120)), ("bank_side", (110, 70, 160)), ("pedestal_side", (200, 160, 80))):
        img = Image.new("RGBA", (16, 16))
        px = img.load()
        for x in range(16):
            for y in range(16):
                c = stone_dark if y in (0, 15) or (y % 5 == 0 and name != "ward_side") else stone
                if y in (6, 7) and name != "ward_side":
                    c = band
                if name == "ward_side" and y >= 14:
                    c = band
                px[x, y] = shade(c, 1 + rnd.uniform(-0.06, 0.06))
        save(img, name)
    # A charge: a four-pointed spark, violet round a gold heart.
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            dx, dy = abs(x - 7.5), abs(y - 7.5)
            star = dx * dy < 2.2 and dx + dy < 7.5
            if math.hypot(dx, dy) < 2.2:
                px[x, y] = shade((255, 236, 160), 1.0)
            elif star:
                px[x, y] = shade((200, 140, 255) if dx + dy < 5 else (140, 80, 220), 1.0)
    save(img, "charge", "item")
    save(img.resize((9, 9), Image.LANCZOS), "charge", "gui/sprites/hud")
    # The sun lamp: an iron lantern with a sun burning in it.
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            if 4 <= x <= 11 and 4 <= y <= 14:
                edge = x in (4, 11) or y in (4, 14) or y == 9
                d = math.hypot(x - 7.5, y - 9)
                c = (70, 66, 74) if edge else ((255, 250, 200) if d < 1.6 else (255, 200, 70) if d < 3.2 else (230, 150, 40))
                px[x, y] = shade(c, 1 + rnd.uniform(-0.05, 0.05))
            elif 6 <= x <= 9 and 1 <= y <= 3:
                if x in (6, 9) or y == 1:
                    px[x, y] = shade((70, 66, 74), 1.0)
    save(img, "sun_lamp", "item")


def bearer():
    """A bearer, one of the Unmade: grey ash for skin, rags of darker ash, hollow violet eyes, and a spark burning in its
    chest. The zombie's layout, its limbs mirrored."""
    rnd = random.Random(81)
    img = Image.new("RGBA", (64, 64))
    px = img.load()
    skin, rag = (118, 112, 116), (62, 56, 66)

    def head(face, x, y, w, h):
        c = skin
        if face == "front" and y in (3, 4) and x in (1, 2, 5, 6):
            c = (190, 120, 255) if x in (2, 5) else (40, 20, 60)
        elif face == "front" and y == 6 and 2 <= x <= 5:
            c = (60, 52, 60)
        return shade(c, 1 + rnd.uniform(-0.1, 0.1) - (0.15 if rnd.random() < 0.08 else 0))

    def body(face, x, y, w, h):
        c = rag if y > 2 else skin
        if face == "front" and math.hypot(x - 3.5, y - 4.5) < 1.6:
            c = (255, 230, 150)
        elif face == "front" and math.hypot(x - 3.5, y - 4.5) < 2.6:
            c = (170, 110, 240)
        elif rnd.random() < 0.06:
            c = (40, 36, 44)
        return shade(c, 1 + rnd.uniform(-0.1, 0.1))

    def limb(face, x, y, w, h):
        c = skin if y < 8 else rag
        return shade(c, 1 + rnd.uniform(-0.12, 0.12))

    def legs(face, x, y, w, h):
        c = rag if y < 9 else (50, 46, 52)
        return shade(c, 1 + rnd.uniform(-0.1, 0.1))

    box(px, 0, 0, 8, 8, 8, head)
    box(px, 16, 16, 8, 12, 4, body)
    box(px, 40, 16, 4, 12, 4, limb)
    box(px, 0, 16, 4, 12, 4, legs)
    save(img, "bearer", "entity")


def stray():
    """The trials' wanderer: a pale grazer under a coat of ash, its horns charred, a brand glowing violet on each flank.
    The cow's layout."""
    rnd = random.Random(82)
    img = Image.new("RGBA", (64, 64))
    px = img.load()
    coat, pale = (168, 160, 152), (198, 192, 186)

    def fur(face, x, y, w, h):
        c = coat if rnd.random() < 0.7 else pale
        return shade(c, 1 + rnd.uniform(-0.08, 0.08))

    def head(face, x, y, w, h):
        c = coat
        if face == "front" and y == 2 and x in (1, 6):
            c = (30, 28, 30)
        return shade(c, 1 + rnd.uniform(-0.08, 0.08))

    def body(face, x, y, w, h):
        c = coat if rnd.random() < 0.7 else pale
        if face in ("left", "right") and 5 <= x <= 8 and 6 <= y <= 11:
            ring = math.hypot(x - 6.5, y - 8.5)
            if 1.0 < ring < 2.4:
                c = (180, 110, 255)
        return shade(c, 1 + rnd.uniform(-0.08, 0.08))

    def horn(face, x, y, w, h):
        return shade((40, 36, 34), 1 + rnd.uniform(-0.1, 0.1))

    def muzzle(face, x, y, w, h):
        return shade((120, 110, 106), 1 + rnd.uniform(-0.05, 0.05))

    box(px, 0, 0, 8, 8, 6, head)
    box(px, 1, 33, 6, 3, 1, muzzle)
    box(px, 22, 0, 1, 3, 1, horn)
    box(px, 18, 4, 12, 18, 10, body)
    box(px, 52, 0, 4, 6, 1, fur)
    box(px, 0, 16, 4, 12, 4, fur)
    save(img, "stray", "entity")


def clerk():
    """One of the Quartermaster's clerks: a little strongbox of dark wood banded with iron, a brass lock plate, two violet
    eyes glinting under its lid, a white quill behind it, short iron legs. Laid out as ClerkModel's boxes, 64 by 32."""
    rnd = random.Random(90)
    img = Image.new("RGBA", (64, 32))
    px = img.load()
    wood, iron, brass = (104, 70, 42), (62, 62, 68), (200, 160, 60)

    def body(face, x, y, w, h):
        c = wood
        if x in (0, w - 1) or (face in ("front", "back", "left", "right") and y == h // 2):
            c = iron
        if face == "front" and y == 1 and x in (2, 3, w - 4, w - 3):
            c = (220, 160, 255) if x in (3, w - 4) else (120, 60, 200)
        return shade(c, 1 + rnd.uniform(-0.08, 0.08))

    def plate(face, x, y, w, h):
        return shade(brass if not (face == "front" and y == 1) else (40, 30, 20), 1 + rnd.uniform(-0.05, 0.05))

    def lid(face, x, y, w, h):
        c = iron if x in (0, w - 1) or (face != "top" and face != "bottom" and y == 0) else wood
        return shade(c, 1 + rnd.uniform(-0.08, 0.08))

    def quill(face, x, y, w, h):
        if y >= h - 2:
            return shade((40, 34, 30), 1.0)
        return shade((236, 232, 224) if (x + y) % 3 else (200, 196, 190), 1 + rnd.uniform(-0.04, 0.04))

    def leg(face, x, y, w, h):
        return shade(iron, 1 + rnd.uniform(-0.1, 0.1))

    box(px, 0, 0, 10, 8, 8, body)
    box(px, 36, 0, 2, 3, 1, plate)
    box(px, 0, 16, 10, 3, 8, lid)
    box(px, 36, 16, 1, 9, 3, quill)
    box(px, 46, 0, 2, 4, 2, leg)
    box(px, 46, 6, 2, 4, 2, leg)
    save(img, "clerk", "entity")

    # The quill in flight.
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for i in range(2, 14):
        for w in range(-2, 3):
            x, y = i + (w if w < 0 else 0), 15 - i + (w if w > 0 else 0)
            if 0 <= x < 16 and 0 <= y < 16 and abs(w) <= (2 if i < 11 else 1):
                px[x, y] = shade((236, 232, 224) if w else (180, 176, 170), 1 + rnd.uniform(-0.04, 0.04))
    for i in range(0, 3):
        px[i, 15 - i] = shade((40, 34, 30), 1.0)
    save(img, "quill", "item")

    # The Hoard's ledger stands: an open ledger on a desk of dark wood, its pages ruled; lit, the ruling glows gold.
    for lit in (False, True):
        img = Image.new("RGBA", (16, 16))
        px = img.load()
        for x in range(16):
            for y in range(16):
                c = (70, 46, 28)
                if 2 <= x <= 13 and 3 <= y <= 12:
                    c = (120, 30, 30) if x in (2, 13) or y in (3, 12) else (232, 222, 196)
                    if x in (7, 8) and 3 < y < 12:
                        c = (150, 130, 100)
                    elif 3 < y < 12 and y % 2 == 0 and x not in (2, 13):
                        c = (240, 190, 70) if lit else (150, 140, 120)
                px[x, y] = shade(c, 1 + rnd.uniform(-0.05, 0.05))
        save(img, "ledger_top" + ("_lit" if lit else ""))
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            c = (70, 46, 28)
            if y in (0, 15) or x in (0, 15):
                c = (180, 140, 60)
            elif y % 4 == 0:
                c = (56, 36, 22)
            px[x, y] = shade(c, 1 + rnd.uniform(-0.06, 0.06))
    save(img, "ledger_side")


def rivets():
    """The Drowned Smith's rivets, in four stages as they heat: a plate of dark iron round a stud, the seam between
    them and the stud's head glowing from dull red through orange to white-hot."""
    rnd = random.Random(91)
    heat = [(150, 40, 20), (220, 90, 20), (255, 170, 50), (255, 245, 200)]
    for stage, glow in enumerate(heat):
        img = Image.new("RGBA", (16, 16))
        px = img.load()
        for x in range(16):
            for y in range(16):
                d = math.hypot(x - 7.5, y - 7.5)
                c = (52, 50, 56)
                if d > 7.0:
                    c = (36, 34, 38)
                elif 3.4 < d < 4.6:
                    c = glow
                elif 5.6 < d < 6.2 and stage >= 2:
                    c = shade(glow, 0.6)[:3]
                px[x, y] = shade(c, 1 + rnd.uniform(-0.06, 0.06))
        save(img, "rivet_%d" % stage)
        img = Image.new("RGBA", (16, 16))
        px = img.load()
        for x in range(16):
            for y in range(16):
                d = math.hypot(x - 7.5, y - 7.5)
                c = shade(glow, 0.85 + 0.15 * (1 - min(1.0, d / 8)))[:3] if stage >= 1 else (90, 80, 80)
                if stage == 0 and d < 3:
                    c = glow
                px[x, y] = shade(c, 1 + rnd.uniform(-0.05, 0.05))
        save(img, "rivet_stud_%d" % stage)


def branded_stag():
    """The Beastmaster's branded stags: Gale stock, a dark storm-grey coat paling at the belly, horns of pale bone, and
    the Beastmaster's brand burning on each flank, a ring of fire round a bar. The cow's layout."""
    rnd = random.Random(92)
    img = Image.new("RGBA", (64, 64))
    px = img.load()
    coat, pale = (92, 88, 96), (150, 144, 140)

    def fur(face, x, y, w, h):
        c = coat if face != "bottom" else pale
        return shade(c, 1 + rnd.uniform(-0.1, 0.1))

    def head(face, x, y, w, h):
        c = coat
        if face == "front" and y == 2 and x in (1, 6):
            c = (230, 150, 40)
        return shade(c, 1 + rnd.uniform(-0.08, 0.08))

    def body(face, x, y, w, h):
        c = pale if face == "bottom" else coat
        if face in ("left", "right"):
            ring = math.hypot(x - 6.5, y - 8.5)
            if 1.6 < ring < 2.8 or (abs(x - 6.5) < 0.6 and abs(y - 8.5) < 2.6):
                c = (255, 140, 40) if ring < 2.3 else (220, 70, 20)
        return shade(c, 1 + rnd.uniform(-0.08, 0.08))

    def horn(face, x, y, w, h):
        return shade((226, 218, 196), 1 + rnd.uniform(-0.06, 0.06))

    def muzzle(face, x, y, w, h):
        return shade((60, 54, 56), 1 + rnd.uniform(-0.05, 0.05))

    box(px, 0, 0, 8, 8, 6, head)
    box(px, 1, 33, 6, 3, 1, muzzle)
    box(px, 22, 0, 1, 3, 1, horn)
    box(px, 18, 4, 12, 18, 10, body)
    box(px, 52, 0, 4, 6, 1, fur)
    box(px, 0, 16, 4, 12, 4, fur)
    save(img, "branded_stag", "entity")


# The Wayfinder's six runes (its trial: the stops), one for each way-pillar's ward: strokes on a 16-pixel grid.
WAY_RUNES = [
    [((8, 2), (8, 13)), ((8, 2), (12, 6)), ((8, 7), (12, 11))],     # a stave with two branches
    [((3, 13), (8, 2)), ((8, 2), (13, 13)), ((5, 9), (11, 9))],     # a peak, barred
    [((3, 3), (13, 13)), ((13, 3), (3, 13)), ((8, 2), (8, 6))],     # a cross, crowned
    [((4, 2), (4, 13)), ((12, 2), (12, 13)), ((4, 2), (12, 13))],   # two staves, a slash between
    [((8, 2), (3, 8)), ((3, 8), (8, 13)), ((8, 13), (13, 8)), ((13, 8), (8, 2))],  # a diamond
    [((3, 4), (13, 4)), ((8, 4), (8, 13)), ((4, 13), (12, 13))],    # a lintel on a post
]


def rune_strokes(px, strokes, color, ox=0, oy=0):
    for (x0, y0), (x1, y1) in strokes:
        n = max(abs(x1 - x0), abs(y1 - y0)) * 2 + 1
        for i in range(n):
            t = i / (n - 1)
            px[round(x0 + (x1 - x0) * t) + ox, round(y0 + (y1 - y0) * t) + oy] = color


def way_runes():
    """The Wayfinder's runes: each way-pillar's ward, a plate of Fold stone with its rune cut in it (gold when held),
    and the rune as it burns over the Wayfinder's lantern when it calls a stop, an item drawn in the air."""
    rnd = random.Random(93)
    stone, stone_dark = (44, 40, 52), (28, 25, 34)
    for n, strokes in enumerate(WAY_RUNES, 1):
        for lit in (False, True):
            img = Image.new("RGBA", (16, 16))
            px = img.load()
            for x in range(16):
                for y in range(16):
                    c = stone_dark if x in (0, 15) or y in (0, 15) else stone
                    if lit and 0 < x < 15 and 0 < y < 15:
                        c = (110, 96, 70)
                    px[x, y] = shade(c, 1 + rnd.uniform(-0.06, 0.06))
            rune_strokes(px, strokes, (255, 214, 110) if lit else (140, 170, 230))
            save(img, "ward_rune_%d" % n + ("_lit" if lit else ""))
        img = Image.new("RGBA", (16, 16))
        px = img.load()
        for dx, dy in ((-1, 0), (1, 0), (0, -1), (0, 1)):
            rune_strokes(px, [((max(0, min(15, a + dx)), max(0, min(15, b + dy))), (max(0, min(15, c + dx)), max(0, min(15, d + dy))))
                              for (a, b), (c, d) in strokes], (30, 110, 255, 255))
        rune_strokes(px, strokes, (235, 250, 255, 255))
        save(img, "way_rune_%d" % n, "item")


CORE_COLORS = {
    "stoker": (255, 120, 40), "quartermaster": (230, 190, 70), "smith": (60, 200, 190), "crucible_lord": (210, 50, 40),
    "gardener": (110, 210, 90), "beastmaster": (200, 140, 70), "siegebreaker": (170, 70, 70), "wayfinder": (140, 200, 255),
    "herald": (190, 110, 255),
}


def cores():
    """Each general's Core (vault/General): a shard of Entropy, a faceted crystal heart in its general's colour, a dark
    flaw at its middle; and the Core lock, a vault's door: a slab of dark iron with a socket ringed in gold."""
    rnd = random.Random(94)
    for name, color in CORE_COLORS.items():
        img = Image.new("RGBA", (16, 16))
        px = img.load()
        for x in range(16):
            for y in range(16):
                # A diamond, taller than wide, faceted down its middle.
                d = abs(x - 7.5) / 5.5 + abs(y - 7.5) / 7.0
                if d > 1.0:
                    continue
                c = color
                if d > 0.82:
                    c = shade(color, 0.45)[:3]
                elif x < 7.5 and y < 7.5:
                    c = shade(color, 1.35)[:3]
                elif x >= 7.5 and y >= 7.5:
                    c = shade(color, 0.7)[:3]
                if abs(x - 7.5) < 1.2 and abs(y - 8) < 2.2:
                    c = (30, 10, 40)
                px[x, y] = shade(c, 1 + rnd.uniform(-0.05, 0.05))
        px[5, 4] = (255, 255, 255)
        px[6, 3] = (255, 255, 255)
        save(img, name + "_core", "item")
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            c = (40, 38, 46) if 0 < x < 15 and 0 < y < 15 else (22, 20, 26)
            if x in (3, 12) or y in (3, 12):
                c = (58, 56, 64)
            d = math.hypot(x - 7.5, y - 7.5)
            if 3.0 < d < 4.4:
                c = (220, 170, 60)
            elif d <= 3.0:
                c = (60, 20, 80) if d > 1.4 else (150, 90, 220)
            px[x, y] = shade(c, 1 + rnd.uniform(-0.06, 0.06))
    save(img, "core_lock_front")


def gate():
    """The gate (gate/Gate): each pylon socket's plate, a ring of dark iron round a gem in its general's colour; its
    pylon, a pillar of Fold stone banded in that colour, dim until its Core is set and blazing after; the arch's
    battery, dark iron with violet cells; and, as items, each pylon and the gate lattice's four stages."""
    rnd = random.Random(95)
    for name, color in CORE_COLORS.items():
        img = Image.new("RGBA", (16, 16))
        px = img.load()
        for x in range(16):
            for y in range(16):
                d = math.hypot(x - 7.5, y - 7.5)
                c = (34, 32, 40) if 0 < x < 15 and 0 < y < 15 else (20, 18, 24)
                if 5.0 < d < 6.3:
                    c = (90, 86, 100)
                elif d < 2.5:
                    c = color if d < 1.6 else shade(color, 0.5)[:3]
                px[x, y] = shade(c, 1 + rnd.uniform(-0.05, 0.05))
        save(img, "socket_top_" + name)
        for lit in (False, True):
            img = Image.new("RGBA", (16, 16))
            px = img.load()
            for x in range(16):
                for y in range(16):
                    c = (52, 48, 62) if x not in (0, 15) else (36, 33, 44)
                    if y % 5 == 2 and 1 < x < 14:
                        c = color if lit else shade(color, 0.35)[:3]
                    if lit and abs(x - 7.5) < 1.5:
                        c = shade(color, 1.3)[:3]
                    px[x, y] = shade(c, 1 + rnd.uniform(-0.06, 0.06))
            save(img, "pylon_" + name + ("_lit" if lit else ""))
        img = Image.new("RGBA", (16, 16))
        px = img.load()
        for x in range(4, 12):
            for y in range(1, 16):
                c = (52, 48, 62)
                if y % 5 == 2:
                    c = color
                if y < 3 and 6 <= x <= 9:
                    c = shade(color, 1.4)[:3]
                px[x, y] = shade(c, 1 + rnd.uniform(-0.05, 0.05))
        save(img, name + "_pylon", "item")
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            c = (34, 32, 40) if 0 < x < 15 and 0 < y < 15 else (20, 18, 24)
            if 2 <= x <= 13 and 2 <= y <= 13 and (x % 4 != 1) and (y % 4 != 1):
                c = (150, 90, 230) if (x + y) % 3 else (90, 50, 160)
            px[x, y] = shade(c, 1 + rnd.uniform(-0.06, 0.06))
    save(img, "gate_battery")
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            px[x, y] = shade((34, 32, 40) if 0 < x < 15 and 0 < y < 15 else (20, 18, 24), 1 + rnd.uniform(-0.06, 0.06))
    save(img, "socket_side")
    metal = {"lattice_strut": ((200, 200, 205), 1), "lattice_node": ((230, 190, 80), 2), "lattice_frame": ((120, 230, 220), 3), "gate_lattice": ((190, 120, 255), 4)}
    for name, (color, level) in metal.items():
        img = Image.new("RGBA", (16, 16))
        px = img.load()
        for x in range(16):
            for y in range(16):
                on = False
                if level == 1:
                    on = abs(x - y) <= 1 and 2 <= x <= 13
                elif level == 2:
                    on = abs(x - y) <= 1 or abs(x + y - 15) <= 1
                else:
                    on = x in (2, 13) or y in (2, 13) or abs(x - y) <= 0 or abs(x + y - 15) <= 0
                    if level == 4:
                        on = on or x in (7, 8) or y in (7, 8)
                    on = on and 2 <= x <= 13 and 2 <= y <= 13
                if on:
                    px[x, y] = shade(color, 1 + rnd.uniform(-0.12, 0.12))
        save(img, name, "item")


def remnant():
    """The Remnant (128x128), on client/RemnantModel's boxes: a patchwork of Entropy's generals. A chest of riveted iron
    with the Stoker's furnace burning behind a grate for a heart; the Drowned Smith's sea-green helm, eyes glowing in its
    slit, under a crown of the Herald's violet spines; the Siegebreaker's iron arm and tower shield, a red bar across it;
    the Wayfinder's dusk-blue sleeve and his lantern, its glass alight; one leg of iron, one charred and cracked with
    embers."""
    rnd = random.Random(96)
    img = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    px = img.load()

    def faces(u, v, w, h, d):
        return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
                "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}

    def box(u, v, w, h, d, paint):
        for name, (x0, y0, fw, fh) in faces(u, v, w, h, d).items():
            for x in range(x0, x0 + fw):
                for y in range(y0, y0 + fh):
                    c = paint(x - x0, y - y0, fw, fh, name)
                    px[x, y] = c if len(c) == 4 else c + (255,)

    def j(c, a=0.06):
        return shade(c, 1 + rnd.uniform(-a, a))[:3]

    iron, iron_dark, rivet = (78, 76, 86), (52, 50, 58), (130, 126, 136)

    def plate(x, y, w, h, name, base=iron):
        if (x % 6 == 1 and y % 6 == 1):
            return rivet
        if x in (0, w - 1) or y in (0, h - 1):
            return j(iron_dark)
        return j(base)

    def chest(x, y, w, h, name):
        if name == "front" and 4 <= x <= w - 5 and 5 <= y <= h - 5:
            if x in (4, w - 5) or y in (5, h - 5):
                return (40, 36, 40)
            if x % 3 == 0:
                return (60, 30, 20)
            return j((255, 150, 50) if (x + y) % 4 else (255, 210, 90), 0.1)
        return plate(x, y, w, h, name)

    box(0, 0, 18, 18, 10, chest)
    helm_c = (70, 104, 100)

    def helm(x, y, w, h, name):
        if name == "front" and y in (4, 5) and 1 <= x <= w - 2:
            return (130, 250, 240) if x in (3, w - 4) else (14, 18, 20)
        if y in (0, h - 1) and name not in ("top", "bottom"):
            return j(shade(helm_c, 0.7)[:3])
        return j(helm_c)

    box(56, 0, 10, 10, 10, helm)

    def spine(x, y, w, h, name):
        return (230, 190, 255) if y == 0 else j((160, 90, 230), 0.1)

    box(96, 0, 1, 8, 1, spine)

    def siege_arm(x, y, w, h, name):
        return plate(x, y, w, h, name, (92, 88, 96))

    box(0, 28, 6, 18, 6, siege_arm)

    def shield(x, y, w, h, name):
        if name == "left" and (abs(y - h // 2) <= 1 or abs(x - w // 2) <= 1):
            return j((170, 40, 40), 0.08)
        if x in (0, w - 1) or y in (0, h - 1):
            return j((120, 116, 124))
        return j((88, 84, 92))

    box(24, 28, 2, 22, 18, shield)
    sleeve = (54, 60, 82)

    def wayfinder_arm(x, y, w, h, name):
        if y >= h - 2 and name not in ("top", "bottom"):
            return (176, 150, 92)
        return j(sleeve if (x * 5 + y) % 9 else shade(sleeve, 0.75)[:3])

    box(64, 28, 6, 18, 6, wayfinder_arm)

    def lantern(x, y, w, h, name):
        if x in (0, w - 1) or y in (0, h - 1):
            return (40, 38, 36)
        return j((150, 240, 228) if name not in ("top", "bottom") else (80, 76, 70), 0.08)

    box(88, 28, 5, 6, 5, lantern)

    box(0, 72, 7, 16, 7, lambda x, y, w, h, name: plate(x, y, w, h, name))

    def charred(x, y, w, h, name):
        if (x * 7 + y * 3) % 11 == 0:
            return j((255, 120, 30), 0.1)
        return j((34, 28, 28))

    box(28, 72, 7, 16, 7, charred)
    save(img, "remnant", "entity")
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            d = abs(x - 7.5) / 8.0
            px[x, y] = (230, 210, 255, int(140 + 70 * (1 - d) + rnd.uniform(-20, 20)))
    save(img, "gate_light")


ash()
ashstone()
relay()
stoker()
orders()
orders("quartermaster_orders", (214, 162, 52))
quartermaster()
key()
stilled()
stillwater_icon()
remaker()
tide_veil()
drowned_smith()
cinders()
orders("smith_orders", (64, 156, 132))
crucible_lord()
crucible_lord(crusted=True)
feed_valve()
orders("crucible_orders", (230, 110, 36))
menu_art()
glow()
glow_sickness_icon()
gardener()
orders("gardener_orders", (120, 200, 120))
beastmaster()
orders("beastmaster_orders", (200, 160, 60))
sentry()
siegebreaker()
orders("siegebreaker_orders", (190, 60, 50))
wayfinder()
wayfinder(echo=True)
orders("wayfinder_orders", (90, 170, 220))
seam()
herald()
herald(silent=True)
spire_bits()
orders("last_order", (120, 60, 200))
orders("the_way_out", (80, 200, 230))
trial_pieces()
bearer()
stray()
clerk()
rivets()
branded_stag()
way_runes()
cores()
gate()
remnant()
