"""Ada Vane's texture (entity/ada/ada.png, and ada_asleep.png with her eyes closed), for her model: the slim player
model with shapes of her own. Brought over from the first pack's tools/gen/ada_art.py for her place at home
(home/AdaAtHome, client/AdaModel); there she blinks with the eyes-closed one. Change this script, not the pictures, then
run it.

A Meridian engineer, drawn so she can't be mistaken for anyone else at a distance: copper-red hair, long at the back,
in a thick braid over her right shoulder tied with a pale blue ribbon; a long ivory engineer's coat down to her shins,
trimmed in pale blue (her color, as her name is when she speaks: Ada.COLOR), open over a charcoal waistcoat; flying
goggles pushed up on her head; tall boots. On her coat, over her heart, the Meridian's badge, a spot of violet light.
A fair, freckled face, lashes and rose lips.

The texture is 128 x 64. Its left half is laid out like a vanilla 64 x 64 skin with slim arms: each part a box
unfolded round its texture offset (right, front, left, back; top and bottom above), its overlay (hair, coat, sleeves,
coat skirts) at the second offset. Its right half holds the shapes her model (client/AdaModel.java) adds so she
has an outline of her own: her hair's fullness behind her head and its fall down her back, her braid, her goggles'
lenses and her coat's tail.
"""
import os, random
from PIL import Image

HAIR = [(92, 32, 20), (134, 52, 26), (174, 78, 36), (208, 112, 56)]
SKIN = [(204, 150, 122), (228, 178, 150), (240, 196, 170), (248, 214, 192)]
BLUSH, FRECKLE = (232, 164, 150), (196, 128, 96)
EYE_WHITE, IRIS, LASH, LIPS = (240, 238, 234), (64, 116, 176), (52, 26, 22), (184, 92, 96)
COAT = [(150, 144, 132), (186, 180, 166), (214, 208, 194), (234, 230, 220)]
TRIM = [(96, 140, 196), (143, 184, 255)]
VEST = [(42, 42, 50), (58, 58, 68), (74, 74, 86)]
SHIRT = [(222, 218, 210), (244, 242, 236)]
TROUSERS = [(44, 46, 56), (58, 60, 72)]
LEATHER = [(30, 22, 20), (48, 34, 28), (70, 50, 38)]
BRASS = [(140, 104, 44), (190, 150, 70), (228, 196, 110)]
GLASS = [(110, 170, 220), (170, 214, 245)]
VIOLET = [(120, 70, 220), (196, 160, 255)]


class Box:
    """A box of the player model, w x h x d, its texture at (u, v): where each face lies on the skin."""

    def __init__(self, u, v, w, h, d):
        self.u, self.v, self.w, self.h, self.d = u, v, w, h, d

    def face(self, name):
        u, v, w, h, d = self.u, self.v, self.w, self.h, self.d
        return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
                "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + d + w + d, v + d, w, h)}[name]


HEAD, HAT = Box(0, 0, 8, 8, 8), Box(32, 0, 8, 8, 8)
BODY, JACKET = Box(16, 16, 8, 12, 4), Box(16, 32, 8, 12, 4)
RIGHT_ARM, RIGHT_SLEEVE = Box(40, 16, 3, 12, 4), Box(40, 32, 3, 12, 4)
LEFT_ARM, LEFT_SLEEVE = Box(32, 48, 3, 12, 4), Box(48, 48, 3, 12, 4)
RIGHT_LEG, RIGHT_PANTS = Box(0, 16, 4, 12, 4), Box(0, 32, 4, 12, 4)
LEFT_LEG, LEFT_PANTS = Box(16, 48, 4, 12, 4), Box(0, 48, 4, 12, 4)
# Ada's own shapes, in the right half (see AdaModel.createLayer).
HAIR_BACK, HAIR_NAPE, HAIR_FALL = Box(64, 0, 8, 8, 1), Box(64, 10, 9, 4, 3), Box(64, 18, 8, 6, 2)
BRAID, LENS, COAT_TAIL = Box(90, 0, 2, 9, 1), Box(104, 0, 2, 2, 1), Box(64, 28, 9, 9, 1)
SIDES = ("right", "front", "left", "back")
FACES = SIDES + ("top", "bottom")


def jitter(rng, c, amount=0.05):
    f = 1 + rng.uniform(-amount, amount)
    return tuple(max(0, min(255, int(x * f))) for x in c[:3]) + (255,)


def paint(px, box, face, fn):
    """Calls fn(x, y, w, h) for each pixel of a face, x across it and y down; sets what it returns (None: nothing)."""
    fu, fv, w, h = box.face(face)
    for y in range(h):
        for x in range(w):
            c = fn(x, y, w, h)
            if c is not None:
                px[fu + x, fv + y] = c if len(c) == 4 else c + (255,)


def front_of(face, x, w):
    """How near the front of the body column x of a side face lies, 0 (back) to 1 (front)."""
    if face == "right": return x / (w - 1)
    if face == "left": return 1 - x / (w - 1)
    return 1.0 if face == "front" else 0.0


def hair_px(rng, x, y):
    """Hair: strands running down, lighter where the light catches them."""
    strand = (x * 5 + y // 3) % 4
    return jitter(rng, HAIR[3] if strand == 0 and y % 3 == 0 else HAIR[2] if strand < 2 else HAIR[1], 0.04)


def braid_px(rng, x, y):
    """A braid two pixels wide: its plaits crossing one way, then the other."""
    return HAIR[3] if (x + y) % 2 == 0 else HAIR[1] if y % 2 else jitter(rng, HAIR[2], 0.04)


def head(px, rng, eyes_open):
    hair = lambda x, y, w, h: hair_px(rng, x, y)
    paint(px, HEAD, "top", hair)
    paint(px, HEAD, "back", hair)
    paint(px, HEAD, "bottom", lambda x, y, w, h: SKIN[0])

    def side(face):
        def fn(x, y, w, h):
            f = front_of(face, x, w)
            if y <= 1 or f < 0.6: return hair(x, y, w, h)
            if f < 0.8 and y in (3, 4): return SKIN[0]            # her ear
            if f == 1.0 and y <= 5: return hair(x, y, w, h)       # a lock in front of it
            return jitter(rng, SKIN[1], 0.02)
        return fn
    paint(px, HEAD, "right", side("right"))
    paint(px, HEAD, "left", side("left"))

    def face(x, y, w, h):
        if y == 0: return hair(x, y, w, h)
        if y == 1 and x <= 5: return hair(x, y, w, h)          # her fringe, swept to her right
        if y == 2 and x <= 2: return HAIR[2] if x < 2 else HAIR[3]
        if x in (0, 7) and y <= 6: return hair(x, y, w, h)    # hair framing her face
        if y == 3:
            if x in (1, 6): return LASH                          # her lashes, at the outer corners
            if x in (2, 5): return HAIR[1]                        # brows
        if y == 4:
            if eyes_open:
                if x in (2, 5): return IRIS
                if x in (1, 6): return EYE_WHITE
            elif x in (1, 2, 5, 6):
                return LASH
        if y == 5:
            if x in (1, 6): return BLUSH
            if (x, y) in ((2, 5), (5, 5)): return FRECKLE
            if x == 4: return SKIN[1]                              # the shadow of her nose
        if y == 6 and x in (3, 4): return LIPS
        if y == 7: return SKIN[1] if 1 <= x <= 6 else hair(x, y, w, h)
        return jitter(rng, SKIN[2] if 2 <= x <= 5 and 3 <= y <= 5 else SKIN[1], 0.02)
    paint(px, HEAD, "front", face)

    # The hat layer: her hair's volume, long at the back, and her goggles pushed up over her hairline.
    def hat_side(face):
        def fn(x, y, w, h):
            f = front_of(face, x, w)
            if y == 1 and f > 0.1: return jitter(rng, LEATHER[1], 0.05)     # the goggles' strap
            if y == 0 or f < 0.5: return hair(x, y, w, h)
            return None
        return fn
    for side_name in ("right", "left"):
        paint(px, HAT, side_name, hat_side(side_name))
    paint(px, HAT, "back", lambda x, y, w, h: jitter(rng, LEATHER[1], 0.05) if y == 1 and x in (0, 7) else hair(x, y, w, h))
    paint(px, HAT, "top", hair)

    def hat_front(x, y, w, h):
        if y in (0, 1):
            if x in (1, 2, 5, 6):                                    # the lenses: glass in brass
                return GLASS[1] if (x, y) in ((1, 0), (5, 0)) else GLASS[0]
            if x in (3, 4): return BRASS[1] if y == 1 else BRASS[2]   # the bridge
            return BRASS[0]
        if y in (2, 3) and x == 0: return hair(x, y, w, h)          # a loose lock
        return None
    paint(px, HAT, "front", hat_front)


def body(px, rng):
    def front(x, y, w, h):
        if y == 8: return BRASS[2] if x in (3, 4) else jitter(rng, LEATHER[1], 0.05)   # belt and buckle
        if y > 8: return jitter(rng, TROUSERS[1], 0.04)
        if x in (3, 4) and y <= 1: return SHIRT[1]                                      # blouse collar
        if x in (3, 4) and y in (3, 5): return BRASS[1] if x == 3 else VEST[2]          # waistcoat buttons
        return jitter(rng, VEST[1], 0.04)
    paint(px, BODY, "front", front)
    for face in ("right", "left", "back"):
        paint(px, BODY, face, lambda x, y, w, h: jitter(rng, LEATHER[1], 0.05) if y == 8 else
              jitter(rng, TROUSERS[1] if y > 8 else VEST[0], 0.04))
    paint(px, BODY, "top", lambda x, y, w, h: SHIRT[0])
    paint(px, BODY, "bottom", lambda x, y, w, h: TROUSERS[0])

    # The coat: ivory, open down the front, a pale blue collar and lapel. Her braid over her right shoulder is a shape
    # of its own (extras), as is the hair down her back.
    def coat_front(x, y, w, h):
        if x in (3, 4): return None
        if x == 5 and y <= 5: return TRIM[1] if y <= 1 else TRIM[0]                     # lapel
        if (x, y) == (6, 2): return VIOLET[1]                                            # the Meridian badge
        if (x, y) == (6, 3): return VIOLET[0]
        return jitter(rng, COAT[2] if x in (0, 7) else COAT[3], 0.03)
    paint(px, JACKET, "front", coat_front)

    def coat_side(face):
        def fn(x, y, w, h):
            if y == 0: return TRIM[1]
            if face == "right" and y <= 2 and front_of(face, x, w) > 0.6: return braid_px(rng, x, y)  # over the shoulder
            return jitter(rng, COAT[2] if front_of(face, x, w) > 0.5 else COAT[1], 0.03)
        return fn
    paint(px, JACKET, "right", coat_side("right"))
    paint(px, JACKET, "left", coat_side("left"))

    def coat_back(x, y, w, h):
        # Her hair falls between her shoulder blades, to a point.
        if y <= 4 - abs(x - 3.5) + 1.5 and 1 <= x <= 6: return hair_px(rng, x, y)
        if y == 0: return TRIM[1]
        if x in (3, 4) and y > 7: return COAT[0]                 # the vent
        return jitter(rng, COAT[2], 0.03)
    paint(px, JACKET, "back", coat_back)
    paint(px, JACKET, "top", lambda x, y, w, h: braid_px(rng, x, y) if x in (1, 2) else TRIM[1] if y in (0, 3) or x in (0, 7) else None)


def arms(px, rng):
    for arm, sleeve in ((RIGHT_ARM, RIGHT_SLEEVE), (LEFT_ARM, LEFT_SLEEVE)):
        for face in SIDES:
            paint(px, arm, face, lambda x, y, w, h: jitter(rng, LEATHER[1] if y >= 10 else SHIRT[0], 0.05))
            # Coat sleeves to the wrist, a pale blue cuff turned back.
            paint(px, sleeve, face, lambda x, y, w, h: None if y >= 10 else TRIM[1] if y == 9 else TRIM[0] if y == 8 else
                  jitter(rng, COAT[2] if face in ("back", "right" if arm is RIGHT_ARM else "left") else COAT[3], 0.03))
        paint(px, arm, "top", lambda x, y, w, h: COAT[2])
        paint(px, arm, "bottom", lambda x, y, w, h: LEATHER[0])
        paint(px, sleeve, "top", lambda x, y, w, h: COAT[3])


def legs(px, rng):
    for leg, pants, inner in ((RIGHT_LEG, RIGHT_PANTS, 3), (LEFT_LEG, LEFT_PANTS, 0)):
        for face in SIDES:
            def fn(x, y, w, h, face=face):
                if y >= 5:                                             # tall boots
                    if y == 7 and face == "front": return BRASS[1] if x in (1, 2) else LEATHER[0]
                    if y == 5: return LEATHER[2]
                    return jitter(rng, LEATHER[0] if y == 11 else LEATHER[1], 0.05)
                return jitter(rng, TROUSERS[1] if face == "front" else TROUSERS[0], 0.04)
            paint(px, leg, face, fn)

            # The coat's skirts, to her shins, open at the front, hemmed in pale blue.
            def skirt(x, y, w, h, face=face):
                if y > 8: return None
                if face == "front" and x == inner: return None
                if y == 8: return TRIM[0]
                return jitter(rng, COAT[3] if face == "front" else COAT[2] if face != "back" else COAT[1], 0.03)
            paint(px, pants, face, skirt)
        paint(px, leg, "top", lambda x, y, w, h: TROUSERS[0])
        paint(px, leg, "bottom", lambda x, y, w, h: LEATHER[0])


def extras(px, rng):
    """The shapes her model adds: hair, braid, goggles' lenses and the coat's tail."""
    hair = lambda x, y, w, h: hair_px(rng, x, y)
    for face in FACES:
        paint(px, HAIR_BACK, face, hair)
        paint(px, HAIR_NAPE, face, hair)

    # The fall down her back: strands running down, its last row ragged.
    def fall(face):
        def fn(x, y, w, h):
            if y == h - 1 and face in ("back", "front") and x in (0, w - 1): return None
            if y == h - 1 and face in ("right", "left") and x == (0 if face == "right" else w - 1): return None
            return hair_px(rng, x, y + 4)
        return fn
    for face in SIDES:
        paint(px, HAIR_FALL, face, fall(face))
    paint(px, HAIR_FALL, "top", hair)
    paint(px, HAIR_FALL, "bottom", lambda x, y, w, h: None if x in (0, w - 1) else HAIR[1])

    # The braid: plaits down to a pale blue ribbon, and a tuft below it.
    def braid(x, y, w, h):
        if y == h - 2: return TRIM[1] if x == 0 else TRIM[0]
        if y == h - 1: return HAIR[2] if x == 0 else HAIR[1]
        return braid_px(rng, x, y)
    for face in FACES:
        paint(px, BRAID, face, braid)

    # A lens: glass catching the light, in a brass rim.
    paint(px, LENS, "front", lambda x, y, w, h: GLASS[1] if (x, y) == (0, 0) else GLASS[0])
    for face in ("right", "left", "back", "top", "bottom"):
        paint(px, LENS, face, lambda x, y, w, h: BRASS[2] if face == "top" else BRASS[1])

    # The coat's tail: ivory, a vent up the middle, a pale blue hem, lined in a darker ivory.
    def tail_back(x, y, w, h):
        if y == h - 1: return TRIM[0]
        if x == w // 2 and y >= 3: return COAT[0]
        return jitter(rng, COAT[2] if x in (0, w - 1) else COAT[3], 0.03)
    paint(px, COAT_TAIL, "back", tail_back)
    paint(px, COAT_TAIL, "front", lambda x, y, w, h: TRIM[0] if y == h - 1 else jitter(rng, COAT[1], 0.03))
    for face in ("right", "left"):
        paint(px, COAT_TAIL, face, lambda x, y, w, h: TRIM[0] if y == h - 1 else jitter(rng, COAT[2], 0.03))
    paint(px, COAT_TAIL, "top", lambda x, y, w, h: COAT[2])
    paint(px, COAT_TAIL, "bottom", lambda x, y, w, h: TRIM[0])


def skin(eyes_open):
    rng = random.Random(1907)
    img = Image.new("RGBA", (128, 64), (0, 0, 0, 0))
    px = img.load()
    head(px, rng, eyes_open)
    body(px, rng)
    arms(px, rng)
    legs(px, rng)
    extras(px, rng)
    return img


def draw(root):
    """root: the textures folder (assets/eternalblade2/textures)."""
    os.makedirs(os.path.join(root, "entity/ada"), exist_ok=True)
    skin(True).save(os.path.join(root, "entity/ada/ada.png"))
    skin(False).save(os.path.join(root, "entity/ada/ada_asleep.png"))


if __name__ == "__main__":
    draw(os.path.join(os.path.dirname(__file__), "../../mod/src/main/resources/assets/eternalblade2/textures"))
