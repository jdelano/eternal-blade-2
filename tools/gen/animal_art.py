"""Draws the Fold's eternal animals (mod/src/main/java/dev/eternalblade2/animal): each one's skin, laid out box by box
as its model (client/<Name>Model.java) unwraps it, and a glow layer for what shines in the dark; what they give
(ashwool, crystal shell shards, cinder hide, silicon); and their spawn eggs.

Run from the repo's root: python3 tools/gen/animal_art.py
It writes into mod/src/main/resources/assets/eternalblade2/textures/. Change this script, not the PNG files.

A box at (u, v) of w by h by d unwraps as Minecraft's do (see box()). Facing a face from outside: on the right face
(the animal's right, -x) the front is at its last column; on the left face, its first; on the top face, its last row;
on the front face the first column is the animal's right.
"""
import math
import os
import random
from PIL import Image

TEXTURES = os.path.join(os.path.dirname(__file__), "../../mod/src/main/resources/assets/eternalblade2/textures")
CLEAR = (0, 0, 0, 0)


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (255,)


def save(img, name, folder):
    out = os.path.join(TEXTURES, folder)
    os.makedirs(out, exist_ok=True)
    img.save(os.path.join(out, name + ".png"))


def faces(u, v, w, h, d):
    """A box's six faces, laid out as Minecraft unwraps a box from (u, v): name, corner, width and height."""
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
            "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


def box(px, u, v, w, h, d, fill, glow=None):
    """Paints a box's faces: fill(face, x, y, width, height) gives a colour, or a (colour, glow colour) pair whose glow
    goes on the glow layer's pixels (glow) at the same place."""
    for face, (x0, y0, fw, fh) in faces(u, v, w, h, d).items():
        for fx in range(fw):
            for fy in range(fh):
                c = fill(face, fx, fy, fw, fh)
                lit = None
                if isinstance(c, list):
                    c, lit = c
                px[x0 + fx, y0 + fy] = c
                if glow is not None and lit is not None:
                    glow[x0 + fx, y0 + fy] = lit


def jitter(rnd, c, a=0.07):
    return shade(c, 1 + rnd.uniform(-a, a))


def cracks(rnd, w, h, count, length):
    """Thin cracks wandering across a face, each one way and never doubling back: the pixels they pass through."""
    points = set()
    for _ in range(count):
        x, y = rnd.randrange(w), rnd.randrange(h)
        step = rnd.choice((-1, 1))
        for _ in range(length):
            points.add((x, y))
            if rnd.random() < 0.6:
                x += step
            else:
                y += rnd.choice((-1, 1))
            if not (0 <= x < w and 0 <= y < h):
                break
    return points


def ashgrazer():
    """The Ashgrazer: a charcoal body under a shaggy ash-grey fleece streaked down its sides and ragged at the hem,
    flecked with soot; a soot-dark face with amber eyes and a paler muzzle; ridged horns of old bone."""
    rnd = random.Random(301)
    img = Image.new("RGBA", (128, 64))
    px = img.load()
    skin, belly = (60, 55, 53), (84, 78, 74)
    wool, dark, light = (148, 144, 138), (112, 108, 104), (184, 180, 174)

    def fleece(face, x, y, w, h):
        if face in ("right", "left", "front", "back"):
            # The shag hangs in streaks, ragged at the hem.
            if y == h - 1 and rnd.random() < 0.5 or y == h - 2 and rnd.random() < 0.15:
                return CLEAR
            streak = (x * 7 + (x * x) % 5) % 6
            c = light if streak == 0 else dark if streak == 3 else wool
        else:
            r = rnd.random()
            c = light if r < 0.15 else dark if r < 0.35 else wool
        if rnd.random() < 0.05:
            c = (70, 66, 64)
        return jitter(rnd, c)

    def body(face, x, y, w, h):
        return jitter(rnd, belly if face == "bottom" else skin, 0.06)

    def head(face, x, y, w, h):
        c = (46, 42, 42) if rnd.random() < 0.85 else (72, 68, 66)
        if (face == "right" and x == w - 2 or face == "left" and x == 1) and y == 1:
            c = (214, 168, 80)
        return jitter(rnd, c, 0.05)

    def muzzle(face, x, y, w, h):
        c = (96, 90, 88)
        if face == "front" and y == 1 and x in (0, w - 1):
            c = (30, 26, 26)
        elif face == "front" and y == h - 1:
            c = (70, 64, 62)
        return jitter(rnd, c, 0.05)

    def horn(face, x, y, w, h):
        return jitter(rnd, (200, 190, 164) if (x + y) % 2 == 0 else (168, 156, 130), 0.04)

    def ear(face, x, y, w, h):
        return jitter(rnd, (124, 100, 100) if face == "bottom" else (58, 52, 50), 0.05)

    def leg(face, x, y, w, h):
        if y < 3:
            return fleece("top", x, y, w, h)
        return jitter(rnd, (32, 28, 28) if y >= h - 2 else skin, 0.05)

    box(px, 0, 0, 8, 8, 16, body)
    box(px, 0, 24, 11, 11, 18, fleece)
    box(px, 64, 24, 8, 3, 9, fleece)
    box(px, 100, 24, 3, 4, 2, fleece)
    box(px, 48, 0, 5, 5, 7, head)
    box(px, 72, 0, 4, 4, 3, muzzle)
    box(px, 88, 0, 2, 2, 4, horn)
    box(px, 88, 6, 2, 4, 2, horn)
    box(px, 100, 0, 2, 1, 2, ear)
    box(px, 100, 6, 6, 2, 4, fleece)
    box(px, 64, 40, 4, 8, 4, leg)
    save(img, "ashgrazer", "entity")


def cinder_goat():
    """The Cinder goat: a soot-black coat cracked with embers that glow, a shaggy mane tipped with ash, a grey beard,
    glowing eyes, dark horns whose tips burn like coals."""
    rnd = random.Random(302)
    img, glow = Image.new("RGBA", (128, 64)), Image.new("RGBA", (128, 64))
    px, gx = img.load(), glow.load()
    coat, char = (34, 30, 30), (52, 46, 44)
    ember, hot = (255, 140, 40), (255, 210, 120)
    face_cracks = {}

    def crack(face, x, y, w, h, count=3, length=9):
        key = (face, w, h, count)
        if key not in face_cracks:
            face_cracks[key] = cracks(rnd, w, h, count, length)
        return (x, y) in face_cracks[key]

    def body(face, x, y, w, h):
        c = char if rnd.random() < 0.25 else coat
        if face != "bottom" and crack(face, x, y, w, h, 3 if face in ("left", "right") else 1):
            return [jitter(rnd, (150, 50, 20), 0.1), shade(ember if rnd.random() < 0.8 else hot, 1.0)]
        return jitter(rnd, c, 0.08)

    def mane(face, x, y, w, h):
        if face in ("right", "left", "front", "back") and y == h - 1 and rnd.random() < 0.4:
            return CLEAR
        c = (96, 90, 88) if y == 0 or face == "top" and rnd.random() < 0.3 else (26, 22, 22)
        return jitter(rnd, c, 0.1)

    def head(face, x, y, w, h):
        if (face == "right" and x == w - 2 or face == "left" and x == 1) and y == 2:
            return [(255, 120, 30, 255), (255, 150, 50, 255)]
        return jitter(rnd, char if rnd.random() < 0.3 else coat, 0.08)

    def muzzle(face, x, y, w, h):
        c = (62, 56, 54)
        if face == "front" and y == 1 and x in (0, w - 1):
            c = (14, 12, 12)
        return jitter(rnd, c, 0.06)

    def beard(face, x, y, w, h):
        return jitter(rnd, (120, 114, 110), 0.1)

    def ear(face, x, y, w, h):
        return jitter(rnd, (110, 60, 50) if face == "bottom" else coat, 0.06)

    def horn(face, x, y, w, h):
        c = (56, 48, 42) if y % 2 == 0 else (44, 38, 34)
        if y <= 1:
            return [jitter(rnd, (170, 70, 30), 0.08), (255, 120, 30, 255)]
        return jitter(rnd, c, 0.05)

    def tip(face, x, y, w, h):
        return [jitter(rnd, (230, 120, 40), 0.08), shade(hot if y <= 1 else ember, 1.0)]

    def leg(face, x, y, w, h):
        if y >= h - 2:
            return jitter(rnd, (16, 14, 14), 0.05)
        if face != "top" and crack(face, x, y, w, h, 1, 5):
            return [jitter(rnd, (150, 50, 20), 0.1), shade(ember, 1.0)]
        return jitter(rnd, coat, 0.08)

    def tail(face, x, y, w, h):
        return jitter(rnd, (26, 22, 22), 0.1)

    box(px, 0, 0, 8, 7, 14, body, gx)
    box(px, 0, 21, 9, 5, 5, mane, gx)
    box(px, 30, 21, 2, 3, 1, tail, gx)
    box(px, 48, 0, 5, 6, 6, head, gx)
    box(px, 72, 0, 4, 4, 4, muzzle, gx)
    box(px, 72, 8, 2, 3, 1, beard, gx)
    box(px, 90, 0, 3, 1, 2, ear, gx)
    box(px, 100, 0, 2, 6, 2, horn, gx)
    box(px, 108, 0, 1, 4, 1, tip, gx)
    box(px, 0, 32, 3, 9, 3, leg, gx)
    save(img, "cinder_goat", "entity")
    save(glow, "cinder_goat_glow", "entity")


def glassback():
    """The Glassback: a dusky body under a domed shell of glassy plates, pale sea-green with darker seams and white
    glints; teal crystals standing from its ridge, glowing faintly."""
    rnd = random.Random(303)
    img, glow = Image.new("RGBA", (64, 64)), Image.new("RGBA", (64, 64))
    px, gx = img.load(), glow.load()
    skin, belly = (96, 88, 84), (130, 122, 114)
    glass, seam, glint = (150, 208, 196), (70, 118, 116), (232, 252, 246)

    def body(face, x, y, w, h):
        return jitter(rnd, belly if face == "bottom" else skin, 0.06)

    def shell(face, x, y, w, h):
        if face == "bottom":
            return jitter(rnd, (90, 84, 80), 0.05)
        # Plates in staggered rows: seams between them, a glint at a corner of some.
        row = y // 3
        col = (x + (2 if row % 2 else 0)) // 4
        if y % 3 == 2 or (x + (2 if row % 2 else 0)) % 4 == 3:
            return jitter(rnd, seam, 0.06)
        if (col * 7 + row * 3) % 5 == 0 and (x + (2 if row % 2 else 0)) % 4 == 0 and y % 3 == 0:
            return [shade(glint, 1.0), (150, 255, 230, 160)]
        c = shade(glass, 1.08 if (x + y) % 3 == 0 else 1.0)
        return jitter(rnd, c, 0.05)

    def crystal(face, x, y, w, h):
        edge = x == 0 or x == w - 1
        c = (220, 255, 248) if edge and face != "bottom" else (110, 226, 208)
        return [jitter(rnd, c, 0.05), (90, 255, 220, 220) if not edge else (200, 255, 240, 200)]

    def head(face, x, y, w, h):
        if (face == "right" and x == w - 1 or face == "left" and x == 0) and y == 0:
            return (20, 22, 24, 255)
        if face == "top" and y >= h - 2 and x in (1, 2):
            return jitter(rnd, (140, 210, 196), 0.05)
        return jitter(rnd, skin, 0.06)

    def leg(face, x, y, w, h):
        return jitter(rnd, (40, 36, 34) if y == h - 1 else skin, 0.06)

    def tail(face, x, y, w, h):
        return jitter(rnd, glass if face == "top" else skin, 0.06)

    box(px, 0, 0, 7, 4, 10, body, gx)
    box(px, 0, 14, 9, 5, 12, shell, gx)
    box(px, 44, 0, 3, 6, 3, crystal, gx)
    box(px, 56, 0, 2, 3, 2, crystal, gx)
    box(px, 44, 12, 4, 3, 4, head, gx)
    box(px, 0, 32, 3, 3, 3, leg, gx)
    box(px, 14, 32, 2, 1, 3, tail, gx)
    save(img, "glassback", "entity")
    save(glow, "glassback_glow", "entity")


def lanternmoth():
    """The Lanternmoth: a furred pale thorax, a dark head with great black eyes, feathered antennae, an abdomen banded
    with lantern-light, and grey-brown forewings veined dark, each with a pale eye that glows; rounder hindwings flushed
    with warm orange toward the body."""
    rnd = random.Random(304)
    img, glow = Image.new("RGBA", (64, 32)), Image.new("RGBA", (64, 32))
    px, gx = img.load(), glow.load()
    fur, tan = (204, 198, 188), (172, 156, 130)
    flame, ember = (255, 206, 96), (255, 150, 50)

    def thorax(face, x, y, w, h):
        return jitter(rnd, fur if rnd.random() < 0.7 else tan, 0.08)

    def head(face, x, y, w, h):
        if face in ("right", "left") or face == "front" and x in (0, w - 1):
            return (16, 14, 18, 255)
        return jitter(rnd, (110, 96, 84), 0.06)

    def antenna(face, x, y, w, h):
        # Feathered: a shaft, and fronds every other pixel.
        if x == w - 1 or (x + y) % 2 == 0:
            return jitter(rnd, (196, 176, 128), 0.06)
        return CLEAR

    def abdomen(face, x, y, w, h):
        along = y if face in ("right", "left") else x if face in ("top", "bottom") else 0
        if face in ("top", "bottom"):
            along = h - 1 - y
        band = along % 2 == 0 or face == "back"
        if band:
            c = flame if face == "back" or along >= 4 else ember
            return [jitter(rnd, c, 0.05), shade(c, 1.0)]
        return jitter(rnd, tan, 0.08)

    def forewing(face, x, y, w, h):
        # x 0 is the tip, y h-1 the leading edge: the wing narrows toward its tip.
        reach = (w - 1 - x) / (w - 0.5)
        if (h - 1 - y) > (h - 0.5) * (1.0 - reach * reach * 0.75) or (x == 0 and y < h - 2):
            return CLEAR
        under = face == "bottom"
        c = (150, 136, 120) if under else (118, 104, 92)
        if (x + 2 * y) % 5 == 0:
            c = shade(c, 0.75)[:3]
        if y == h - 1:
            c = shade(c, 0.8)[:3]
        ring = math.hypot(x - 3.0, y - 3.0)
        if ring < 1.0:
            return [(250, 236, 190, 255), (255, 240, 170, 200)]
        if ring < 1.8:
            return jitter(rnd, (40, 34, 30), 0.05)
        return jitter(rnd, c, 0.06)

    def hindwing(face, x, y, w, h):
        if math.hypot((x - (w - 1)) / w, (y - (h - 1)) / h) > 1.05 or (x == 0 and y == 0):
            return CLEAR
        warm = x / (w - 1)
        c = tuple(int(a + (b - a) * warm) for a, b in zip((150, 136, 120), (230, 150, 80)))
        if x >= w - 2 and y >= h - 3:
            return [jitter(rnd, (255, 180, 90), 0.05), (255, 170, 80, 170)]
        return jitter(rnd, c, 0.06)

    def legs(face, x, y, w, h):
        return (60, 52, 46, 255) if x % 2 == 0 else CLEAR

    box(px, 0, 0, 3, 3, 4, thorax, gx)
    box(px, 16, 0, 2, 2, 2, head, gx)
    box(px, 24, 0, 2, 4, 0, antenna, gx)
    box(px, 0, 8, 3, 3, 6, abdomen, gx)
    box(px, 20, 4, 9, 0, 7, forewing, gx)
    box(px, 20, 12, 7, 0, 6, hindwing, gx)
    box(px, 0, 18, 3, 2, 0, legs, gx)
    save(img, "lanternmoth", "entity")
    save(glow, "lanternmoth_glow", "entity")


def tideskate():
    """The Tideskate: a slate-blue back speckled with pale points, a few of them flickering with the Static Sea's
    static; a pale belly; small pale eyes at the sides of its head; a dark tail with a pale tip. Its saddle, brown
    leather with a lighter seat, on an iron-buckled strap."""
    rnd = random.Random(305)
    img, glow = Image.new("RGBA", (128, 64)), Image.new("RGBA", (128, 64))
    px, gx = img.load(), glow.load()
    back, deep, belly = (44, 58, 80), (30, 40, 58), (210, 214, 218)

    def skin(face, x, y, w, h, edge=None):
        if face == "bottom":
            return jitter(rnd, belly, 0.04)
        if face in ("right", "left", "front", "back") and y == h - 1:
            return jitter(rnd, (120, 130, 142), 0.04)
        r = rnd.random()
        if r < 0.05:
            return [(186, 210, 232, 255), (170, 225, 255, 220)]
        if r < 0.12:
            return jitter(rnd, (150, 170, 190), 0.05)
        return jitter(rnd, deep if edge else back, 0.06)

    def body(face, x, y, w, h):
        return skin(face, x, y, w, h)

    def front(face, x, y, w, h):
        if face in ("right", "left") and y == 0 and x == (w - 1 if face == "right" else 0):
            return (230, 236, 240, 255)
        return skin(face, x, y, w, h, edge=True)

    def lobe(face, x, y, w, h):
        return skin(face, x, y, w, h, edge=True)

    def wing(face, x, y, w, h):
        # A paler band along the leading edge.
        if face == "top" and y >= h - 2:
            return jitter(rnd, (66, 84, 110), 0.06)
        return skin(face, x, y, w, h)

    def tip(face, x, y, w, h):
        return skin(face, x, y, w, h, edge=True)

    def tail(face, x, y, w, h):
        along = (h - 1 - y) if face in ("top", "bottom") else x if face in ("right", "left") else 0
        if face == "back" or along >= (w if face in ("right", "left") else h) - 2:
            return jitter(rnd, (190, 200, 210), 0.05)
        return jitter(rnd, deep, 0.06)

    def saddle(face, x, y, w, h):
        c = (124, 76, 42)
        if face == "top":
            c = (150, 96, 56) if 0 < x < w - 1 and 0 < y < h - 1 else (96, 58, 32)
        elif y == 0:
            c = (96, 58, 32)
        return jitter(rnd, c, 0.05)

    def strap(face, x, y, w, h):
        if face == "front" and y == h - 1 and w // 2 - 1 <= x <= w // 2:
            return (166, 166, 172, 255)
        return jitter(rnd, (70, 44, 26), 0.05)

    box(px, 0, 0, 8, 3, 14, body, gx)
    box(px, 46, 0, 7, 2, 2, front, gx)
    box(px, 66, 0, 2, 2, 3, lobe, gx)
    box(px, 0, 18, 1, 1, 14, tail, gx)
    box(px, 46, 6, 8, 2, 10, wing, gx)
    box(px, 46, 20, 7, 1, 6, tip, gx)
    box(px, 84, 0, 6, 2, 7, saddle, gx)
    box(px, 84, 10, 9, 4, 1, strap, gx)
    save(img, "tideskate", "entity")
    save(glow, "tideskate_glow", "entity")


def stormfinch():
    """The Stormfinch: a slate-blue back, a pale breast, a white ring round a black eye, a yellow beak, a ragged dark
    crest, a yellow flash like lightning zigzagging down each wing, a dark tail with pale tips."""
    rnd = random.Random(306)
    img = Image.new("RGBA", (32, 32))
    px = img.load()
    slate, dark, breast = (72, 86, 112), (44, 52, 70), (216, 214, 204)
    flash = (240, 206, 60)

    def body(face, x, y, w, h):
        if face == "bottom" or face == "front":
            return jitter(rnd, breast, 0.04)
        if face in ("right", "left") and y == h - 1:
            return jitter(rnd, breast, 0.04)
        return jitter(rnd, slate, 0.06)

    def head(face, x, y, w, h):
        if face in ("right", "left"):
            ex = w - 2 if face == "right" else 1
            if (x, y) == (ex, 1):
                return (12, 12, 14, 255)
            if abs(x - ex) + abs(y - 1) == 1:
                return (240, 240, 236, 255)
            return jitter(rnd, breast if y == h - 1 else slate, 0.05)
        if face == "front":
            return jitter(rnd, breast if y == h - 1 else dark if y == 1 else slate, 0.05)
        return jitter(rnd, slate, 0.06)

    def beak(face, x, y, w, h):
        return (232, 188, 56, 255)

    def crest(face, x, y, w, h):
        return jitter(rnd, dark if y == 0 else slate, 0.08)

    def wing(face, x, y, w, h):
        if face in ("right", "left"):
            # The lightning: a zigzag from shoulder to tip.
            along = x if face == "left" else w - 1 - x
            if y == (along // 2) % 2:
                return jitter(rnd, flash, 0.04)
            return jitter(rnd, dark if along >= w - 1 else slate, 0.06)
        return jitter(rnd, slate, 0.06)

    def tail(face, x, y, w, h):
        if y == 0 and x == w // 2:
            return CLEAR
        return jitter(rnd, (200, 200, 196) if y == 0 else dark, 0.06)

    def leg(face, x, y, w, h):
        return (112, 92, 90, 255)

    box(px, 0, 0, 3, 3, 5, body)
    box(px, 16, 0, 3, 3, 3, head)
    box(px, 28, 0, 1, 1, 1, beak)
    box(px, 16, 6, 0, 2, 3, crest)
    box(px, 0, 8, 1, 2, 5, wing)
    box(px, 0, 16, 3, 0, 4, tail)
    box(px, 14, 16, 1, 2, 0, leg)
    save(img, "stormfinch", "entity")


def items():
    """What they give: a tuft of ashwool, a crystal shell shard, a folded cinder hide cracked with embers, and a chip of
    silicon."""
    rnd = random.Random(307)

    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            # A cloud of tufts, darker underneath.
            d = min(math.hypot(x - cx, (y - cy) * 1.2) - r for cx, cy, r in ((5, 8, 3.6), (10, 7, 4.2), (8, 11, 3.6), (7, 5, 2.8)))
            if d > 0:
                continue
            c = (184, 180, 174) if y < 8 else (150, 146, 140)
            if d > -0.9:
                c = (104, 100, 96)
            elif rnd.random() < 0.15:
                c = (120, 116, 112)
            px[x, y] = jitter(rnd, c, 0.05)
    save(img, "ashwool", "item")

    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            # A shard of plate: a long hexagon, tilted.
            a, b = (x - 7.5) * 0.8 + (y - 7.5) * 0.6, -(x - 7.5) * 0.6 + (y - 7.5) * 0.8
            if abs(a) > 6.5 or abs(b) > 3.2 or abs(a) + abs(b) * 0.9 > 7.5:
                continue
            edge = abs(b) > 2.4 or abs(a) + abs(b) * 0.9 > 6.6
            c = (70, 118, 116) if edge else (150, 208, 196) if b > -0.5 else (186, 236, 226)
            px[x, y] = jitter(rnd, c, 0.04)
    for p in ((6, 5), (7, 5), (5, 6)):
        px[p] = (240, 255, 250, 255)
    save(img, "shell_shard", "item")

    img = Image.new("RGBA", (16, 16))
    px = img.load()
    hide_cracks = cracks(rnd, 16, 16, 4, 8)
    for x in range(16):
        for y in range(16):
            # A folded hide: a ragged square, the fold a darker line across it.
            if x < 2 or x > 13 or y < 3 or y > 13 or (x in (2, 13) and y % 3 == 0) or (y in (3, 13) and x % 4 == 1):
                continue
            c = (34, 30, 30)
            if y == 8:
                c = (18, 16, 16)
            elif (x, y) in hide_cracks:
                c = (255, 130, 40)
            elif x in (2, 13) or y in (3, 13):
                c = (150, 60, 24)
            px[x, y] = jitter(rnd, c, 0.08)
    save(img, "cinder_hide", "item")

    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            # A chip of silicon: a rhombus of grey-blue with bright facets.
            d = abs(x - 7.5) / 6.5 + abs(y - 8) / 5.0
            if d > 1.0:
                continue
            c = (86, 94, 112)
            if d > 0.85:
                c = (52, 56, 70)
            elif x < 7.5 and y < 8:
                c = (140, 150, 172)
            elif x >= 7.5 and y < 8:
                c = (112, 122, 144)
            px[x, y] = jitter(rnd, c, 0.04)
    px[5, 5] = (220, 230, 245, 255)
    save(img, "silicon", "item")


EGGS = {
    "ashgrazer": ((150, 146, 140), (52, 48, 46)),
    "glassback": ((112, 102, 96), (140, 230, 210)),
    "lanternmoth": ((196, 190, 180), (255, 196, 80)),
    "tideskate": ((44, 58, 80), (186, 212, 236)),
    "cinder_goat": ((38, 34, 34), (255, 130, 40)),
    "stormfinch": ((72, 86, 112), (240, 206, 60)),
}


def eggs():
    """Each animal's spawn egg: an egg in its colour, spotted with its second colour, lit from the top left."""
    for name, (base, spot) in EGGS.items():
        rnd = random.Random(name)
        img = Image.new("RGBA", (16, 16))
        px = img.load()
        spots = [(rnd.uniform(4, 12), rnd.uniform(4, 14), rnd.uniform(0.8, 1.6)) for _ in range(6)]
        for x in range(16):
            for y in range(16):
                # Narrower at the top.
                half = 5.6 * math.sqrt(max(0.0, 1 - ((y - 8.6) / 7.0) ** 2)) * (0.85 + 0.15 * (y - 1.6) / 14)
                if abs(x - 7.5) > half or y < 2 or y > 15:
                    continue
                c = base
                if any(math.hypot(x - sx, y - sy) < r for sx, sy, r in spots):
                    c = spot
                light = 1.25 if x < 7 and y < 7 else 0.8 if x > 9 and y > 9 else 1.0
                if abs(x - 7.5) > half - 1.0 or y == 15:
                    light *= 0.7
                px[x, y] = shade(c, light)
        save(img, name + "_spawn_egg", "item")


if __name__ == "__main__":
    ashgrazer()
    cinder_goat()
    glassback()
    lanternmoth()
    tideskate()
    stormfinch()
    items()
    eggs()
