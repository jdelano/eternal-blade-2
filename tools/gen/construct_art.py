"""Entropy's constructs (mod/src/main/java/dev/eternalblade2/construct), brought over from The Eternal Blade's
tools/gen/entropy_art.py, after John's concept art: creatures half unmade and remade in Entropy's dark violet-grey
stone, cracked with violet light and held together with copper bands.

- The Entropy Zombie: a zombie caught halfway, green flesh and torn clothes on its right side, stone on its left, its
  stone arm banded with copper.
- The Entropy Skeleton: a skeleton of the stone, a copper cross on its chest, a jagged stone blade grown from its hand.
- The Entropy Blaze: a stone head with violet eyes, its rods stone with glowing tips, some banded with copper.
- The Entropy Resonator: a golem with long arms, a skull-like face, two tuning forks on its shoulders and a jet pack.

Each creature is a list of parts and cubes, the way Minecraft's entity models are built. This file writes both halves
of each: the geometry (assets/eternalblade2/geometry/<name>.json, which client/construct/Geometry.java turns into the
model the game draws, its animations in Java) and the texture laid out to match it (textures/entity/construct/<name>.png,
plus <name>_glow.png, clear but for what glows, drawn over the rest at full brightness). Cubes are packed onto the
texture automatically, and painted by what they're made of: stone blocks, cracks of violet light, copper bands, flesh.
The stone is laid out in three dimensions, so its blocks and cracks run on across a cube's edges. Faces that need
something drawn on them (eyes, a mouth, a buckle) take a grid of characters, one a pixel. Also their spawn eggs, the
paralysis icon, the Resonant Arc and the Entropy Bolt.

Run from the repo's root: python3 tools/gen/construct_art.py (or with --preview <dir> for a picture of each model).
Change this script, not the PNG and JSON files.
"""
import json, math, os, random, sys
from PIL import Image, ImageDraw

STONE = [(24, 20, 33), (38, 32, 50), (51, 44, 66), (64, 56, 82), (80, 71, 101), (98, 88, 122)]
BLUE = [(22, 24, 38), (32, 36, 56), (44, 50, 74), (57, 65, 93), (73, 83, 113), (92, 103, 135)]
VIOLET = [(52, 14, 92), (98, 34, 172), (152, 82, 238), (204, 152, 255), (238, 218, 255)]
COPPER = [(82, 38, 18), (126, 64, 30), (172, 96, 48), (210, 130, 70), (236, 168, 102)]
RUST = [(48, 70, 62), (66, 94, 82)]
SKIN = [(40, 66, 38), (54, 86, 48), (70, 106, 60), (88, 126, 74)]
SHIRT = [(20, 54, 60), (30, 74, 82), (42, 94, 104), (56, 114, 124)]
PANTS = [(38, 28, 66), (52, 40, 88), (68, 54, 110), (86, 70, 132)]
DARK = (12, 9, 18)

# --- Noise, laid out in three dimensions

def hash3(x, y, z, s):
    h = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791) ^ (s * 2654435761)
    h &= 0xFFFFFFFF
    h ^= h >> 13
    h = (h * 1274126177) & 0xFFFFFFFF
    h ^= h >> 16
    return h / 0xFFFFFFFF

def noise(x, y, z, s):
    xi, yi, zi = math.floor(x), math.floor(y), math.floor(z)
    sm = lambda t: t * t * (3 - 2 * t)
    u, v, w = sm(x - xi), sm(y - yi), sm(z - zi)
    acc = 0.0
    for dx in (0, 1):
        for dy in (0, 1):
            for dz in (0, 1):
                acc += (u if dx else 1 - u) * (v if dy else 1 - v) * (w if dz else 1 - w) * hash3(xi + dx, yi + dy, zi + dz, s)
    return acc

FIXED = {"top": 1, "bottom": 1, "west": 0, "east": 0, "north": 2, "south": 2}

# --- Materials: each takes a texel's point (in its part's own space), its face, its cube and a random source, and gives
# its colour and its glow (or None). Patterns that run across the whole creature (stone blocks, cracks, flesh) shift
# the point by where its part sits (world()), so they carry on from part to part.

def world(p, cube):
    o = cube["offset"]
    return (p[0] + o[0], p[1] + o[1], p[2] + o[2])

def crack_at(p, width, seed):
    if width <= 0: return None
    n = noise(p[0] * 0.22, p[1] * 0.22, p[2] * 0.22, seed + 7)
    d = abs(n - 0.5)
    if d < width * 0.3: return 3
    if d < width: return 2
    return None

def stone(pal=STONE, cell=2, crack=0.0, seed=1):
    def f(p, face, cube, rng):
        p = world(p, cube)
        c = crack_at(p, crack, seed)
        if c == 3: return VIOLET[2], VIOLET[4]
        if c == 2: return VIOLET[0], VIOLET[2]
        cells = [math.floor(v / cell) for v in p]
        tone = 1 + int(hash3(*cells, seed) * 3)
        fixed = FIXED[face]
        frac = [p[i] / cell - cells[i] for i in range(3)]
        e = 0.5 / cell + 1e-6
        if fixed != 1 and frac[1] < e: tone += 1          # the top edge of each block catches the light
        elif any(i != fixed and i != 1 and frac[i] < e for i in range(3)): tone -= 1
        r = rng.random()
        if r < 0.08: tone -= 1
        elif r < 0.14: tone += 1
        if face == "bottom": tone -= 1
        if face == "top": tone += 1
        return pal[max(0, min(len(pal) - 1, tone))], None
    return f

def glow(level=2):
    def f(p, face, cube, rng):
        t = level + (1 if rng.random() < 0.3 else 0)
        return VIOLET[max(0, t - 2)], VIOLET[min(4, t)]
    return f

def copper():
    def f(p, face, cube, rng):
        y0, y1 = cube["origin"][1], cube["origin"][1] + cube["size"][1]
        tone = 2
        if face == "top": tone = 3
        elif face == "bottom": tone = 1
        elif p[1] - y0 < 1: tone = 3
        elif y1 - p[1] < 1: tone = 1
        r = rng.random()
        if r < 0.07: return RUST[rng.randrange(2)], None
        if r < 0.12: tone -= 1
        elif r < 0.18: tone += 1
        return COPPER[max(0, min(4, tone))], None
    return f

def flesh(pal=SKIN, seed=3):
    def f(p, face, cube, rng):
        p = world(p, cube)
        t = 1 + int(noise(p[0] * 0.7, p[1] * 0.7, p[2] * 0.7, seed) * 3)
        if rng.random() < 0.1: t -= 1
        if face == "bottom": t -= 1
        return pal[max(0, min(len(pal) - 1, t))], None
    return f

def torn(cloth, under, seed=5, holes=0.28):
    """Cloth with holes worn through to what's under it."""
    def f(p, face, cube, rng):
        w = world(p, cube)
        if noise(w[0] * 0.55, w[1] * 0.55, w[2] * 0.55, seed) < holes: return under(p, face, cube, rng)
        return cloth(p, face, cube, rng)
    return f

def split(flesh_side, stone_side, at=0.0, seed=9):
    """Half unmade: stone where x is past a ragged line near `at` (the creature's left), flesh on the other side."""
    def f(p, face, cube, rng):
        edge = at + 1.4 * (noise(p[1] * 0.45, p[2] * 0.45, 0.5, seed) - 0.5) * 2
        return (stone_side if p[0] > edge else flesh_side)(p, face, cube, rng)
    return f

def by_height(bands):
    """A material by height: [(below y, material), ...], the last for everything lower."""
    def f(p, face, cube, rng):
        for y, m in bands:
            if p[1] < y: return m(p, face, cube, rng)
        return bands[-1][1](p, face, cube, rng)
    return f

def tipped(body, from_y, upward=False):
    """A rod or tine whose end glows: below from_y (or above it, if upward), brighter toward the end."""
    def f(p, face, cube, rng):
        lit = p[1] < from_y if upward else p[1] > from_y
        if lit:
            far = (from_y - p[1]) if upward else (p[1] - from_y)
            t = 1 + min(3, int(far))
            return VIOLET[min(4, t - 1)], VIOLET[min(4, t)]
        return body(p, face, cube, rng)
    return f

DECAL = {"k": (DARK, None), "d": (STONE[0], None), "s": (STONE[2], None), "v": (VIOLET[0], VIOLET[1]),
         "V": (VIOLET[1], VIOLET[2]), "P": (VIOLET[2], VIOLET[3]), "W": (VIOLET[3], VIOLET[4]),
         "c": (COPPER[1], None), "C": (COPPER[2], None), "O": (COPPER[3], None), "g": (SKIN[0], None)}

# --- Models

class Model:
    def __init__(self, name, scale=1.0):
        self.name, self.scale, self.parts, self.by = name, scale, [], {}

    def part(self, name, parent=None, pivot=(0, 0, 0), rot=(0, 0, 0)):
        p = {"name": name, "parent": parent, "pivot": list(pivot), "rotation": list(rot), "cubes": []}
        self.parts.append(p); self.by[name] = p
        return name

    def cube(self, part, origin, size, mat, inflate=0.0, decals=None):
        assert all(float(s).is_integer() and s > 0 for s in size), size
        self.by[part]["cubes"].append({"origin": list(origin), "size": [int(s) for s in size], "inflate": inflate,
                                       "mat": mat, "decals": decals or {}})

    def mirror(self, src, dst, pivot):
        """A copy of part src on the other side: its cubes mirrored across x, at pivot."""
        s = self.by[src]
        self.part(dst, s["parent"], pivot, s["rotation"])
        for c in s["cubes"]:
            o = c["origin"]
            self.cube(dst, (-(o[0] + c["size"][0]), o[1], o[2]), c["size"], c["mat"], c["inflate"],
                      {k: [r[::-1] for r in v] for k, v in c["decals"].items()})

    def offset(self, name):
        """Where a part's pivot sits, adding up its parents' (rotations aside): for laying out the stone."""
        x = y = z = 0.0
        while name:
            p = self.by[name]; x += p["pivot"][0]; y += p["pivot"][1]; z += p["pivot"][2]; name = p["parent"]
        return x, y, z

def faces(c):
    (u, v), (w, h, d) = c["uv"], c["size"]
    x0, y0, z0 = c["origin"]; x1, y1, z1 = x0 + w, y0 + h, z0 + d
    return {
        "top": (u + d, v, w, d, lambda i, j: (x0 + i + .5, y0, z1 - j - .5)),
        "bottom": (u + d + w, v, w, d, lambda i, j: (x0 + i + .5, y1, z1 - j - .5)),
        "west": (u, v + d, d, h, lambda i, j: (x0, y0 + j + .5, z1 - i - .5)),
        "north": (u + d, v + d, w, h, lambda i, j: (x0 + i + .5, y0 + j + .5, z0)),
        "east": (u + d + w, v + d, d, h, lambda i, j: (x1, y0 + j + .5, z0 + i + .5)),
        "south": (u + 2 * d + w, v + d, w, h, lambda i, j: (x1 - i - .5, y0 + j + .5, z1)),
    }

def pack(m):
    cubes = [c for p in m.parts for c in p["cubes"]]
    order = sorted(cubes, key=lambda c: -(c["size"][2] + c["size"][1]))
    for W in (64, 128, 256):
        x = y = shelf = 0
        fits = True
        for c in order:
            w, h, d = c["size"]
            rw, rh = 2 * (d + w), d + h
            if rw > W: fits = False; break
            if x + rw > W: x, y, shelf = 0, y + shelf, 0
            c["uv"] = (x, y); x += rw; shelf = max(shelf, rh)
        H = 16
        while H < y + shelf: H *= 2
        if fits and H <= W: return W, H
    raise ValueError(m.name + " doesn't fit")

def paint(m, seed):
    W, H = pack(m)
    base = Image.new("RGBA", (W, H), (0, 0, 0, 0)); lit = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    bp, lp = base.load(), lit.load()
    rng = random.Random(seed)
    for part in m.parts:
        for c in part["cubes"]:
            c["offset"] = m.offset(part["name"])
            for face, (fu, fv, fw, fh, at) in faces(c).items():
                decal = c["decals"].get(face)
                if decal: assert len(decal) == fh and all(len(r) == fw for r in decal), (m.name, part["name"], face, fw, fh)
                for j in range(fh):
                    for i in range(fw):
                        x, y, z = at(i, j)
                        ch = decal[j][i] if decal else "."
                        if ch != ".": col, g = DECAL[ch]
                        else: col, g = c["mat"]((x, y, z), face, c, rng)
                        bp[fu + i, fv + j] = col + (255,)
                        if g: lp[fu + i, fv + j] = g + (255,)
    return base, lit

def geometry(m, W, H):
    return {"texture": [W, H], "parts": [{
        "name": p["name"], "parent": p["parent"], "pivot": p["pivot"], "rotation": p["rotation"],
        "cubes": [{"uv": list(c["uv"]), "origin": c["origin"], "size": c["size"], "inflate": c["inflate"]} for c in p["cubes"]]}
        for p in m.parts]}

# --- The creatures

CRACKED = stone(crack=0.014)
PLAIN = stone()

def zombie():
    m = Model("entropy_zombie")
    rock = stone(crack=0.018, seed=2)
    m.part("head")
    m.cube("head", (-4, -8, -4), (8, 8, 8), split(flesh(SKIN), rock), decals={"north": [
        "........",
        "........",
        "........",
        ".kk...V.",
        ".kg..PW.",
        "........",
        ".kkk....",
        "........"]})
    m.cube("head", (1, -9, -4.5), (4, 2, 5), rock)
    m.cube("head", (4, -7.5, -3.5), (1, 5, 5), rock)
    m.part("hat", "head")
    m.part("body")
    m.cube("body", (-4, 0, -2), (8, 12, 4), split(torn(flesh(SHIRT, 4), flesh(SKIN)), rock, at=0.5))
    m.cube("body", (1.5, -0.5, -2.5), (3, 4, 5), rock)
    m.part("right_arm", pivot=(-5, 2, 0))
    m.cube("right_arm", (-3, -2, -2), (4, 12, 4), by_height([(2, torn(flesh(SHIRT, 4), flesh(SKIN), holes=0.2)), (99, flesh(SKIN))]))
    m.part("left_arm", pivot=(5, 2, 0))
    m.cube("left_arm", (-1, -2, -2), (4, 12, 4), rock)
    m.cube("left_arm", (-1.5, -2.5, -2.5), (5, 5, 5), rock)
    m.cube("left_arm", (-1.5, 3.5, -2.5), (5, 7, 5), rock)
    m.cube("left_arm", (-1.5, 5, -2.5), (5, 2, 5), copper(), inflate=0.3)
    m.part("right_leg", pivot=(-1.9, 12, 0))
    m.cube("right_leg", (-2, 0, -2), (4, 12, 4), by_height([(8, torn(flesh(PANTS, 6), flesh(SKIN), holes=0.22)), (99, flesh(SKIN))]))
    m.part("left_leg", pivot=(1.9, 12, 0))
    m.cube("left_leg", (-2, 0, -2), (4, 12, 4), by_height([(5, torn(flesh(PANTS, 6), rock, holes=0.3)), (99, rock)]))
    return m

def skeleton():
    m = Model("entropy_skeleton")
    bone = stone(crack=0.016, seed=4)
    m.part("head")
    m.cube("head", (-4, -8, -4), (8, 8, 8), bone, decals={"north": [
        "........",
        "........",
        "........",
        ".kk..kk.",
        ".kv..vk.",
        "...kk...",
        "..k.k.k.",
        "........"]})
    m.part("hat", "head")
    m.part("body")
    m.cube("body", (-1, 0, -1), (2, 12, 2), bone)
    for y in (1, 3):
        m.cube("body", (-4, y, -2), (8, 1, 4), bone)
    m.cube("body", (-3.5, 5, -2), (7, 1, 4), bone)
    m.cube("body", (-3.5, 9, -2), (7, 2, 4), bone)
    m.cube("body", (-4.5, -0.5, -2), (2, 2, 4), copper())
    m.cube("body", (2.5, -0.5, -2), (2, 2, 4), copper())
    m.cube("body", (-0.5, 0.5, -2.5), (1, 6, 1), copper())
    m.cube("body", (-1.5, 2, -2.6), (3, 1, 1), copper())
    m.part("right_arm", pivot=(-5, 2, 0))
    m.cube("right_arm", (-1, -2, -1), (2, 12, 2), bone)
    m.cube("right_arm", (-1, 5, -1), (2, 1, 2), copper(), inflate=0.4)
    # The blade, grown from the hand, angled down and forward.
    m.part("blade", "right_arm", pivot=(0, 9.5, 0), rot=(45, 0, 0))
    m.cube("blade", (-1.5, -1, -1.5), (3, 2, 1), copper())
    edge = lambda n: ["V" + "." * (n - 2) + "P", "k" * n, "V" + "." * (n - 2) + "V"]
    m.cube("blade", (-0.5, -1.5, -12.5), (1, 3, 11), stone(crack=0.02, seed=12),
           decals={"west": [".P.v..P..v.", "...........", ".v..P..v.P."], "east": [".v.P..v..P.", "...........", ".P..v..P.v."]})
    m.cube("blade", (-0.5, -1, -14.5), (1, 2, 2), stone(crack=0.02, seed=12), decals={"north": ["P", "V"]})
    m.part("left_arm", pivot=(5, 2, 0))
    m.cube("left_arm", (-1, -2, -1), (2, 12, 2), bone)
    for side, x in (("right_leg", -2), ("left_leg", 2)):
        m.part(side, pivot=(x, 12, 0))
        m.cube(side, (-1, 0, -1), (2, 12, 2), bone)
        m.cube(side, (-1.5, 5, -1.5), (3, 2, 3), bone)
    return m

def blaze():
    m = Model("entropy_blaze")
    rock = stone(crack=0.018, seed=6)
    m.part("head")
    m.cube("head", (-4, -4, -4), (8, 8, 8), rock, decals={"north": [
        "...v....",
        "...v....",
        "....v...",
        ".VPP.PPV",
        "........",
        "....v...",
        "...v....",
        "........"]})
    for i in range(12):
        name = f"part{i}"
        ring, step = (9, 1.0) if i < 4 else (7, 1.0) if i < 8 else (5, 1.0)
        a = [0, math.pi / 4, 0.47123894][i // 4] + (i % 4) * step
        y = [-2 + math.cos(i * 2 * 0.25), 2 + math.cos(i * 2 * 0.25), 11 + math.cos(i * 1.5 * 0.5)][i // 4]
        m.part(name, pivot=(round(math.cos(a) * ring, 3), round(y, 3), round(math.sin(a) * ring, 3)))
        m.cube(name, (0, 0, 0), (3, 10, 3), tipped(stone(seed=20 + i), 6.5))
        if i in (1, 6, 9):
            m.cube(name, (0, 2, 0), (3, 1, 3), copper(), inflate=0.35)
    return m

BUCKLE = ["OC", "Ck"]

def resonator():
    m = Model("resonator", scale=1.25)
    rock = stone(crack=0.014, seed=8)
    m.part("body", pivot=(0, 12, 0))
    m.cube("body", (-4, -2, -2.5), (8, 3, 5), rock)
    m.cube("body", (-3, -6, -2), (6, 4, 4), rock, decals={"north": ["..VV..", "..PP..", "..VP..", "...V.."]})
    m.cube("body", (-6, -13, -3), (12, 7, 6), rock, decals={"north": [
        "............",
        ".kkkk..kkkk.",
        "......V.....",
        ".kkkk.PV.kkk",
        "......VP....",
        ".kkk..PW.kk.",
        ".....VPV...."]})
    for y in (-12.5, -9.5):
        m.cube("body", (-1, y, -3.5), (2, 2, 1), copper(), decals={"north": BUCKLE})
    m.cube("body", (-1, -5.5, -2.5), (2, 2, 1), copper(), decals={"north": BUCKLE})
    m.cube("body", (-2, -14, -2), (4, 1, 4), stone(seed=9))
    m.cube("body", (-9.5, -14.5, -3.5), (4, 4, 7), stone(BLUE, seed=10))
    m.cube("body", (5.5, -14.5, -3.5), (4, 4, 7), stone(BLUE, seed=11))
    m.part("head", "body", pivot=(0, -14, -0.5))
    m.cube("head", (-3.5, -6, -3.5), (7, 6, 7), rock, decals={"north": [
        ".......",
        ".PV.VP.",
        ".VV.VV.",
        ".......",
        ".k.k.k.",
        ".kkkkk."]})
    m.cube("head", (-4, -8, -4), (8, 3, 8), stone(seed=13))
    # The tuning forks: the right one tall, the left one smaller and uneven.
    m.part("right_fork", "body", pivot=(-7.5, -14.5, 0))
    m.cube("right_fork", (-1, -2, -1), (2, 2, 2), PLAIN)
    m.cube("right_fork", (-1.5, -3, -1.5), (3, 1, 3), copper())
    m.cube("right_fork", (-3, -5, -1), (6, 2, 2), PLAIN)
    for x in (-3, 1):
        m.cube("right_fork", (x, -12, -1), (2, 7, 2), tipped(PLAIN, -10, upward=True))
    m.part("left_fork", "body", pivot=(7.5, -14.5, 0))
    m.cube("left_fork", (-1, -2, -1), (2, 2, 2), PLAIN)
    m.cube("left_fork", (-1.5, -3, -1.5), (3, 1, 3), copper())
    m.cube("left_fork", (-2.5, -4.5, -1), (5, 2, 2), PLAIN)
    m.cube("left_fork", (-2.5, -9.5, -1), (2, 5, 2), tipped(PLAIN, -8, upward=True))
    m.cube("left_fork", (0.5, -8.5, -1), (2, 4, 2), tipped(PLAIN, -7, upward=True))
    m.part("right_arm", "body", pivot=(-8, -12, 0))
    m.cube("right_arm", (-2, -1, -2), (4, 7, 4), rock)
    m.cube("right_arm", (-2, 2, -2), (4, 1, 4), copper(), inflate=0.35)
    m.cube("right_arm", (-2.5, 6, -2.5), (5, 7, 5), rock)
    m.cube("right_arm", (-2.5, 10.5, -2.5), (5, 2, 5), copper(), inflate=0.3, decals={"north": [".OCO.", ".CkC."]})
    m.cube("right_arm", (-2.5, 13, -2.5), (5, 3, 5), stone(seed=14))
    m.cube("right_arm", (-2.5, 16, -2.5), (2, 3, 2), stone(seed=15))
    m.cube("right_arm", (0.5, 16, -2.5), (2, 3, 2), stone(seed=16))
    m.mirror("right_arm", "left_arm", (8, -12, 0))
    m.part("right_leg", "body", pivot=(-2.5, 0, 0))
    m.cube("right_leg", (-2, 0, -2.5), (4, 5, 5), rock)
    m.cube("right_leg", (-2, 4, -2.5), (4, 1, 5), copper(), inflate=0.3)
    m.cube("right_leg", (-2, 5, -2), (4, 5, 4), rock)
    m.cube("right_leg", (-2, 8.5, -2), (4, 1, 4), copper(), inflate=0.3)
    m.cube("right_leg", (-2.5, 10, -3.5), (5, 2, 6), stone(seed=17))
    m.mirror("right_leg", "left_leg", (2.5, 0, 0))
    # The jet pack, on its back.
    m.part("jetpack", "body", pivot=(0, -10, 3))
    m.cube("jetpack", (-3.5, -3, 0), (7, 8, 3), stone(BLUE, seed=18))
    m.cube("jetpack", (-3.5, 1, 0), (7, 1, 3), copper(), inflate=0.3)
    for x in (-3, 1):
        m.cube("jetpack", (x, 5, 0.5), (2, 3, 2), tipped(stone(BLUE, seed=19), 6.5))
    return m

# Where Entropy's broken hand rests, in model space: (-10.5, 6, -2) in the torso, which stands at (0, 12, 0) leaning
# forward by the hunch. Entropy.java and EntropyModel.java use the same point.
MODELS = [zombie, skeleton, blaze, resonator]

# --- Spawn eggs, the Paralysis icon and the projectiles

EGG = [
    "......kkkk......",
    ".....kbbbbk.....",
    "....kbbbbbbk....",
    "...kbbbbbbbbk...",
    "...kbbbbbbbbk...",
    "..kbbbbbbbbbbk..",
    "..kbbbbbbbbbbk..",
    ".kbbbbbbbbbbbbk.",
    ".kbbbbbbbbbbbbk.",
    ".kbbbbbbbbbbbbk.",
    ".kbbbbbbbbbbbbk.",
    "..kbbbbbbbbbbk..",
    "..kbbbbbbbbbbk..",
    "...kbbbbbbbbk...",
    "....kkbbbbkk....",
    "......kkkk......"]
EGGS = {  # base, spots, spot positions
    "entropy_zombie": (SKIN[2], STONE[3], VIOLET[2]),
    "entropy_skeleton": (STONE[4], STONE[1], VIOLET[2]),
    "entropy_blaze": (STONE[3], COPPER[3], VIOLET[3]),
    "resonator": (BLUE[3], COPPER[3], VIOLET[3]),
}

def egg(base, spot, gleam, seed):
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); px = img.load()
    inside = [(x, y) for y in range(16) for x in range(16) if EGG[y][x] == "b"]
    for x, y in inside:
        f = 1.18 - 0.03 * (x + y) * 0.9
        px[x, y] = tuple(max(0, min(255, int(c * f))) for c in base) + (255,)
    for y in range(16):
        for x in range(16):
            if EGG[y][x] == "k": px[x, y] = tuple(int(c * 0.35) for c in base) + (255,)
    spots = rng.sample([p for p in inside if 3 <= p[1] <= 13], 9)
    for i, (x, y) in enumerate(spots):
        px[x, y] = (gleam if i % 3 == 0 else spot) + (255,)
    px[6, 3] = px[5, 4] = tuple(min(255, int(c * 1.5) + 20) for c in base) + (255,)
    return img

PARALYSIS = [  # a tuning fork, ringing
    "..................",
    "....V........V....",
    "...PV.W....W.VP...",
    "...PV..W..W..VP...",
    "...PV........VP...",
    "...PV........VP...",
    "...PV........VP...",
    "...PVV......VVP...",
    "....PVVVVVVVVP....",
    ".....PVVVVVVP.....",
    "........VP........",
    "........VP........",
    ".......cCOc.......",
    "........VP........",
    "........VP........",
    "........VP........",
    "........VV........",
    ".................."]

def paralysis_icon():
    img = Image.new("RGBA", (18, 18), (0, 0, 0, 0)); px = img.load()
    for y, row in enumerate(PARALYSIS):
        for x, ch in enumerate(row):
            if ch != ".": px[x, y] = (DECAL[ch][1] or DECAL[ch][0]) + (255,)
    return img

# --- Icons for the lasting effects of Entropy's weapons (entropy/EntropyWeapon), each a shape in its weapon's color,
# lit from the top and outlined dark. A shape is a test for a point in (-1, 1) squared, y down.
def resonant_arc():
    """A jagged crescent of violet-white lightning, for the Resonator's arc."""
    rng = random.Random(77)
    n = 32
    img = Image.new("RGBA", (n, n), (0, 0, 0, 0)); px = img.load()
    for y in range(n):
        for x in range(n):
            dx, dy = x + 0.5 - n / 2, y + 0.5 - n / 2
            r = math.hypot(dx, dy); a = math.atan2(dy, dx)
            if dx > 6: continue
            jag = 1.3 * math.sin(a * 9) + rng.uniform(-0.6, 0.6)
            band = abs(r - 11 - jag)
            if band < 0.8: px[x, y] = (246, 236, 255, 255)
            elif band < 1.8: px[x, y] = VIOLET[3] + (230,)
            elif band < 2.8: px[x, y] = VIOLET[2] + (150,)
            elif band < 3.6 and rng.random() < 0.4: px[x, y] = VIOLET[2] + (80,)
    return img

def entropy_bolt():
    n = 16
    img = Image.new("RGBA", (n, n), (0, 0, 0, 0)); px = img.load()
    for y in range(n):
        for x in range(n):
            r = math.hypot(x + 0.5 - n / 2, y + 0.5 - n / 2)
            if r < 2.2: px[x, y] = (244, 230, 255, 255)
            elif r < 4: px[x, y] = VIOLET[3] + (240,)
            elif r < 5.6: px[x, y] = VIOLET[2] + (190,)
            elif r < 7: px[x, y] = VIOLET[1] + (110,)
    return img

def draw(root):
    """root: the textures folder (assets/eternalblade2/textures)."""
    geo = os.path.join(os.path.dirname(root), "geometry")
    os.makedirs(geo, exist_ok=True)
    os.makedirs(os.path.join(root, "entity/construct"), exist_ok=True)
    for i, make in enumerate(MODELS):
        m = make()
        base, lit = paint(m, 100 + i)
        base.save(os.path.join(root, f"entity/construct/{m.name}.png"))
        lit.save(os.path.join(root, f"entity/construct/{m.name}_glow.png"))
        with open(os.path.join(geo, f"{m.name}.json"), "w") as f:
            json.dump(geometry(m, *base.size), f, indent=1)
            f.write("\n")
    os.makedirs(os.path.join(root, "item"), exist_ok=True)
    for i, (name, (b, s, g)) in enumerate(EGGS.items()):
        egg(b, s, g, 200 + i).save(os.path.join(root, f"item/{name}_spawn_egg.png"))
    os.makedirs(os.path.join(root, "mob_effect"), exist_ok=True)
    paralysis_icon().save(os.path.join(root, "mob_effect/paralysis.png"))
    resonant_arc().save(os.path.join(root, "entity/construct/resonant_arc.png"))
    entropy_bolt().save(os.path.join(root, "entity/construct/entropy_bolt.png"))

# --- A preview: each model drawn from the front and a little to its left, lit from the upper left, glow on top.

def matmul(a, b): return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]
def apply(mx, v): return [sum(mx[i][k] * v[k] for k in range(3)) for i in range(3)]
def rot(rx, ry, rz):
    rx, ry, rz = (math.radians(a) for a in (rx, ry, rz))
    X = [[1, 0, 0], [0, math.cos(rx), -math.sin(rx)], [0, math.sin(rx), math.cos(rx)]]
    Y = [[math.cos(ry), 0, math.sin(ry)], [0, 1, 0], [-math.sin(ry), 0, math.cos(ry)]]
    Z = [[math.cos(rz), -math.sin(rz), 0], [math.sin(rz), math.cos(rz), 0], [0, 0, 1]]
    return matmul(Z, matmul(Y, X))

def render(m, base, lit, yaw=-28, pitch=12, k=14):
    world = {}
    for p in m.parts:
        R = rot(*p["rotation"]); t = p["pivot"]
        if p["parent"]:
            PR, PT = world[p["parent"]]
            world[p["name"]] = (matmul(PR, R), [PT[i] + apply(PR, t)[i] for i in range(3)])
        else:
            world[p["name"]] = (R, list(t))
    view = matmul(rot(pitch, 0, 0), rot(0, yaw, 0))
    light = [-0.5, -0.7, -0.5]
    quads = []
    bp, lp = base.load(), lit.load()
    for p in m.parts:
        R, T = world[p["name"]]
        for c in p["cubes"]:
            g = c["inflate"]
            for face, (fu, fv, fw, fh, at) in faces(c).items():
                for j in range(fh):
                    for i in range(fw):
                        pts = []
                        for di, dj in ((0, 0), (1, 0), (1, 1), (0, 1)):
                            x, y, z = at(i + di - .5, j + dj - .5)
                            o, s = c["origin"], c["size"]
                            x = o[0] - g + (x - o[0]) * (s[0] + 2 * g) / s[0]
                            y = o[1] - g + (y - o[1]) * (s[1] + 2 * g) / s[1]
                            z = o[2] - g + (z - o[2]) * (s[2] + 2 * g) / s[2]
                            w = [T[q] + apply(R, (x, y, z))[q] for q in range(3)]
                            pts.append(apply(view, w))
                        a, b, cc = pts[0], pts[1], pts[2]
                        nrm = [(b[1] - a[1]) * (cc[2] - a[2]) - (b[2] - a[2]) * (cc[1] - a[1]),
                               (b[2] - a[2]) * (cc[0] - a[0]) - (b[0] - a[0]) * (cc[2] - a[2]),
                               (b[0] - a[0]) * (cc[1] - a[1]) - (b[1] - a[1]) * (cc[0] - a[0])]
                        ln = math.sqrt(sum(v * v for v in nrm)) or 1
                        nrm = [v / ln for v in nrm]
                        col = bp[fu + i, fv + j]
                        gl = lp[fu + i, fv + j]
                        if gl[3]: shade, col = 1.0, gl
                        else: shade = 0.55 + 0.45 * abs(sum(nrm[q] * light[q] for q in range(3))) / math.sqrt(sum(v * v for v in light))
                        depth = sum(pp[2] for pp in pts) / 4
                        quads.append((depth, [(pp[0], pp[1]) for pp in pts], tuple(int(v * shade) for v in col[:3])))
    xs = [x for _, ps, _ in quads for x, _ in ps]; ys = [y for _, ps, _ in quads for _, y in ps]
    W, H = int((max(xs) - min(xs)) * k) + 20, int((max(ys) - min(ys)) * k) + 20
    img = Image.new("RGB", (W, H), (34, 30, 44)); d = ImageDraw.Draw(img)
    for _, ps, col in sorted(quads, key=lambda q: -q[0]):
        d.polygon([((x - min(xs)) * k + 10, (y - min(ys)) * k + 10) for x, y in ps], fill=col)
    return img

if __name__ == "__main__":
    # With --preview <dir>, a picture of each model instead.
    if len(sys.argv) > 2 and sys.argv[1] == "--preview":
        out = sys.argv[2]
        os.makedirs(out, exist_ok=True)
        for i, make in enumerate(MODELS):
            m = make()
            base, lit = paint(m, 100 + i)
            base.resize((base.width * 4, base.height * 4), Image.NEAREST).save(os.path.join(out, f"{m.name}_tex.png"))
            render(m, base, lit, k=12).save(os.path.join(out, f"{m.name}.png"))
            print(m.name, base.size, sum(len(p["cubes"]) for p in m.parts), "cubes")
    else:
        draw(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../mod/src/main/resources/assets/eternalblade2/textures"))
