"""The ending's three cards (client/EndingScreen), painted at 1280x720 into textures/gui/ending: the way out (the gate
blazing open in the Signal Spire's hall, the nine pylons lit round it, the player walking in), Ada (standing in the
gate's light, a hand held out), and home (a great house on a hill at dawn, its glasshouse behind). Change this script,
not the pictures, then run it."""
import math
import os
import random

from PIL import Image, ImageChops, ImageDraw, ImageFilter

OUT = os.path.join(os.path.dirname(__file__), "../../mod/src/main/resources/assets/eternalblade2/textures/gui/ending")
W, H = 2560, 1440  # drawn at twice the size, then shrunk, for smooth edges
CORE_COLORS = [(255, 120, 40), (230, 190, 70), (60, 200, 190), (210, 50, 40), (110, 210, 90), (200, 140, 70),
               (170, 70, 70), (140, 200, 255), (190, 110, 255)]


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


def save(img, name):
    os.makedirs(OUT, exist_ok=True)
    img.resize((1280, 720), Image.LANCZOS).save(os.path.join(OUT, name + ".png"))


def way_out():
    rnd = random.Random(1)
    img = gradient((14, 8, 30), (58, 30, 92), 0.62)
    d = ImageDraw.Draw(img)
    for _ in range(260):
        x, y = rnd.randrange(W), rnd.randrange(int(H * 0.55))
        r = rnd.choice((1, 2, 2, 3))
        d.ellipse([x - r, y - r, x + r, y + r], fill=(220, 210, 255))
    # The spire behind, rising out of sight.
    cx = W // 2
    d.polygon([(cx - 70, 0), (cx + 70, 0), (cx + 150, H * 0.62), (cx - 150, H * 0.62)], fill=(24, 16, 36))
    for y in range(60, int(H * 0.6), 110):
        d.rectangle([cx - 8, y, cx + 8, y + 40], fill=(150, 90, 230))
    # The hall's walls, left and right, with windows of rift.
    floor_y = int(H * 0.62)
    for side in (-1, 1):
        x0 = 0 if side < 0 else W
        x1 = W * 0.28 if side < 0 else W * 0.72
        d.polygon([(x0, H * 0.18), (x1, floor_y - 120), (x1, floor_y), (x0, floor_y + 160)], fill=(30, 22, 44))
        for i in range(3):
            fx = x0 + (x1 - x0) * (0.2 + 0.28 * i)
            top = H * 0.18 + (floor_y - 120 - H * 0.18) * (0.2 + 0.28 * i) + 40
            d.rectangle([fx - 24, top, fx + 24, top + 120], fill=(120, 170, 220))
    # The floor: dark tiles running in toward the gate.
    d.rectangle([0, floor_y, W, H], fill=(34, 26, 30))
    for i in range(-14, 15):
        d.line([(cx + i * 40, floor_y), (cx + i * 260, H)], fill=(90, 72, 40), width=3)
    for k in range(1, 9):
        y = floor_y + (H - floor_y) * (k / 9) ** 1.6
        d.line([(0, y), (W, y)], fill=(90, 72, 40), width=3)
    # The arch, and the light in it.
    aw, ah, ay = 420, 520, floor_y + 30
    img = glow(img, lambda g: g.rectangle([cx - aw // 2 - 80, ay - ah - 80, cx + aw // 2 + 80, ay + 40], fill=(200, 170, 255)), 140, 1.4)
    img = glow(img, lambda g: [g.polygon([(cx, ay - ah // 2), (cx + math.cos(a) * W, ay - ah // 2 + math.sin(a) * W),
                                          (cx + math.cos(a + 0.06) * W, ay - ah // 2 + math.sin(a + 0.06) * W)], fill=(120, 90, 170))
                               for a in [i * 0.35 for i in range(18)]], 30, 0.8)
    d = ImageDraw.Draw(img)
    d.rectangle([cx - aw // 2 - 70, ay - ah - 70, cx + aw // 2 + 70, ay], fill=(26, 20, 36))
    d.rectangle([cx - aw // 2, ay - ah, cx + aw // 2, ay], fill=(248, 240, 255))
    img = glow(img, lambda g: g.rectangle([cx - aw // 2, ay - ah, cx + aw // 2, ay], fill=(255, 250, 255)), 40, 0.9)
    # The nine pylons, round the gate in a ring.
    d = ImageDraw.Draw(img)
    pylons = []
    for i, color in enumerate(CORE_COLORS):
        a = math.radians(200 + 140 * i / 8)
        px, py = cx + math.cos(a) * 980, floor_y + 150 + (math.sin(a) + 1) * 220
        pylons.append((px, py, color))
    pylons.sort(key=lambda p: p[1])
    for px, py, color in pylons:
        s = 0.5 + (py - floor_y) / (H - floor_y)
        img = glow(img, lambda g: g.ellipse([px - 60 * s, py - 160 * s, px + 60 * s, py], fill=color), 40, 1.0)
        d = ImageDraw.Draw(img)
        d.rectangle([px - 22 * s, py - 120 * s, px + 22 * s, py], fill=tuple(min(255, c + 60) for c in color))
        d.rectangle([px - 34 * s, py - 10 * s, px + 34 * s, py + 6 * s], fill=(20, 18, 24))
    # The player, walking in.
    px, py = cx + 30, int(H * 0.88)
    d.ellipse([px - 34, py - 330, px + 34, py - 262], fill=(10, 8, 14))
    d.polygon([(px - 62, py - 262), (px + 62, py - 262), (px + 52, py - 120), (px - 52, py - 120)], fill=(10, 8, 14))
    d.polygon([(px - 50, py - 120), (px - 8, py - 120), (px - 20, py), (px - 56, py)], fill=(10, 8, 14))
    d.polygon([(px + 8, py - 120), (px + 50, py - 120), (px + 40, py - 10), (px + 6, py - 10)], fill=(10, 8, 14))
    d.line([(px + 60, py - 250), (px + 140, py - 60)], fill=(10, 8, 14), width=22)
    save(img, "way_out")


def ada():
    rnd = random.Random(2)
    img = Image.new("RGB", (W, H))
    d = ImageDraw.Draw(img)
    cx, cy = W // 2, H // 2
    for r in range(1600, 0, -8):
        t = r / 1600
        d.ellipse([cx - r * 1.4, cy - r, cx + r * 1.4, cy + r], fill=(int(255 - 70 * t), int(250 - 90 * t), 255 - int(40 * t)))
    # The arch's edges, framing her.
    d.rectangle([0, 0, 260, H], fill=(28, 22, 38))
    d.rectangle([W - 260, 0, W, H], fill=(28, 22, 38))
    d.rectangle([0, 0, W, 120], fill=(28, 22, 38))
    for _ in range(400):
        x, y = rnd.randrange(260, W - 260), rnd.randrange(120, H)
        r = rnd.choice((2, 3, 4))
        d.ellipse([x - r, y - r, x + r, y + r], fill=(255, 255, 255))
    # Ada: a long coat, her hair up, a hand held out.
    ax, ay = cx - 40, int(H * 0.94)
    sil = (60, 46, 72)
    d.ellipse([ax - 60, ay - 1040, ax + 60, ay - 910], fill=sil)
    d.ellipse([ax - 40, ay - 1090, ax + 40, ay - 1020], fill=sil)
    d.polygon([(ax - 110, ay - 900), (ax + 110, ay - 900), (ax + 190, ay), (ax - 190, ay)], fill=sil)
    d.polygon([(ax - 34, ay - 920), (ax + 34, ay - 920), (ax + 40, ay - 880), (ax - 40, ay - 880)], fill=sil)
    d.line([(ax + 90, ay - 860), (ax + 360, ay - 620)], fill=sil, width=60)
    d.ellipse([ax + 330, ay - 660, ax + 410, ay - 580], fill=sil)
    d.line([(ax - 90, ay - 860), (ax - 170, ay - 520)], fill=sil, width=56)
    img = glow(img, lambda g: g.ellipse([ax - 240, ay - 1150, ax + 260, ay + 60], fill=(255, 240, 255)), 60, 0.25)
    # The player's hand, reaching to hers.
    d = ImageDraw.Draw(img)
    d.polygon([(W, H), (W, H - 220), (ax + 620, ay - 520), (ax + 560, ay - 470)], fill=(40, 30, 48))
    d.ellipse([ax + 520, ay - 560, ax + 640, ay - 450], fill=(40, 30, 48))
    save(img, "ada")


def home():
    rnd = random.Random(3)
    img = gradient((92, 150, 210), (255, 214, 160), 0.6)
    sun = (int(W * 0.72), int(H * 0.52))
    img = glow(img, lambda g: g.ellipse([sun[0] - 220, sun[1] - 220, sun[0] + 220, sun[1] + 220], fill=(255, 220, 150)), 120, 0.9)
    d = ImageDraw.Draw(img)
    d.ellipse([sun[0] - 90, sun[1] - 90, sun[0] + 90, sun[1] + 90], fill=(255, 244, 210))
    # Hills, far to near.
    for k, (color, base, amp) in enumerate([((120, 150, 170), 0.58, 60), ((96, 140, 110), 0.64, 80), ((76, 128, 70), 0.72, 70)]):
        pts = [(0, H)]
        phase = rnd.random() * 6
        for x in range(0, W + 40, 40):
            pts.append((x, H * base - math.sin(x / 300 + phase) * amp - math.sin(x / 130 + phase * 2) * amp * 0.3))
        pts.append((W, H))
        d.polygon(pts, fill=color)
    # The house on its hill: a great block and two wings round a courtyard, the glasshouse behind.
    hx, hy = int(W * 0.42), int(H * 0.62)
    img = glow(img, lambda g: g.ellipse([hx - 200, hy - 420, hx + 200, hy - 140], fill=(160, 220, 230)), 30, 0.5)
    d = ImageDraw.Draw(img)
    d.chord([hx - 180, hy - 400, hx + 180, hy - 80], 180, 360, fill=(170, 210, 215))
    for i in range(-4, 5):
        d.line([(hx + i * 40, hy - 240), (hx + i * 40 * 0.9, hy - 395 + abs(i) * 18)], fill=(110, 130, 130), width=6)
    wall, roof, lit = (196, 182, 160), (90, 70, 76), (255, 210, 120)
    for wx, ww, wh in [(hx - 520, 260, 220), (hx + 260, 260, 220)]:
        d.rectangle([wx, hy - wh, wx + ww, hy], fill=wall)
        d.polygon([(wx - 20, hy - wh), (wx + ww + 20, hy - wh), (wx + ww - 40, hy - wh - 90), (wx + 40, hy - wh - 90)], fill=roof)
    d.rectangle([hx - 260, hy - 320, hx + 260, hy], fill=wall)
    d.polygon([(hx - 290, hy - 320), (hx + 290, hy - 320), (hx, hy - 470)], fill=roof)
    d.rectangle([hx - 50, hy - 140, hx + 50, hy], fill=(70, 50, 40))
    for row in range(3):
        for col in range(-3, 4):
            if col == 0 and row == 0:
                continue
            x, y = hx + col * 66, hy - 70 - row * 86
            d.rectangle([x - 16, y - 30, x + 16, y + 20], fill=lit if (row + col) % 3 else (230, 190, 120))
    for wx in (hx - 520, hx + 260):
        for row in range(2):
            for col in range(4):
                x, y = wx + 40 + col * 60, hy - 60 - row * 80
                d.rectangle([x - 14, y - 26, x + 14, y + 16], fill=lit)
    # A path up to it, trees, and birds.
    d.polygon([(hx - 40, hy), (hx + 40, hy), (hx + 340, H), (hx - 160, H)], fill=(190, 170, 120))
    for tx, ty, s in [(W * 0.12, H * 0.74, 1.3), (W * 0.2, H * 0.7, 1.0), (W * 0.8, H * 0.76, 1.4), (W * 0.9, H * 0.72, 1.0)]:
        d.rectangle([tx - 14 * s, ty - 40 * s, tx + 14 * s, ty + 60 * s], fill=(70, 50, 36))
        d.ellipse([tx - 110 * s, ty - 230 * s, tx + 110 * s, ty - 10 * s], fill=(52, 100, 50))
    for _ in range(9):
        bx, by = rnd.randrange(int(W * 0.5), int(W * 0.95)), rnd.randrange(int(H * 0.15), int(H * 0.4))
        d.line([(bx - 24, by - 10), (bx, by), (bx + 24, by - 10)], fill=(60, 60, 80), width=5)
    save(img, "home")


if __name__ == "__main__":
    way_out()
    ada()
    home()
