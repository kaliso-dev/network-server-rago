#!/usr/bin/env python3
"""Pictures of the maps the plugin makes: a top view and an isometric view of each, and a sheet of all.

The plans come from the test MapDumpTest of rago-bedwars (no server needed):

    RAGO_MAP_DUMP=/tmp/maps ./gradlew :rago-bedwars:test --tests 'gg.rago.bedwars.MapDumpTest'
    python3 tools/map-render/render_maps.py /tmp/maps out/            # every map
    python3 tools/map-render/render_maps.py /tmp/maps out/ RagoBlaze  # only these

Each map gives out/<world>-top.png (seen from above, shaded by height, its points marked) and
out/<world>-iso.png (seen from the south-east, from above), and out/sheet-top.png and
out/sheet-iso.png put them all side by side. Needs numpy and pillow.
"""
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

# --- Colours of the blocks of Minecraft 1.8 (average of their textures, by id and data) -------------

DYE = [(221, 221, 221), (219, 125, 62), (179, 80, 188), (107, 138, 201), (177, 166, 39), (65, 174, 56),
       (208, 132, 153), (64, 64, 64), (154, 161, 161), (46, 110, 137), (126, 61, 181), (46, 56, 141),
       (79, 50, 31), (53, 70, 27), (150, 52, 48), (25, 22, 22)]
CLAY = [(209, 178, 161), (161, 83, 37), (149, 88, 108), (113, 108, 137), (186, 133, 35), (103, 117, 52),
        (161, 78, 78), (57, 42, 35), (135, 106, 97), (86, 91, 91), (118, 70, 86), (74, 59, 91), (77, 51, 35),
        (76, 83, 42), (143, 61, 46), (37, 22, 16)]
PLANKS = [(156, 127, 78), (103, 77, 46), (195, 179, 123), (154, 110, 77), (169, 91, 51), (61, 39, 18)]
# poppy, blue orchid, allium, azure bluet, the tulips (red, orange, white, pink), oxeye daisy
FLOWERS = [(200, 40, 30), (60, 160, 220), (190, 110, 220), (220, 225, 230), (210, 50, 40), (230, 130, 40),
           (230, 235, 235), (240, 170, 200), (235, 235, 215)]
LOGS = [(102, 81, 50), (45, 29, 13), (206, 206, 201), (87, 67, 26), (103, 96, 86), (52, 40, 23)]
LEAVES = [(60, 120, 40), (52, 82, 52), (88, 125, 60), (48, 130, 30), (70, 110, 40), (50, 95, 30)]
STONE = [(125, 125, 125), (153, 114, 99), (159, 115, 98), (188, 188, 188), (192, 192, 194), (131, 131, 131),
         (132, 134, 133)]
STONE_BRICK = [(122, 122, 122), (115, 121, 105), (118, 117, 118), (119, 119, 119)]
SLABS = [(160, 160, 160), (218, 210, 158), (156, 127, 78), (122, 122, 122), (146, 99, 86), (122, 122, 122),
         (44, 22, 26), (236, 233, 226)]

BASE = {
    1: (125, 125, 125), 2: (95, 159, 53), 3: (134, 96, 67), 4: (122, 122, 122), 6: (70, 130, 40),
    7: (84, 84, 84), 8: (47, 67, 244), 9: (47, 67, 244), 10: (212, 90, 18), 11: (212, 90, 18),
    12: (219, 211, 160), 13: (126, 124, 122), 14: (143, 140, 125), 15: (136, 130, 127), 16: (115, 115, 115),
    19: (195, 195, 78), 20: (218, 240, 244), 21: (102, 112, 134), 22: (38, 67, 137), 23: (110, 110, 110),
    24: (218, 210, 158), 25: (100, 67, 50), 26: (142, 22, 22), 27: (150, 120, 70), 28: (130, 110, 90),
    29: (110, 110, 100), 30: (220, 220, 220), 31: (90, 140, 50), 32: (124, 79, 25), 33: (110, 110, 100),
    37: (220, 220, 40), 38: (200, 40, 30), 39: (150, 112, 82), 40: (200, 50, 50), 41: (249, 236, 78),
    42: (219, 219, 219), 45: (146, 99, 86), 46: (170, 60, 40), 47: (107, 88, 57), 48: (103, 121, 103),
    49: (20, 18, 29), 50: (255, 214, 90), 51: (230, 120, 20), 52: (27, 42, 53), 54: (162, 116, 46),
    55: (180, 20, 10), 56: (129, 140, 143), 57: (97, 219, 213), 58: (130, 100, 60), 59: (180, 170, 70),
    60: (115, 75, 45), 61: (96, 96, 96), 62: (96, 96, 96), 63: (156, 127, 78), 64: (156, 127, 78),
    65: (156, 127, 78), 66: (130, 115, 95), 67: (122, 122, 122), 68: (156, 127, 78), 69: (110, 100, 80),
    70: (125, 125, 125), 71: (200, 200, 200), 72: (156, 127, 78), 73: (133, 107, 107), 74: (170, 80, 80),
    75: (120, 20, 10), 76: (220, 40, 20), 77: (125, 125, 125), 78: (240, 251, 251), 79: (125, 173, 255),
    80: (240, 251, 251), 81: (13, 99, 22), 82: (159, 164, 177), 83: (148, 192, 101), 84: (100, 67, 50),
    85: (156, 127, 78), 86: (192, 118, 21), 87: (111, 54, 53), 88: (84, 64, 51), 89: (249, 212, 156),
    90: (90, 20, 200), 91: (215, 150, 40), 92: (230, 210, 200), 93: (150, 150, 150), 94: (170, 140, 140),
    96: (126, 93, 45), 97: (125, 125, 125), 99: (141, 106, 83), 100: (182, 37, 36), 101: (110, 110, 110),
    103: (151, 153, 36), 104: (120, 150, 40), 105: (120, 150, 40), 106: (60, 110, 30), 107: (156, 127, 78),
    108: (146, 99, 86), 109: (122, 122, 122), 110: (111, 99, 105), 111: (40, 110, 40), 112: (44, 22, 26),
    113: (44, 22, 26), 114: (44, 22, 26), 115: (130, 20, 20), 116: (100, 40, 50), 117: (120, 110, 90),
    118: (60, 60, 60), 119: (20, 20, 30), 120: (88, 115, 96), 121: (221, 223, 165), 122: (12, 9, 15),
    123: (70, 43, 26), 124: (186, 140, 90), 127: (130, 90, 30), 128: (218, 210, 158), 129: (117, 137, 124),
    130: (30, 40, 40), 131: (130, 120, 100), 132: (200, 200, 200), 133: (81, 217, 117), 134: (103, 77, 46),
    135: (195, 179, 123), 136: (154, 110, 77), 137: (180, 135, 105), 138: (117, 220, 215), 140: (118, 65, 51),
    141: (90, 150, 40), 142: (90, 150, 40), 143: (156, 127, 78), 144: (200, 200, 200), 145: (68, 68, 68),
    146: (162, 116, 46), 147: (249, 236, 78), 148: (219, 219, 219), 149: (150, 150, 150), 150: (170, 140, 140),
    151: (130, 116, 94), 152: (171, 27, 9), 153: (125, 84, 79), 154: (70, 70, 70), 155: (236, 233, 226),
    156: (236, 233, 226), 157: (130, 110, 90), 158: (110, 110, 110), 163: (169, 91, 51), 164: (61, 39, 18),
    165: (120, 200, 101), 167: (200, 200, 200), 169: (172, 199, 190), 170: (166, 139, 12), 172: (150, 92, 66),
    173: (19, 19, 19), 174: (165, 195, 245), 175: (90, 140, 50), 176: (220, 220, 220), 177: (220, 220, 220),
    178: (130, 116, 94), 179: (166, 85, 30), 180: (166, 85, 30), 181: (166, 85, 30), 182: (166, 85, 30),
    183: (103, 77, 46), 184: (195, 179, 123), 185: (154, 110, 77), 186: (61, 39, 18), 187: (169, 91, 51),
    188: (103, 77, 46), 189: (195, 179, 123), 190: (154, 110, 77), 191: (61, 39, 18), 192: (169, 91, 51),
    193: (103, 77, 46), 194: (195, 179, 123), 195: (154, 110, 77), 196: (169, 91, 51), 197: (61, 39, 18),
}

# How a block is drawn: a whole cube, half a cube, a thin post, flat on the ground, or not at all.
FULL, SLAB, POST, FLAT, SKIP = range(5)
POSTS = {6, 30, 31, 32, 37, 38, 39, 40, 50, 51, 59, 63, 65, 68, 69, 75, 76, 77, 83, 85, 101, 102, 104, 105, 106,
         107, 113, 115, 127, 131, 139, 140, 141, 142, 143, 144, 160, 175, 176, 177, 183, 184, 185, 186, 187, 188,
         189, 190, 191, 192, 64, 71, 193, 194, 195, 196, 197, 117}
FLATS = {27, 28, 55, 66, 70, 72, 78, 96, 111, 132, 147, 148, 157, 167, 171, 93, 94, 149, 150, 151, 178}
SLABS_IDS = {44, 126, 182}
SKIPS = {0, 36, 166, 90, 119}
# Blocks seen through: they hide nothing behind them.
SEE_THROUGH = POSTS | FLATS | SLABS_IDS | SKIPS | {8, 9, 18, 20, 26, 53, 54, 67, 79, 95, 108, 109, 114, 128, 130,
                                                    134, 135, 136, 146, 156, 161, 163, 164, 165, 180}
GLASS = {20, 95, 102, 160, 79}

BACKGROUND = (22, 25, 33)
GRID = (32, 36, 46)
FONT_PATHS = ["/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
              "C:/Windows/Fonts/arial.ttf", "/Library/Fonts/Arial.ttf"]

TEAM = {"red": (176, 46, 38), "blue": (60, 68, 170), "green": (128, 199, 31), "yellow": (254, 216, 61),
        "aqua": (22, 156, 156), "white": (249, 255, 254), "pink": (243, 139, 170), "gray": (71, 79, 82),
        "orange": (249, 128, 29), "purple": (137, 50, 184), "forest": (94, 124, 22), "sky": (58, 179, 218),
        "brown": (131, 84, 50), "silver": (157, 157, 151), "magenta": (199, 78, 189), "black": (29, 29, 33)}


def colour(block, data):
    """The colour of a block of this id and data."""
    if block in (35, 171):
        return DYE[data & 15]
    if block in (95, 160):
        r, g, b = DYE[data & 15]
        return (int(r * 0.7 + 255 * 0.3), int(g * 0.7 + 255 * 0.3), int(b * 0.7 + 255 * 0.3))
    if block == 159:
        return CLAY[data & 15]
    if block in (5, 125, 126):
        return PLANKS[(data & 7) % 6]
    if block == 17:
        return LOGS[data & 3]
    if block == 162:
        return LOGS[4 + (data & 1)]
    if block == 18:
        return LEAVES[data & 3]
    if block == 161:
        return LEAVES[4 + (data & 1)]
    if block == 1:
        return STONE[data % 7]
    if block == 98:
        return STONE_BRICK[data & 3]
    if block in (43, 44):
        return SLABS[data & 7]
    if block == 3:
        return [(134, 96, 67), (119, 85, 59), (90, 63, 28)][min(data, 2)]
    if block == 12:
        return (219, 211, 160) if data == 0 else (169, 88, 33)
    if block == 24:
        return (218, 210, 158)
    if block == 155:
        return (236, 233, 226) if data != 1 else (231, 228, 219)
    if block == 168:
        return [(99, 156, 151), (99, 171, 158), (51, 92, 75)][min(data, 2)]
    if block == 97:
        return STONE_BRICK[0]
    if block == 139:
        return (122, 122, 122) if data == 0 else (103, 121, 103)
    if block == 38:
        return FLOWERS[min(data, len(FLOWERS) - 1)]
    if block == 31:
        return (90, 140, 50) if data != 2 else (70, 120, 45)
    return BASE.get(block, (160, 160, 160))


def kind(block, data):
    if block in SKIPS:
        return SKIP
    if block in SLABS_IDS:
        return SLAB
    if block in POSTS:
        return POST
    if block in FLATS:
        return FLAT
    return FULL


def shade(rgb, k):
    return tuple(max(0, min(255, int(c * k))) for c in rgb)


def font(size, bold=False):
    paths = FONT_PATHS[1:2] + FONT_PATHS if bold else FONT_PATHS
    for path in paths:
        if os.path.exists(path):
            return ImageFont.truetype(path, size)
    return ImageFont.load_default()


# --- Reading the plans ---------------------------------------------------------------------------------

BLOCK = np.dtype([("x", ">i2"), ("y", ">i2"), ("z", ">i2"), ("id", "u1"), ("data", "u1")])


class Plan:
    """The blocks of a map in a box: ids and data by (x, y, z) from its lowest corner."""

    def __init__(self, folder, world):
        raw = np.fromfile(os.path.join(folder, world + ".blocks"), dtype=BLOCK)
        self.world = world
        self.count = len(raw)
        self.lo = np.array([raw["x"].min(), raw["y"].min(), raw["z"].min()], dtype=int)
        self.hi = np.array([raw["x"].max(), raw["y"].max(), raw["z"].max()], dtype=int)
        size = self.hi - self.lo + 1
        self.ids = np.zeros(size, dtype=np.uint8)
        self.data = np.zeros(size, dtype=np.uint8)
        xs, ys, zs = raw["x"] - self.lo[0], raw["y"] - self.lo[1], raw["z"] - self.lo[2]
        self.ids[xs, ys, zs] = raw["id"]
        self.data[xs, ys, zs] = raw["data"]
        self.points = []
        self.limits = {}
        path = os.path.join(folder, world + ".points")
        if os.path.exists(path):
            with open(path, encoding="utf-8") as f:
                for line in f:
                    parts = line.split()
                    if len(parts) != 5:
                        continue
                    k, label, x, y, z = parts[0], parts[1], float(parts[2]), float(parts[3]), float(parts[4])
                    if k == "limit":
                        self.limits[label] = int(y)
                    else:
                        self.points.append((k, label, x, y, z))

    @property
    def size(self):
        return self.hi - self.lo + 1


def lut():
    """Colour and kind of every (id, data)."""
    colours = np.zeros((256, 16, 3), dtype=np.float32)
    kinds = np.zeros((256, 16), dtype=np.uint8)
    for b in range(256):
        for d in range(16):
            colours[b, d] = colour(b, d)
            kinds[b, d] = kind(b, d)
    return colours, kinds


COLOURS, KINDS = lut()
SEE = np.zeros(256, dtype=bool)
SEE[list(SEE_THROUGH)] = True
SHOWN = np.ones(256, dtype=bool)
SHOWN[list(SKIPS)] = False


# --- Top view --------------------------------------------------------------------------------------------

def top_view(plan, target=1400):
    X, Y, Z = plan.size
    scale = max(2, min(16, int(target / max(X, Z))))
    shown = SHOWN[plan.ids]
    has = shown.any(axis=1)
    top = np.where(has, Y - 1 - np.argmax(shown[:, ::-1, :], axis=1), -1)
    xs, zs = np.meshgrid(np.arange(X), np.arange(Z), indexing="ij")
    ys = np.clip(top, 0, None)
    ids = plan.ids[xs, ys, zs]
    data = plan.data[xs, ys, zs]
    rgb = COLOURS[ids, data & 15]
    valid = top >= 0
    if valid.any():
        lo, hi = top[valid].min(), top[valid].max()
    else:
        lo, hi = 0, 1
    height = (top - lo) / max(1, hi - lo)
    light = 0.72 + 0.34 * height
    # the relief: lighter where the column north-west of it is lower, darker where it is higher
    nw = np.full_like(top, -1)
    nw[1:, 1:] = top[:-1, :-1]
    relief = np.where(nw < 0, 1.06, np.where(nw > top, 0.84, np.where(nw < top, 1.08, 1.0)))
    rgb = np.clip(rgb * (light * relief)[..., None], 0, 255)
    img = np.zeros((Z, X, 3), dtype=np.uint8)
    img[:] = BACKGROUND
    # chunk lines in the void, to read sizes (every 16 blocks of the world)
    for i in range(X):
        if (i + plan.lo[0]) % 16 == 0:
            img[:, i] = GRID
    for k in range(Z):
        if (k + plan.lo[2]) % 16 == 0:
            img[k, :] = GRID
    out = rgb.transpose(1, 0, 2).astype(np.uint8)
    mask = valid.T
    img[mask] = out[mask]
    picture = Image.fromarray(img).resize((X * scale, Z * scale), Image.NEAREST)
    draw = ImageDraw.Draw(picture)
    for k, label, x, y, z in plan.points:
        px = (x - plan.lo[0]) * scale
        pz = (z - plan.lo[2]) * scale
        mark(draw, k, label, px, pz, max(4, scale * 1.3))
    return picture, scale


def mark(draw, k, label, px, pz, r):
    team = TEAM.get(label)
    if k == "spawn":
        draw.ellipse([px - r, pz - r, px + r, pz + r], fill=team or (255, 255, 255), outline=(255, 255, 255), width=2)
    elif k == "bed":
        draw.rectangle([px - r, pz - r, px + r, pz + r], fill=team or (255, 255, 255), outline=(0, 0, 0), width=2)
    elif k == "generator":
        draw.polygon([(px, pz - r), (px + r, pz + r), (px - r, pz + r)], fill=(230, 230, 230), outline=team or (0, 0, 0))
    elif k in ("diamond", "emerald"):
        fill = (90, 230, 230) if k == "diamond" else (60, 220, 100)
        draw.polygon([(px, pz - r), (px + r, pz), (px, pz + r), (px - r, pz)], fill=fill, outline=(0, 0, 0))
    elif k == "spectators":
        draw.line([px - r, pz, px + r, pz], fill=(255, 255, 255), width=1)
        draw.line([px, pz - r, px, pz + r], fill=(255, 255, 255), width=1)


# --- Isometric view ------------------------------------------------------------------------------------

def sprites(w):
    """For a tile w pixels wide: masks of the faces of a cube, a slab, a post and a flat block."""
    h = w // 2
    size = (w, w)  # a cube is w wide and w tall (top w/2, sides w/2)

    def poly(points):
        img = Image.new("L", (w, w + 1), 0)
        ImageDraw.Draw(img).polygon(points, fill=255)
        return np.array(img)[:w] > 0

    q = w / 4
    cube_top = poly([(w / 2, 0), (w, q), (w / 2, h), (0, q)])
    cube_left = poly([(0, q), (w / 2, h), (w / 2, w), (0, w - q)])
    cube_right = poly([(w, q), (w / 2, h), (w / 2, w), (w, w - q)])
    cube_left &= ~cube_top
    cube_right &= ~cube_top & ~cube_left
    # a slab: the cube pushed down by a quarter of a tile (half its height)
    s = h / 2
    slab_top = poly([(w / 2, s), (w, q + s), (w / 2, h + s), (0, q + s)])
    slab_left = poly([(0, q + s), (w / 2, h + s), (w / 2, w), (0, w - q)]) & ~slab_top
    slab_right = poly([(w, q + s), (w / 2, h + s), (w / 2, w), (w, w - q)]) & ~slab_top & ~slab_left
    # a post: a thin column in the middle of the cube
    t = max(1, w / 6)
    c = w / 2
    post_top = poly([(c, q - t / 2), (c + t, q), (c, q + t / 2), (c - t, q)])
    post_left = poly([(c - t, q), (c, q + t / 2), (c, w - q + t / 2), (c - t, w - q)]) & ~post_top
    post_right = poly([(c + t, q), (c, q + t / 2), (c, w - q + t / 2), (c + t, w - q)]) & ~post_top & ~post_left
    # flat: the top face lying on the floor of the cube
    flat_top = poly([(w / 2, h), (w, q + h), (w / 2, w), (0, q + h)])
    none = np.zeros((w, w), dtype=bool)
    return {FULL: (cube_top, cube_left, cube_right), SLAB: (slab_top, slab_left, slab_right),
            POST: (post_top, post_left, post_right), FLAT: (flat_top, none, none)}, size


def iso_view(plan, target=1800):
    X, Y, Z = plan.size
    w = int(target / max(1, (X + Z) / 2))
    w = max(4, min(24, w - w % 4))
    h = w // 2
    q = w // 4
    ids, data = plan.ids, plan.data
    present = SHOWN[ids]
    see = SEE[ids] | ~present
    # a block is drawn when one of its three faces seen from the south-east, above, is open
    open_up = np.ones_like(present)
    open_up[:, :-1, :] = see[:, 1:, :]
    open_x = np.ones_like(present)
    open_x[:-1, :, :] = see[1:, :, :]
    open_z = np.ones_like(present)
    open_z[:, :, :-1] = see[:, :, 1:]
    drawn = present & (open_up | open_x | open_z)
    xs, ys, zs = np.nonzero(drawn)
    order = np.argsort(xs + ys + zs, kind="stable")
    xs, ys, zs = xs[order], ys[order], zs[order]
    width = (X + Z) * w // 2 + 2 * w
    height = (X + Z) * q + Y * h + 3 * w
    canvas = np.zeros((height, width, 3), dtype=np.float32)
    canvas[:] = BACKGROUND
    masks, _ = sprites(w)
    ox = Z * w // 2 + w
    oy = Y * h + w
    noise = ((xs * 73856093) ^ (ys * 19349663) ^ (zs * 83492791)) % 17
    noise = 0.94 + noise.astype(np.float32) * 0.0075
    for i in range(len(xs)):
        x, y, z = int(xs[i]), int(ys[i]), int(zs[i])
        b, d = int(ids[x, y, z]), int(data[x, y, z]) & 15
        k = int(KINDS[b, d])
        if k == SLAB and d & 8:
            k = FULL if b != 44 else SLAB
        top, left, right = masks[k]
        base = COLOURS[b, d] * noise[i]
        sx = ox + (x - z) * w // 2 - w // 2
        sy = oy + (x + z) * q - y * h - h
        region = canvas[sy:sy + w, sx:sx + w]
        if b in GLASS:
            for m, f in ((top, 1.0), (left, 0.82), (right, 0.66)):
                region[m] = region[m] * 0.5 + base * f * 0.5
        else:
            region[top] = base
            region[left] = base * 0.80
            region[right] = base * 0.62
    picture = Image.fromarray(np.clip(canvas, 0, 255).astype(np.uint8))
    draw = ImageDraw.Draw(picture)
    for k, label, x, y, z in plan.points:
        if k not in ("spawn", "bed", "diamond", "emerald"):
            continue
        px = ox + ((x - plan.lo[0]) - (z - plan.lo[2])) * w / 2
        py = oy + ((x - plan.lo[0]) + (z - plan.lo[2])) * q - (y - plan.lo[1]) * h
        mark(draw, k, label, px, py - h, max(4, w * 0.45))
    # crop the empty edges
    arr = np.array(picture)
    used = np.any(np.abs(arr.astype(int) - BACKGROUND).sum(axis=2) > 6, axis=1)
    cols = np.any(np.abs(arr.astype(int) - BACKGROUND).sum(axis=2) > 6, axis=0)
    if used.any() and cols.any():
        r0, r1 = np.argmax(used), len(used) - np.argmax(used[::-1])
        c0, c1 = np.argmax(cols), len(cols) - np.argmax(cols[::-1])
        pad = w * 2
        picture = picture.crop((max(0, c0 - pad), max(0, r0 - pad), min(picture.width, c1 + pad),
                                min(picture.height, r1 + pad)))
    return picture, len(xs)


# --- Captions and sheets ---------------------------------------------------------------------------------

def caption(picture, title, lines):
    big, small = font(30, True), font(18)
    top = 18 + 38 + 26 * len(lines) + 10
    out = Image.new("RGB", (max(picture.width, 900), picture.height + top), BACKGROUND)
    draw = ImageDraw.Draw(out)
    draw.text((20, 14), title, fill=(255, 255, 255), font=big)
    for i, line in enumerate(lines):
        draw.text((20, 56 + 26 * i), line, fill=(200, 205, 215), font=small)
    out.paste(picture, ((out.width - picture.width) // 2, top))
    return out


def facts(plan):
    X, Y, Z = plan.size
    teams = sorted({p[1] for p in plan.points if p[0] == "spawn"})
    parts = [f"{X} x {Z} blocks, {Y} high (y {plan.lo[1]} to {plan.hi[1]})", f"{plan.count:,} blocks".replace(",", " ")]
    if "build" in plan.limits:
        parts.append(f"build limit y {plan.limits['build']}")
    if "void" in plan.limits:
        parts.append(f"void y {plan.limits['void']}")
    line2 = f"{len(teams)} spawns: {', '.join(teams)}" if teams else "no team spawn"
    return [" · ".join(parts), line2]


def sheet(pictures, path, columns=4, cell=520):
    if not pictures:
        return
    rows = math.ceil(len(pictures) / columns)
    label = font(22, True)
    out = Image.new("RGB", (columns * cell, rows * (cell + 34)), BACKGROUND)
    draw = ImageDraw.Draw(out)
    for i, (name, picture) in enumerate(pictures):
        thumb = picture.copy()
        thumb.thumbnail((cell - 16, cell - 16), Image.LANCZOS)
        cx, cy = (i % columns) * cell, (i // columns) * (cell + 34)
        out.paste(thumb, (cx + (cell - thumb.width) // 2, cy + 34 + (cell - thumb.height) // 2))
        draw.text((cx + 10, cy + 6), name, fill=(255, 255, 255), font=label)
    out.save(path, optimize=True)


def main():
    if len(sys.argv) < 3:
        print(__doc__)
        sys.exit(1)
    folder, out = sys.argv[1], sys.argv[2]
    only = set(sys.argv[3:])
    os.makedirs(out, exist_ok=True)
    worlds = sorted(f[:-7] for f in os.listdir(folder) if f.endswith(".blocks"))
    tops, isos = [], []
    for world in worlds:
        if only and world not in only:
            continue
        plan = Plan(folder, world)
        top, scale = top_view(plan)
        iso, drawn = iso_view(plan)
        lines = facts(plan)
        caption(top, world + " (top view)", lines + [f"{scale} px a block; north up; circles spawns, squares beds"]) \
            .save(os.path.join(out, world + "-top.png"), optimize=True)
        caption(iso, world + " (isometric, from the south-east)", lines).save(os.path.join(out, world + "-iso.png"),
                                                                           optimize=True)
        tops.append((world, top))
        isos.append((world, iso))
        print(f"{world}: {plan.count} blocks, {drawn} drawn in the isometric view")
    if not only:
        sheet(tops, os.path.join(out, "sheet-top.png"))
        sheet(isos, os.path.join(out, "sheet-iso.png"))


if __name__ == "__main__":
    main()
