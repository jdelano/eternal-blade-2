"""The first pack's story, as eleven paintings for Eternal Hall's long gallery (home/Trophies): its prologue, its nine
chapters and its finale, each two blocks wide and three high, painted at 512x768 and shrunk to 128x192 (64 pixels a
block) into textures/painting. Each gets a painting variant in data/eternalblade2/painting_variant. Change this script,
not the pictures, then run it."""
import json
import math
import os
import random

from PIL import Image, ImageChops, ImageDraw, ImageFilter

ROOT = os.path.join(os.path.dirname(__file__), "../../mod/src/main/resources")
OUT = os.path.join(ROOT, "assets/eternalblade2/textures/painting")
VARIANTS = os.path.join(ROOT, "data/eternalblade2/painting_variant")
W, H = 512, 768
FRAME = (92, 66, 30)
FRAME_LIGHT = (176, 136, 64)


def gradient(top, bottom, horizon=1.0):
    img = Image.new("RGB", (W, H))
    d = ImageDraw.Draw(img)
    for y in range(H):
        t = min(1.0, y / (H * horizon))
        d.line([(0, y), (W, y)], fill=tuple(int(a + (b - a) * t) for a, b in zip(top, bottom)))
    return img


def glow(img, shapes, radius, strength=1.0):
    """Adds light: shapes (a function drawing on a black layer) blurred and added."""
    layer = Image.new("RGB", (W, H))
    shapes(ImageDraw.Draw(layer))
    layer = layer.filter(ImageFilter.GaussianBlur(radius))
    if strength != 1.0:
        layer = Image.eval(layer, lambda v: min(255, int(v * strength)))
    return ImageChops.add(img, layer)


def stars(d, rnd, n, top, bottom, color=(230, 225, 255)):
    for _ in range(n):
        x, y = rnd.randrange(W), rnd.randrange(top, bottom)
        r = rnd.choice((1, 1, 2, 3))
        d.ellipse([x - r, y - r, x + r, y + r], fill=color)


def framed(img):
    """A gilt frame round the picture, as a painting has."""
    d = ImageDraw.Draw(img)
    for i in range(20):
        c = FRAME_LIGHT if i in (3, 4, 15) else FRAME
        d.rectangle([i, i, W - 1 - i, H - 1 - i], outline=c)
    return img


def save(img, name):
    os.makedirs(OUT, exist_ok=True)
    framed(img).resize((W // 4, H // 4), Image.LANCZOS).save(os.path.join(OUT, name + ".png"))


# ---- The scenes ----

def first_page():
    """The prologue: a Meridian dig site at dawn, the first journal glowing in the middle of the pit."""
    rnd = random.Random(1)
    img = gradient((255, 196, 140), (120, 150, 200), 0.45)
    d = ImageDraw.Draw(img)
    d.ellipse([300, 150, 420, 270], fill=(255, 236, 190))
    ground = 430
    d.polygon([(0, ground), (W, ground - 40), (W, H), (0, H)], fill=(98, 140, 70))
    # The pit, terraced, its strings and stakes.
    for i, (inset, c) in enumerate([(40, (150, 112, 74)), (90, (128, 94, 60)), (140, (104, 76, 48))]):
        d.polygon([(inset, ground + 60 + i * 70), (W - inset, ground + 40 + i * 70), (W - inset - 30, H - 60), (inset + 30, H - 60)], fill=c)
    for x in range(60, W - 40, 70):
        d.line([(x, ground + 30), (x, ground + 70)], fill=(90, 60, 30), width=5)
    d.line([(60, ground + 34), (W - 60, ground + 14)], fill=(230, 220, 200), width=2)
    d.rectangle([230, 640, 290, 680], fill=(120, 70, 40))
    img = glow(img, lambda g: g.ellipse([200, 610, 320, 710], fill=(255, 220, 120)), 30)
    d = ImageDraw.Draw(img)
    d.rectangle([236, 646, 284, 674], fill=(150, 90, 50))
    d.line([(260, 646), (260, 674)], fill=(240, 220, 170), width=2)
    # A brush left on the edge.
    d.line([(380, 520), (440, 470)], fill=(140, 100, 60), width=8)
    d.ellipse([430, 456, 456, 482], fill=(210, 190, 150))
    return img


def salt_and_iron():
    """Chapter 1: an ocean monument on the sea floor, a guardian circling, the vault's light beneath."""
    rnd = random.Random(2)
    img = gradient((70, 150, 170), (8, 30, 60))
    img = glow(img, lambda g: [g.polygon([(x, 0), (x + 40, 0), (x - 60, H), (x - 140, H)], fill=(60, 90, 90)) for x in (120, 280, 420)], 25)
    d = ImageDraw.Draw(img)
    for _ in range(40):
        x, y, r = rnd.randrange(W), rnd.randrange(H), rnd.randrange(3, 9)
        d.ellipse([x - r, y - r, x + r, y + r], outline=(150, 210, 220), width=2)
    floor = 600
    d.polygon([(0, floor), (W, floor - 20), (W, H), (0, H)], fill=(40, 60, 70))
    # The monument, stepped, in prismarine.
    for i, (half, top) in enumerate([(220, 520), (160, 440), (100, 370)]):
        d.rectangle([256 - half, top, 256 + half, floor], fill=(48 + i * 10, 110 + i * 8, 100 + i * 6))
    for x in range(70, 450, 60):
        for y in (540, 470):
            d.rectangle([x, y, x + 18, y + 18], fill=(180, 240, 220))
    img = glow(img, lambda g: g.rectangle([226, 560, 286, 600], fill=(120, 255, 230)), 22)
    d = ImageDraw.Draw(img)
    d.rectangle([236, 570, 276, 600], fill=(200, 255, 240))
    # A guardian.
    gx, gy = 150, 230
    d.ellipse([gx - 50, gy - 34, gx + 50, gy + 34], fill=(110, 140, 120))
    for a in range(0, 360, 45):
        ax, ay = math.cos(math.radians(a)), math.sin(math.radians(a))
        d.line([(gx + ax * 40, gy + ay * 28), (gx + ax * 66, gy + ay * 50)], fill=(230, 160, 70), width=6)
    d.ellipse([gx + 8, gy - 14, gx + 32, gy + 10], fill=(240, 240, 200))
    d.ellipse([gx + 16, gy - 6, gx + 26, gy + 4], fill=(120, 40, 40))
    return img


def root_and_rot():
    """Chapter 2: the Undergarden's catacombs, glowing fungi, the rot coming up out of the dark."""
    rnd = random.Random(3)
    img = gradient((20, 26, 30), (10, 14, 12))
    d = ImageDraw.Draw(img)
    # Roots hanging from the roof.
    for x in range(20, W, 34):
        length = rnd.randrange(120, 320)
        d.line([(x, 0), (x + rnd.randrange(-20, 20), length)], fill=(60, 50, 34), width=rnd.randrange(4, 10))
    floor = 640
    d.polygon([(0, floor), (W, floor - 30), (W, H), (0, H)], fill=(34, 40, 30))
    caps = [(90, 560, 70, (90, 220, 200)), (380, 520, 90, (180, 110, 230)), (250, 600, 50, (90, 220, 200)), (460, 600, 40, (180, 110, 230))]

    def fungi(g):
        for x, y, r, c in caps:
            g.pieslice([x - r, y - r, x + r, y + r], 180, 360, fill=c)
    img = glow(img, fungi, 40, 0.9)
    d = ImageDraw.Draw(img)
    for x, y, r, c in caps:
        d.rectangle([x - r // 6, y, x + r // 6, floor - 10], fill=(200, 200, 170))
        d.pieslice([x - r, y - r, x + r, y + r], 180, 360, fill=c)
    # The rot: a hunched shape with too many eyes.
    d.ellipse([200, 380, 330, 520], fill=(40, 52, 30))
    for _ in range(7):
        x, y = rnd.randrange(220, 310), rnd.randrange(400, 470)
        d.ellipse([x - 5, y - 5, x + 5, y + 5], fill=(200, 230, 80))
    # A vault door, far back, lit.
    img = glow(img, lambda g: g.rectangle([230, 180, 290, 260], fill=(160, 200, 255)), 20, 0.7)
    return img


def shrouded_manor():
    """Chapter 3: a woodland mansion in a dark forest by moonlight, its windows lit."""
    rnd = random.Random(4)
    img = gradient((20, 24, 50), (40, 50, 70), 0.6)
    d = ImageDraw.Draw(img)
    stars(d, rnd, 80, 0, 300)
    d.ellipse([340, 70, 430, 160], fill=(230, 230, 210))
    # The mansion: a dark mass, two storeys and a roof.
    d.rectangle([90, 330, 420, 600], fill=(62, 44, 34))
    d.polygon([(70, 340), (256, 230), (440, 340)], fill=(40, 30, 26))
    d.rectangle([220, 250, 292, 340], fill=(56, 40, 32))
    windows = [(x, y) for x in range(115, 400, 50) for y in (370, 470)]

    def lit(g):
        for x, y in windows:
            g.rectangle([x, y, x + 26, y + 40], fill=(255, 190, 90))
    img = glow(img, lit, 18)
    d = ImageDraw.Draw(img)
    for x, y in windows:
        d.rectangle([x, y, x + 26, y + 40], fill=(255, 210, 130))
    d.rectangle([236, 520, 276, 600], fill=(30, 20, 16))
    # Dark oaks in front.
    for x in range(-40, W + 60, 90):
        y = 560 + rnd.randrange(-20, 30)
        d.ellipse([x - 80, y - 90, x + 80, y + 60], fill=(18, 34, 22))
        d.rectangle([x - 10, y + 40, x + 10, H], fill=(28, 22, 18))
    d.rectangle([0, 700, W, H], fill=(16, 26, 18))
    return img


def ember_and_steam():
    """Chapter 4: a nether fortress bridge over a sea of lava, basalt pillars, embers rising."""
    rnd = random.Random(5)
    img = gradient((60, 10, 10), (150, 40, 20), 0.7)
    d = ImageDraw.Draw(img)
    for x in (40, 150, 400, 470):
        d.polygon([(x - 30, 0), (x + 30, 0), (x + 40, 520), (x - 40, 520)], fill=(50, 46, 52))
    # The fortress bridge, on arches.
    d.rectangle([0, 300, W, 340], fill=(50, 20, 24))
    for x in range(-20, W, 110):
        d.pieslice([x, 330, x + 110, 440], 180, 360, fill=(52, 22, 26))
        d.rectangle([x + 40, 330, x + 70, 560], fill=(46, 18, 22))
    for x in range(0, W, 24):
        d.rectangle([x, 286, x + 12, 300], fill=(56, 24, 28))
    lava = 560

    def sea(g):
        g.rectangle([0, lava, W, H], fill=(255, 120, 20))
    img = glow(img, sea, 50)
    d = ImageDraw.Draw(img)
    d.rectangle([0, lava, W, H], fill=(240, 110, 20))
    for _ in range(40):
        x, y = rnd.randrange(W), rnd.randrange(lava, H)
        d.ellipse([x - 20, y - 6, x + 20, y + 6], fill=(255, 200, 60))
    for _ in range(60):
        x, y = rnd.randrange(W), rnd.randrange(0, lava)
        d.ellipse([x - 2, y - 2, x + 2, y + 2], fill=(255, 170, 60))
    # The vault, sunk in the lava, glowing.
    img = glow(img, lambda g: g.rectangle([220, 600, 292, 660], fill=(255, 240, 160)), 24)
    return img


def wyrms_hoard():
    """Chapter 5: a dragon's roost on a crag at dusk, the dragon above, its hoard glinting."""
    rnd = random.Random(6)
    img = gradient((60, 40, 100), (240, 140, 90), 0.75)
    d = ImageDraw.Draw(img)
    stars(d, rnd, 40, 0, 200)
    # The crag.
    d.polygon([(60, H), (150, 470), (230, 420), (300, 440), (400, 500), (470, H)], fill=(60, 50, 60))
    d.polygon([(150, 470), (230, 420), (300, 440), (280, 470), (180, 480)], fill=(80, 70, 80))

    def hoard(g):
        for _ in range(50):
            x, y = rnd.randrange(170, 300), rnd.randrange(440, 480)
            g.ellipse([x - 4, y - 4, x + 4, y + 4], fill=(255, 220, 90))
    img = glow(img, hoard, 10)
    d = ImageDraw.Draw(img)
    # The dragon: a body, a long neck and tail, wings spread.
    cx, cy = 256, 230
    d.polygon([(cx - 30, cy), (cx - 230, cy - 120), (cx - 170, cy + 10), (cx - 210, cy + 40), (cx - 40, cy + 30)], fill=(40, 30, 50))
    d.polygon([(cx + 30, cy), (cx + 230, cy - 130), (cx + 170, cy + 10), (cx + 210, cy + 40), (cx + 40, cy + 30)], fill=(40, 30, 50))
    d.ellipse([cx - 50, cy - 20, cx + 50, cy + 50], fill=(46, 34, 56))
    d.line([(cx, cy), (cx + 30, cy - 70), (cx + 70, cy - 100)], fill=(46, 34, 56), width=18)
    d.polygon([(cx + 60, cy - 112), (cx + 110, cy - 100), (cx + 66, cy - 86)], fill=(46, 34, 56))
    d.line([(cx, cy + 40), (cx - 40, cy + 110), (cx - 100, cy + 130)], fill=(46, 34, 56), width=14)
    d.ellipse([cx + 84, cy - 104, cx + 92, cy - 96], fill=(255, 220, 80))
    return img


def half_life():
    """Chapter 6: the bunker's reactor hall, the core glowing green, the Wither rising in the smoke above."""
    rnd = random.Random(7)
    img = gradient((30, 34, 30), (60, 64, 58))
    d = ImageDraw.Draw(img)
    # Walls of concrete panels.
    for y in range(0, H, 96):
        d.line([(0, y), (W, y)], fill=(44, 48, 44), width=3)
    for x in range(0, W, 128):
        d.line([(x, 0), (x, H)], fill=(44, 48, 44), width=3)
    # Hazard stripes along the floor.
    floor = 620
    d.rectangle([0, floor, W, H], fill=(70, 72, 66))
    for x in range(-60, W, 60):
        d.polygon([(x, floor), (x + 30, floor), (x + 60, floor + 40), (x + 30, floor + 40)], fill=(220, 190, 40))
    # The core.

    def core(g):
        g.rectangle([196, 380, 316, 620], fill=(120, 255, 100))
    img = glow(img, core, 60, 0.9)
    d = ImageDraw.Draw(img)
    d.rectangle([180, 360, 332, 380], fill=(80, 86, 80))
    d.rectangle([206, 390, 306, 610], fill=(170, 255, 150))
    for y in range(400, 600, 40):
        d.line([(206, y), (306, y)], fill=(90, 180, 80), width=4)
    # Smoke, and the Wither's three heads in it.
    for _ in range(30):
        x, y, r = rnd.randrange(60, 450), rnd.randrange(60, 300), rnd.randrange(30, 70)
        d.ellipse([x - r, y - r, x + r, y + r], fill=(50, 52, 50))
    for hx, hy, s in ((256, 160, 40), (176, 200, 28), (336, 200, 28)):
        d.rectangle([hx - s, hy - s, hx + s, hy + s], fill=(26, 26, 28))
        d.rectangle([hx - s // 2, hy - s // 4, hx - s // 5, hy], fill=(220, 220, 230))
        d.rectangle([hx + s // 5, hy - s // 4, hx + s // 2, hy], fill=(220, 220, 230))
    d.rectangle([196, 210, 316, 250], fill=(26, 26, 28))
    return img


def halcyon():
    """Chapter 7: the Maelstrom over the ruins, a tornado coming down, lightning, the rain driving."""
    rnd = random.Random(8)
    img = gradient((50, 60, 70), (110, 120, 120), 0.7)
    d = ImageDraw.Draw(img)
    for _ in range(18):
        x, y, r = rnd.randrange(W), rnd.randrange(0, 200), rnd.randrange(60, 130)
        d.ellipse([x - r, y - r // 2, x + r, y + r // 2], fill=(40, 48, 56))
    # The funnel.
    top, bottom = 200, 640
    for i in range(80):
        t = i / 79
        y = top + (bottom - top) * t
        half = 120 * (1 - t) ** 1.4 + 10
        x = 300 + 40 * math.sin(t * 3)
        d.ellipse([x - half, y - 8, x + half, y + 8], fill=(70 - int(20 * t), 76 - int(20 * t), 80 - int(20 * t)))
    # The ruins.
    floor = 640
    d.rectangle([0, floor, W, H], fill=(60, 66, 60))
    for x, h in ((30, 120), (120, 70), (400, 160), (470, 90)):
        d.rectangle([x, floor - h, x + 50, floor], fill=(84, 84, 90))
        d.rectangle([x + 10, floor - h + 20, x + 22, floor - h + 44], fill=(40, 40, 44))
    # Lightning.
    pts = [(120, 120), (150, 230), (110, 260), (160, 400)]
    img = glow(img, lambda g: g.line(pts, fill=(200, 220, 255), width=10), 16)
    d = ImageDraw.Draw(img)
    d.line(pts, fill=(250, 250, 255), width=4)
    for _ in range(160):
        x, y = rnd.randrange(W), rnd.randrange(H)
        d.line([(x, y), (x - 10, y + 30)], fill=(150, 160, 170), width=1)
    return img


def beyond_the_sky():
    """Chapter 8: the Moon, the Earth in a black sky, a rocket on its pad, Ada's workshop lit."""
    rnd = random.Random(9)
    img = Image.new("RGB", (W, H), (6, 6, 14))
    d = ImageDraw.Draw(img)
    stars(d, rnd, 160, 0, 520)
    img = glow(img, lambda g: g.ellipse([280, 70, 440, 230], fill=(60, 120, 200)), 20, 0.6)
    d = ImageDraw.Draw(img)
    d.ellipse([290, 80, 430, 220], fill=(50, 110, 190))
    for x, y, r in ((330, 120, 26), (390, 170, 20), (350, 190, 14)):
        d.ellipse([x - r, y - r, x + r, y + r], fill=(70, 150, 80))
    for x, y, w in ((320, 100, 40), (370, 140, 30), (330, 205, 36), (400, 115, 18)):
        d.ellipse([x - w, y - 6, x + w, y + 6], fill=(235, 240, 250))
    d.ellipse([300, 90, 420, 210], outline=(30, 80, 150), width=3)
    # The Moon's surface and its craters.
    ground = 540
    d.polygon([(0, ground), (W, ground - 30), (W, H), (0, H)], fill=(150, 150, 154))
    for _ in range(14):
        x, y, r = rnd.randrange(W), rnd.randrange(ground + 20, H), rnd.randrange(14, 40)
        d.ellipse([x - r, y - r // 3, x + r, y + r // 3], fill=(120, 120, 126))
    # The rocket.
    d.polygon([(120, 300), (150, 360), (150, 540), (90, 540), (90, 360)], fill=(230, 230, 236))
    d.polygon([(90, 480), (60, 540), (90, 540)], fill=(200, 60, 50))
    d.polygon([(150, 480), (180, 540), (150, 540)], fill=(200, 60, 50))
    d.ellipse([108, 390, 132, 414], fill=(80, 160, 220))
    # The workshop, a dome with a lit door.
    d.pieslice([280, 440, 460, 620], 180, 360, fill=(190, 190, 200))
    img = glow(img, lambda g: g.rectangle([352, 490, 388, 530], fill=(255, 220, 140)), 16)
    return img


def deep_archive():
    """Chapter 9: an Ancient City in the Deep Dark, sculk glowing, the Warden in the arch."""
    rnd = random.Random(10)
    img = gradient((6, 12, 20), (10, 22, 30))
    d = ImageDraw.Draw(img)
    floor = 640
    # The great arch.
    d.rectangle([60, 140, 140, floor], fill=(40, 44, 54))
    d.rectangle([372, 140, 452, floor], fill=(40, 44, 54))
    d.rectangle([60, 120, 452, 200], fill=(44, 48, 58))
    d.rectangle([120, 200, 392, 240], fill=(36, 40, 50))
    d.rectangle([0, floor, W, H], fill=(20, 30, 38))

    def sculk(g):
        for _ in range(40):
            x, y = rnd.randrange(W), rnd.randrange(floor - 30, H)
            g.ellipse([x - 12, y - 4, x + 12, y + 4], fill=(40, 200, 220))
        for x in (100, 412):
            g.rectangle([x - 6, 220, x + 6, 260], fill=(40, 200, 220))
    img = glow(img, sculk, 18)
    d = ImageDraw.Draw(img)
    # The Warden: a broad dark body, horns, its chest glowing.
    wx = 256
    d.rectangle([wx - 70, 360, wx + 70, 560], fill=(18, 40, 48))
    d.rectangle([wx - 60, 290, wx + 60, 370], fill=(20, 44, 52))
    d.rectangle([wx - 90, 370, wx - 60, 530], fill=(18, 40, 48))
    d.rectangle([wx + 60, 370, wx + 90, 530], fill=(18, 40, 48))
    d.rectangle([wx - 50, 560, wx - 14, floor], fill=(18, 40, 48))
    d.rectangle([wx + 14, 560, wx + 50, floor], fill=(18, 40, 48))
    d.polygon([(wx - 60, 300), (wx - 100, 250), (wx - 70, 300)], fill=(30, 70, 80))
    d.polygon([(wx + 60, 300), (wx + 100, 250), (wx + 70, 300)], fill=(30, 70, 80))
    img = glow(img, lambda g: g.ellipse([wx - 30, 400, wx + 30, 460], fill=(60, 230, 240)), 22)
    d = ImageDraw.Draw(img)
    d.ellipse([wx - 18, 412, wx + 18, 448], fill=(160, 250, 255))
    return img


def the_fold():
    """The finale: the Fold, the Eternal Forge blazing, Entropy breaking into shards before it, Ada's lock beyond."""
    rnd = random.Random(11)
    img = gradient((20, 8, 34), (70, 30, 90))
    d = ImageDraw.Draw(img)
    stars(d, rnd, 70, 0, H, (200, 170, 255))
    floor = 640
    d.rectangle([0, floor, W, H], fill=(30, 20, 40))
    # Entropy, a towering dark shape coming apart.
    ex = 256
    d.polygon([(ex - 110, floor), (ex - 80, 300), (ex - 40, 200), (ex + 40, 200), (ex + 80, 300), (ex + 110, floor)], fill=(14, 8, 20))
    for _ in range(26):
        x, y = rnd.randrange(ex - 180, ex + 180), rnd.randrange(100, 520)
        s = rnd.randrange(10, 26)
        d.polygon([(x, y - s), (x + s // 2, y), (x, y + s), (x - s // 2, y)], fill=(20, 10, 28))

    def cracks(g):
        for _ in range(12):
            x, y = rnd.randrange(ex - 70, ex + 70), rnd.randrange(220, 600)
            g.line([(x, y), (x + rnd.randrange(-30, 30), y + rnd.randrange(20, 60))], fill=(190, 110, 255), width=6)
        g.ellipse([ex - 20, 250, ex + 20, 290], fill=(200, 120, 255))
    img = glow(img, cracks, 12)
    # The Forge's light from below, gold.
    img = glow(img, lambda g: g.rectangle([0, floor - 20, W, floor + 40], fill=(255, 200, 90)), 40, 0.8)
    d = ImageDraw.Draw(img)
    # A small figure with a blade, standing against it.
    px = 120
    d.rectangle([px - 10, 580, px + 10, floor], fill=(220, 210, 240))
    d.ellipse([px - 10, 556, px + 10, 578], fill=(220, 210, 240))
    img = glow(img, lambda g: g.line([(px + 12, 600), (px + 60, 520)], fill=(150, 230, 255), width=6), 10)
    d = ImageDraw.Draw(img)
    d.line([(px + 12, 600), (px + 60, 520)], fill=(230, 250, 255), width=3)
    return img


PAINTINGS = [
    ("first_page", first_page, "The First Page", "The prologue"),
    ("salt_and_iron", salt_and_iron, "Salt and Iron", "Chapter one"),
    ("root_and_rot", root_and_rot, "Root and Rot", "Chapter two"),
    ("shrouded_manor", shrouded_manor, "The Shrouded Manor", "Chapter three"),
    ("ember_and_steam", ember_and_steam, "Ember and Steam", "Chapter four"),
    ("wyrms_hoard", wyrms_hoard, "The Wyrm's Hoard", "Chapter five"),
    ("half_life", half_life, "Half-Life", "Chapter six"),
    ("halcyon", halcyon, "Halcyon", "Chapter seven"),
    ("beyond_the_sky", beyond_the_sky, "Beyond the Sky", "Chapter eight"),
    ("deep_archive", deep_archive, "The Deep Archive", "Chapter nine"),
    ("the_fold", the_fold, "The Fold", "The finale"),
]


def main():
    os.makedirs(VARIANTS, exist_ok=True)
    lang = {}
    for key, paint, title, author in PAINTINGS:
        save(paint(), key)
        variant = {"asset_id": "eternalblade2:" + key, "width": 2, "height": 3,
                   "title": {"translate": "painting.eternalblade2." + key + ".title", "color": "yellow"},
                   "author": {"translate": "painting.eternalblade2." + key + ".author", "color": "gray"}}
        with open(os.path.join(VARIANTS, key + ".json"), "w") as f:
            json.dump(variant, f, indent=2)
            f.write("\n")
        lang["painting.eternalblade2." + key + ".title"] = title
        lang["painting.eternalblade2." + key + ".author"] = "The Eternal Blade, " + author.lower()
    # The titles go into the mod's lang file, kept in order.
    path = os.path.join(ROOT, "assets/eternalblade2/lang/en_us.json")
    with open(path) as f:
        data = json.load(f)
    data = {k: v for k, v in data.items() if not k.startswith("painting.eternalblade2.")}
    data.update(lang)
    with open(path, "w") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


if __name__ == "__main__":
    main()
