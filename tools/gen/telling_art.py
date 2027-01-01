"""The opening telling's cards (client/TellingScreen), painted at 1280x720 into textures/gui/telling/<n>.png, in the
ending's style (tools/gen/ending_art.py, whose helpers these use): 1, Entropy in pieces in the Fold, caged by Ada's
lock; 2, the player going back in to break it for its Cores; 3, the failsafe waking; 4, the Fold Gate and Ada's lock
coming apart; 5, the wave of unmaking, the Eternium all that's left; 6, the Fold unfolding into a world; 7, the nine
generals on a ridge, their Cores alight; 8, Ada's broken signal over the ash, a relay mast far off; and 9, the pack's
key art (config/fml/eternal-blade-2-loading.png), cropped to 16:9.

A painting can stand in for any card: save it as tools/gen/telling/<n>.png, .webp or .jpg (any size; it's cropped to
16:9 from the middle) and run this again. tools/gen/telling/PROMPTS.md has a prompt for each card. Each card's line is
drawn over the bottom of its picture, so the bottom fifth is kept calm and dark.

Change this script, not the pictures, then run it from anywhere."""
import math
import os
import random

from PIL import Image, ImageDraw

from ending_art import CORE_COLORS, H, W, glow, gradient

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "../../mod/src/main/resources/assets/eternalblade2/textures/gui/telling")
PAINTINGS = os.path.join(HERE, "telling")
KEY_ART = os.path.join(HERE, "../../config/fml/eternal-blade-2-loading.png")
INK = (8, 6, 14)
VIOLET, VIOLET_GLOW, CYAN, GOLD = (150, 80, 235), (210, 160, 255), (110, 220, 235), (255, 210, 120)


def cover(img):
    """Crops a picture to 16:9 from the middle and scales it to 1280x720."""
    w, h = img.size
    if w * 9 > h * 16:
        nw = h * 16 // 9
        img = img.crop(((w - nw) // 2, 0, (w - nw) // 2 + nw, h))
    else:
        nh = w * 9 // 16
        img = img.crop((0, (h - nh) // 2, w, (h - nh) // 2 + nh))
    return img.convert("RGB").resize((1280, 720), Image.LANCZOS)


def save(img, n):
    os.makedirs(OUT, exist_ok=True)
    for ext in ("png", "webp", "jpg"):
        painting = os.path.join(PAINTINGS, f"{n}.{ext}")
        if os.path.exists(painting):
            img = cover(Image.open(painting))
            break
    else:
        if img.size != (1280, 720):
            img = img.resize((1280, 720), Image.LANCZOS)
    img.save(os.path.join(OUT, f"{n}.png"))
    # Drawn smooth when the game scales it.
    with open(os.path.join(OUT, f"{n}.png.mcmeta"), "w") as f:
        f.write('{\n  "texture": {\n    "blur": true,\n    "clamp": true\n  }\n}\n')


def darken_bottom(img, strength=0.75):
    """Shades the bottom fifth toward black, for the words."""
    shade = Image.new("L", (W, H), 0)
    d = ImageDraw.Draw(shade)
    top = int(H * 0.72)
    for y in range(top, H):
        d.line([(0, y), (W, y)], fill=int(255 * strength * ((y - top) / (H - top)) ** 1.2))
    return Image.composite(Image.new("RGB", (W, H)), img, shade)


def stars(d, rnd, n, bottom, color=(220, 210, 255)):
    for _ in range(n):
        x, y = rnd.randrange(W), rnd.randrange(int(bottom))
        r = rnd.choice((1, 2, 2, 3))
        d.ellipse([x - r, y - r, x + r, y + r], fill=color)


def shard(d, cx, cy, size, angle, fill, rnd):
    """An angular shard of crystal: a long, uneven diamond turned to angle."""
    pts = []
    for k, (reach, width) in enumerate([(1.0, 0), (0.2, 0.34 + rnd.random() * 0.1), (-0.7, 0), (0.1, -0.3 - rnd.random() * 0.1)]):
        along, across = reach * size, width * size
        pts.append((cx + math.cos(angle) * along - math.sin(angle) * across, cy + math.sin(angle) * along + math.cos(angle) * across))
    d.polygon(pts, fill=fill)


def figure(d, x, y, s, fill=INK, blade=None):
    """The player: a standing figure, feet at (x, y), s tall in units of ~330px; blade, the angle of the Blade held up."""
    u = s
    d.ellipse([x - 34 * u, y - 330 * u, x + 34 * u, y - 262 * u], fill=fill)
    d.polygon([(x - 62 * u, y - 262 * u), (x + 62 * u, y - 262 * u), (x + 52 * u, y - 120 * u), (x - 52 * u, y - 120 * u)], fill=fill)
    d.polygon([(x - 50 * u, y - 120 * u), (x - 8 * u, y - 120 * u), (x - 20 * u, y), (x - 56 * u, y)], fill=fill)
    d.polygon([(x + 8 * u, y - 120 * u), (x + 50 * u, y - 120 * u), (x + 40 * u, y - 10 * u), (x + 6 * u, y - 10 * u)], fill=fill)
    if blade is None:
        d.line([(x + 60 * u, y - 250 * u), (x + 140 * u, y - 60 * u)], fill=fill, width=int(22 * u))
    else:
        hx, hy = x + 70 * u, y - 250 * u
        d.line([(x + 50 * u, y - 240 * u), (hx, hy)], fill=fill, width=int(24 * u))
        d.line([(hx, hy), (hx + math.cos(blade) * 300 * u, hy + math.sin(blade) * 300 * u)], fill=fill, width=int(18 * u))


def broken():
    """Entropy in pieces, caged in the Fold by Ada's lock."""
    rnd = random.Random(11)
    img = gradient((10, 6, 24), (40, 20, 66), 0.8)
    d = ImageDraw.Draw(img)
    stars(d, rnd, 220, H * 0.7)
    cx, cy = int(W * 0.56), int(H * 0.42)
    # The pieces: violet shards, hanging apart, lit from within.
    pieces = [(cx + rnd.randint(-380, 380), cy + rnd.randint(-260, 240), rnd.randint(80, 220), rnd.random() * math.pi * 2) for _ in range(16)]
    img = glow(img, lambda g: [shard(g, x, y, s * 1.2, a, VIOLET, rnd) for x, y, s, a in pieces], 50, 1.2)
    d = ImageDraw.Draw(img)
    for x, y, s, a in pieces:
        shard(d, x, y, s, a, (70, 36, 120), rnd)
        shard(d, x, y, s * 0.55, a, (190, 130, 255), rnd)
    # Ada's lock round them: a great ring of cyan, barred, with its bolts.
    r = 560
    img = glow(img, lambda g: g.ellipse([cx - r, cy - r, cx + r, cy + r], outline=CYAN, width=40), 60, 1.0)
    d = ImageDraw.Draw(img)
    d.ellipse([cx - r, cy - r, cx + r, cy + r], outline=(180, 245, 250), width=14)
    d.ellipse([cx - r + 60, cy - r + 60, cx + r - 60, cy + r - 60], outline=(60, 140, 160), width=6)
    for k in range(12):
        a = k * math.pi / 6
        x0, y0 = cx + math.cos(a) * (r - 60), cy + math.sin(a) * (r - 60)
        x1, y1 = cx + math.cos(a) * (r + 40), cy + math.sin(a) * (r + 40)
        d.line([(x0, y0), (x1, y1)], fill=(180, 245, 250), width=18)
    for i in range(-3, 4):
        x = cx + i * 150
        half = math.sqrt(max(0, (r - 60) ** 2 - (x - cx) ** 2))
        d.line([(x, cy - half), (x, cy + half)], fill=(90, 190, 205), width=8)
    save(darken_bottom(img), 1)


def trips():
    """Going back in to break it again, for its Cores."""
    rnd = random.Random(12)
    img = gradient((16, 8, 30), (70, 34, 96), 0.7)
    d = ImageDraw.Draw(img)
    stars(d, rnd, 160, H * 0.6)
    # Entropy, broken again: a burst of violet, and the Cores spilling out of it.
    bx, by = int(W * 0.66), int(H * 0.36)
    img = glow(img, lambda g: g.ellipse([bx - 360, by - 360, bx + 360, by + 360], fill=(170, 100, 255)), 160, 1.2)
    img = glow(img, lambda g: [g.polygon([(bx, by), (bx + math.cos(a) * 1400, by + math.sin(a) * 1400),
                                          (bx + math.cos(a + 0.05) * 1400, by + math.sin(a + 0.05) * 1400)], fill=(150, 90, 220))
                               for a in [i * 0.42 + 0.1 for i in range(15)]], 24, 0.7)
    d = ImageDraw.Draw(img)
    for _ in range(22):
        a, dist = rnd.random() * math.pi * 2, rnd.randint(120, 520)
        shard(d, bx + math.cos(a) * dist, by + math.sin(a) * dist * 0.8, rnd.randint(50, 130), a, (60, 30, 100), rnd)
    d.ellipse([bx - 90, by - 90, bx + 90, by + 90], fill=(250, 235, 255))
    for i, color in enumerate(CORE_COLORS):
        a = -math.pi / 2 + i * math.pi * 2 / 9
        x, y = bx + math.cos(a) * 280, by + math.sin(a) * 240
        img = glow(img, lambda g: g.ellipse([x - 44, y - 44, x + 44, y + 44], fill=color), 24, 1.2)
        d = ImageDraw.Draw(img)
        d.ellipse([x - 22, y - 22, x + 22, y + 22], fill=tuple(min(255, c + 80) for c in color))
    # The ledge, and the player on it, the Blade up.
    d.polygon([(0, H * 0.78), (W * 0.42, H * 0.74), (W * 0.5, H * 0.8), (W * 0.46, H), (0, H)], fill=(18, 12, 24))
    px, py = int(W * 0.26), int(H * 0.76)
    figure(d, px, py, 1.3, blade=-1.0)
    tip = (px + 70 * 1.3 + math.cos(-1.0) * 300 * 1.3, py - 250 * 1.3 + math.sin(-1.0) * 300 * 1.3)
    img = glow(img, lambda g: g.line([(px + 70 * 1.3, py - 250 * 1.3), tip], fill=(255, 240, 200), width=30), 30, 1.2)
    save(darken_bottom(img), 2)


def failsafe():
    """In the dark, a last order wakes."""
    rnd = random.Random(13)
    img = Image.new("RGB", (W, H), (4, 2, 8))
    d = ImageDraw.Draw(img)
    cx, cy = W // 2, int(H * 0.42)
    # Its ripples, spreading.
    for k, r in enumerate(range(200, 1500, 150)):
        c = max(0, 90 - k * 9)
        d.ellipse([cx - r * 1.2, cy - r * 0.55, cx + r * 1.2, cy + r * 0.55], outline=(c, c // 3, c + 20), width=4)
    # The broken pieces round it, dark.
    for _ in range(26):
        a, dist = rnd.random() * math.pi * 2, rnd.randint(300, 1100)
        shard(d, cx + math.cos(a) * dist, cy + math.sin(a) * dist * 0.5, rnd.randint(40, 110), a, (26, 16, 38), rnd)
    # The glyph: rings and angular marks, burning.
    def glyph(g, width):
        g.ellipse([cx - 160, cy - 160, cx + 160, cy + 160], outline=(230, 60, 160), width=width)
        g.ellipse([cx - 100, cy - 100, cx + 100, cy + 100], outline=(200, 90, 255), width=width)
        for k in range(6):
            a = k * math.pi / 3 + 0.3
            g.line([(cx + math.cos(a) * 100, cy + math.sin(a) * 100), (cx + math.cos(a + 0.5) * 160, cy + math.sin(a + 0.5) * 160)],
                   fill=(240, 120, 220), width=width)
        g.polygon([(cx, cy - 60), (cx + 52, cy + 30), (cx - 52, cy + 30)], outline=(255, 170, 240), width=width)
    img = glow(img, lambda g: glyph(g, 30), 50, 1.6)
    img = glow(img, lambda g: g.ellipse([cx - 420, cy - 420, cx + 420, cy + 420], fill=(120, 20, 90)), 200, 0.8)
    glyph(ImageDraw.Draw(img), 8)
    save(darken_bottom(img), 3)


def gate():
    """The Fold Gate coming apart, Ada's light going out behind it."""
    rnd = random.Random(14)
    img = gradient((8, 6, 18), (30, 18, 46), 0.8)
    d = ImageDraw.Draw(img)
    stars(d, rnd, 120, H * 0.6)
    cx, floor_y = W // 2, int(H * 0.74)
    aw, ah = 560, 760
    # The light in the arch, guttering.
    img = glow(img, lambda g: g.rectangle([cx - aw // 2, floor_y - ah, cx + aw // 2, floor_y], fill=(80, 170, 190)), 120, 0.7)
    d = ImageDraw.Draw(img)
    d.rectangle([cx - aw // 2, floor_y - ah, cx + aw // 2, floor_y], fill=(40, 90, 104))
    for _ in range(90):
        x, y = rnd.randint(cx - aw // 2, cx + aw // 2), rnd.randint(floor_y - ah, floor_y)
        s = rnd.randint(14, 40)
        d.rectangle([x, y, x + s, y + s], fill=(8, 10, 18))
    # The arch: dark stone, its top and right side crumbling into cubes that drift off.
    stone, rim = (78, 66, 98), (130, 210, 220)
    d.rectangle([cx - aw // 2 - 130, floor_y - ah - 130, cx - aw // 2, floor_y], fill=stone)
    d.rectangle([cx + aw // 2, floor_y - ah + 160, cx + aw // 2 + 130, floor_y], fill=stone)
    d.rectangle([cx - aw // 2 - 130, floor_y - ah - 130, cx + 40, floor_y - ah], fill=stone)
    d.line([(cx - aw // 2, floor_y - ah), (cx - aw // 2, floor_y)], fill=rim, width=8)
    d.line([(cx - aw // 2, floor_y - ah), (cx + 40, floor_y - ah)], fill=rim, width=8)
    d.line([(cx + aw // 2, floor_y - ah + 160), (cx + aw // 2, floor_y)], fill=rim, width=8)
    for _ in range(140):
        t = rnd.random()
        x = cx + rnd.randint(-40, aw // 2 + 130) + int(t * rnd.randint(100, 700))
        y = floor_y - ah - 130 + rnd.randint(0, 300) - int(t * rnd.randint(50, 500))
        s = int(70 * (1 - t) + 12)
        c = tuple(int(v * (1 - 0.5 * t)) for v in stone)
        d.rectangle([x, y, x + s, y + s], fill=c)
    # The lock, a ring on the arch's face, split in two.
    lx, ly, lr = cx, floor_y - ah // 2, 190
    d.arc([lx - lr - 80, ly - lr, lx + lr - 80, ly + lr], 90, 270, fill=(120, 220, 230), width=22)
    d.arc([lx - lr + 120, ly - lr + 60, lx + lr + 120, ly + lr + 60], 270, 90, fill=(60, 120, 130), width=22)
    d.rectangle([0, floor_y, W, H], fill=(20, 16, 24))
    save(darken_bottom(img), 4)


def wave():
    """A wave of unmaking: all but the Eternium torn away."""
    rnd = random.Random(15)
    img = gradient((20, 8, 34), (54, 24, 80), 0.9)
    d = ImageDraw.Draw(img)
    ox, oy = int(-W * 0.15), int(H * 0.5)
    # The wave: a bright front sweeping right, and the wake behind it.
    img = glow(img, lambda g: g.ellipse([ox - 1500, oy - 1300, ox + 1500, oy + 1300], outline=(220, 150, 255), width=120), 90, 1.4)
    img = glow(img, lambda g: g.ellipse([ox - 1500, oy - 1300, ox + 1500, oy + 1300], fill=(70, 30, 110)), 200, 0.6)
    d = ImageDraw.Draw(img)
    d.ellipse([ox - 1500, oy - 1300, ox + 1500, oy + 1300], outline=(250, 230, 255), width=18)
    # The ground.
    d.polygon([(0, H * 0.8), (W, H * 0.76), (W, H), (0, H)], fill=(22, 16, 28))
    # The player, braced, the armor's edges catching the light: the Eternium, kept.
    px, py = int(W * 0.56), int(H * 0.79)
    figure(d, px, py, 1.5)
    gold = lambda g: [g.line(seg, fill=GOLD, width=10) for seg in [
        [(px - 62 * 1.5, py - 262 * 1.5), (px - 52 * 1.5, py - 120 * 1.5)],
        [(px - 34 * 1.5, py - 300 * 1.5), (px + 10 * 1.5, py - 330 * 1.5)],
        [(px - 50 * 1.5, py - 120 * 1.5), (px - 56 * 1.5, py)],
        [(px + 60 * 1.5, py - 250 * 1.5), (px + 140 * 1.5, py - 60 * 1.5)]]]
    img = glow(img, gold, 20, 1.2)
    gold(ImageDraw.Draw(img))
    # Everything else it carried, coming apart into cubes, streaming off with the wave.
    d = ImageDraw.Draw(img)
    for _ in range(160):
        t = rnd.random()
        x = px + 40 + t * rnd.randint(200, 1100)
        y = py - rnd.randint(60, 420) - t * rnd.randint(-120, 200)
        s = int(34 * (1 - t) + 6)
        c = rnd.choice([(150, 110, 90), (120, 120, 130), (90, 140, 90), (160, 140, 80), (110, 90, 150)])
        d.rectangle([x, y, x + s, y + s], fill=tuple(int(v * (1 - 0.6 * t) + 60 * t) for v in c))
    save(darken_bottom(img), 5)


def unfolds():
    """The Fold unfolding into a world: grey ash in creased folds, to the far distance."""
    rnd = random.Random(16)
    img = gradient((150, 146, 170), (210, 200, 196), 0.55)
    img = glow(img, lambda g: g.ellipse([W * 0.62 - 260, H * 0.2 - 260, W * 0.62 + 260, H * 0.2 + 260], fill=(90, 86, 70)), 160, 1.0)
    d = ImageDraw.Draw(img)
    d.ellipse([W * 0.62 - 110, H * 0.2 - 110, W * 0.62 + 110, H * 0.2 + 110], fill=(236, 232, 226))
    # Ridges of ash, far to near, each creased like folded paper.
    layers = [((176, 170, 178), 0.46, 40), ((150, 144, 152), 0.52, 60), ((124, 118, 126), 0.6, 80),
              ((98, 92, 100), 0.7, 90), ((70, 66, 74), 0.82, 70)]
    for k, (color, base, amp) in enumerate(layers):
        pts = [(0, H)]
        step = 180 - k * 20
        for i, x in enumerate(range(0, W + step, step)):
            pts.append((x, H * base - (amp if i % 2 else -amp * 0.3) - rnd.randint(0, 30)))
        pts.append((W, H))
        d.polygon(pts, fill=color)
        for i in range(1, len(pts) - 1, 2):
            d.line([pts[i], (pts[i][0] + step * 0.3, H * base + amp * 1.5)], fill=tuple(max(0, c - 18) for c in color), width=4)
        # On the second ridge, far off, the Stokehold's stacks, smoking.
        if k == 1:
            sx, sy = int(W * 0.3), int(H * base - amp)
            for j in range(3):
                d.rectangle([sx + j * 60, sy - 140 - j * 20, sx + j * 60 + 30, sy + 20], fill=(84, 78, 88))
            d.rectangle([sx - 50, sy - 30, sx + 200, sy + 40], fill=(84, 78, 88))
            for j in range(3):
                for t in range(6):
                    r = 20 + t * 14
                    x, y = sx + j * 60 + 15 + t * 30, sy - 170 - j * 20 - t * 50
                    d.ellipse([x - r, y - r, x + r, y + r], fill=(168, 162, 170))
    # Dead bushes on the near slope.
    for _ in range(14):
        x, y = rnd.randint(0, W), rnd.randint(int(H * 0.8), int(H * 0.9))
        for a in range(5):
            ang = -math.pi / 2 + (a - 2) * 0.35
            d.line([(x, y), (x + math.cos(ang) * 50, y + math.sin(ang) * 60)], fill=(50, 44, 40), width=5)
    save(darken_bottom(img, 0.85), 6)


def generals():
    """Nine generals on a ridge at dusk, each with its Core alight."""
    rnd = random.Random(17)
    img = gradient((30, 10, 30), (150, 60, 70), 0.65)
    d = ImageDraw.Draw(img)
    stars(d, rnd, 90, H * 0.35, (240, 200, 220))
    # Their fortresses, far behind.
    for i in range(9):
        x = int(W * (0.06 + i * 0.11)) + rnd.randint(-30, 30)
        top = int(H * 0.45) - rnd.randint(40, 200)
        d.rectangle([x, top, x + rnd.randint(60, 140), H * 0.6], fill=(70, 30, 50))
        d.rectangle([x + 20, top - 60, x + 40, top], fill=(70, 30, 50))
    # The ridge.
    pts = [(0, H)] + [(x, H * 0.66 - math.sin(x / 420) * 40 - math.sin(x / 170) * 14) for x in range(0, W + 40, 40)] + [(W, H)]
    d.polygon(pts, fill=(22, 10, 20))
    # The generals: hulking, tall, broad, hovering, each its own shape.
    shapes = [(1.5, 1.1), (1.2, 1.3), (1.6, 1.2), (1.3, 1.0), (1.0, 1.0), (1.4, 0.9), (1.2, 1.5), (1.1, 0.8), (1.0, 1.2)]
    for i, (color, (tall, broad)) in enumerate(zip(CORE_COLORS, shapes)):
        x = int(W * (0.07 + i * 0.107))
        ground = H * 0.66 - math.sin(x / 420) * 40 - math.sin(x / 170) * 14 + 10
        h, w = 360 * tall, 80 * broad
        body = [(x - w, ground - h * 0.78), (x + w, ground - h * 0.78), (x + w * 0.8, ground), (x - w * 0.8, ground)]
        if i == 8:  # The Herald hovers, robed, a crown of spines.
            body = [(x - w * 0.8, ground - h * 0.9), (x + w * 0.8, ground - h * 0.9), (x + w * 0.4, ground - 80), (x - w * 0.4, ground - 80)]
            for k in range(-2, 3):
                d.line([(x + k * 24, ground - h), (x + k * 40, ground - h - 70)], fill=INK, width=12)
        d.polygon(body, fill=INK)
        d.ellipse([x - w * 0.45, ground - h - (10 if i == 8 else 0) - w * 0.5, x + w * 0.45, ground - h * 0.78 + 10], fill=INK)
        d.line([(x - w, ground - h * 0.74), (x - w * 1.3, ground - h * 0.3)], fill=INK, width=int(34 * broad))
        d.line([(x + w, ground - h * 0.74), (x + w * 1.3, ground - h * 0.3)], fill=INK, width=int(34 * broad))
        cy = ground - h * 0.55
        img = glow(img, lambda g: g.ellipse([x - 56, cy - 56, x + 56, cy + 56], fill=color), 34, 1.4)
        d = ImageDraw.Draw(img)
        d.ellipse([x - 22, cy - 22, x + 22, cy + 22], fill=tuple(min(255, c + 90) for c in color))
    save(darken_bottom(img), 7)


def signal():
    """Ada's broken signal over the ash at dusk, a relay mast far off."""
    rnd = random.Random(18)
    img = gradient((20, 22, 46), (120, 96, 120), 0.7)
    d = ImageDraw.Draw(img)
    stars(d, rnd, 140, H * 0.45)
    # The signal: bands of cyan across the sky, broken into pieces.
    def bands(g, width):
        for k in range(5):
            y0 = H * (0.16 + k * 0.07)
            x = -100
            while x < W:
                seg = rnd.randint(80, 420)
                if rnd.random() < 0.6:
                    pts = [(x + t * seg / 20, y0 + math.sin((x + t * seg / 20) / 90 + k) * 24) for t in range(21)]
                    g.line(pts, fill=CYAN, width=width)
                x += seg + rnd.randint(30, 200)
    state = rnd.getstate()
    img = glow(img, lambda g: bands(g, 16), 24, 1.0)
    rnd.setstate(state)
    bands(ImageDraw.Draw(img), 4)
    d = ImageDraw.Draw(img)
    # Dunes of ash.
    for color, base, amp in [((80, 70, 86), 0.66, 50), ((56, 50, 62), 0.76, 60)]:
        pts = [(0, H)] + [(x, H * base - math.sin(x / 360 + base * 9) * amp) for x in range(0, W + 40, 40)] + [(W, H)]
        d.polygon(pts, fill=color)
    # The relay mast, a lattice tower, its lamp glowing faintly.
    mx, my = int(W * 0.74), int(H * 0.66) - 20
    for side in (-1, 1):
        d.line([(mx + side * 70, my), (mx + side * 12, my - 560)], fill=INK, width=14)
    for k in range(8):
        y0, y1 = my - k * 70, my - (k + 1) * 70
        w0, w1 = 70 - k * 7.25, 70 - (k + 1) * 7.25
        d.line([(mx - w0, y0), (mx + w1, y1)], fill=INK, width=6)
        d.line([(mx + w0, y0), (mx - w1, y1)], fill=INK, width=6)
    img = glow(img, lambda g: g.ellipse([mx - 60, my - 620, mx + 60, my - 500], fill=CYAN), 40, 1.3)
    d = ImageDraw.Draw(img)
    d.ellipse([mx - 18, my - 578, mx + 18, my - 542], fill=(220, 255, 255))
    # The player, small, looking toward it.
    figure(d, int(W * 0.34), int(H * 0.79), 0.7)
    save(darken_bottom(img), 8)


def key_art():
    save(cover(Image.open(KEY_ART)), 9)


if __name__ == "__main__":
    broken()
    trips()
    failsafe()
    gate()
    wave()
    unfolds()
    generals()
    signal()
    key_art()
