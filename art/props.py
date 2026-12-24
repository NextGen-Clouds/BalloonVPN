"""The things around Balloon Buddy: coins, gifts, the cloud, level badges and so on."""
import math

import bpy
from mathutils import Vector

from buddy import (BLUE, DEEP, GOLD, INK, LILAC, SKY, VIOLET, WHITE, box, cloth, ellipsoid, empty, gold, logo, mat, plate, revolve,
                   ring, tube)


def steel():
    return mat("steel", (0.55, 0.62, 0.72), rough=0.28, metal=1.0)


def balloon(color=VIOLET):
    m = mat("latex", color, rough=0.24, coat=0.6, sss=0.12)
    prof = []
    for i in range(33):
        a = -math.pi / 2 + math.pi * i / 32
        r, z = math.cos(a), math.sin(a)
        if z < 0:
            r *= 1 - 0.30 * (-z) ** 2.2
            z *= 1.20
        prof.append((r * 0.84, 0.18 + z * 0.92))
    revolve("b", prof, m)
    revolve("k", [(0.0, -0.90), (0.055, -0.92), (0.05, -0.96), (0.13, -1.05), (0.0, -1.03)], m)


def coin(turn=0.0):
    e = empty("coin", (0, 0, 0), (0, 0, turn))
    g, d = gold(0.2), mat("goldd", (0.93, 0.55, 0.12), rough=0.35, metal=0.45, coat=0.3, emit=0.16)
    rx = (math.pi / 2, 0, 0)
    revolve("disc", [(0.0, -0.085), (0.80, -0.085), (0.86, -0.05), (0.86, 0.05), (0.80, 0.085), (0.0, 0.085)], d, parent=e).rotation_euler = rx
    for y in (-0.085, 0.085):
        ring("rim", (0, y, 0), 0.82, (0.095, 0.06), g, rot=rx, parent=e)
    ring("edge", (0, 0, 0), 0.86, (0.075, 0.12), g, ribs=60, amp=0.10, rot=rx, parent=e)
    for y, r in ((-0.10, 0.0), (0.10, math.pi)):
        logo((0, y, 0.0), 1.15, g, parent=e, rot=(0, 0, r), wifi_only=True)


def coins():
    g = gold(0.2)
    spots = [(-0.62, 0.10, 0), (0.0, 0.0, 0), (0.60, 0.12, 0), (-0.30, -0.45, 0), (0.34, -0.42, 0), (-0.02, 0.02, 1), (0.30, -0.10, 1), (-0.34, -0.12, 1), (0.02, -0.12, 2)]
    for i, (x, y, k) in enumerate(spots):
        e = empty("c", (x, y, -0.62 + k * 0.17 + (i % 3) * 0.01), (math.radians(4 * math.sin(i * 2.1)), math.radians(6 * math.cos(i * 1.7)), i))
        ring("e", (0, 0, 0), 0.36, (0.06, 0.075), g, ribs=44, amp=0.12, parent=e)
        revolve("d", [(0, -0.05), (0.36, -0.05), (0.36, 0.05), (0, 0.05)], g, parent=e)
    e = empty("up", (0.10, -0.30, 0.12), (math.radians(78), math.radians(14), math.radians(-16)))
    ring("e", (0, 0, 0), 0.40, (0.065, 0.085), g, ribs=44, amp=0.12, parent=e)
    revolve("d", [(0, -0.05), (0.40, -0.05), (0.40, 0.05), (0, 0.05)], g, parent=e)
    logo((0, 0.0, 0.06), 0.52, g, parent=e, rot=(-math.pi / 2, 0, 0), wifi_only=True)


def gift_box():
    b, r = mat("paper", (0.20, 0.06, 0.92), rough=0.42, sheen=0.2), mat("ribbon", (0.055, 0.012, 0.38), rough=0.30, sheen=0.4)
    box("box", (0, 0, -0.32), (1.44, 1.44, 1.10), 0.07, b, rot=(0, 0, math.radians(-24)))
    e = empty("r", (0, 0, -0.32), (0, 0, math.radians(-24)))
    box("v1", (0, 0, 0), (0.24, 1.47, 1.12), 0.03, r, parent=e)
    box("v2", (0, 0, 0), (1.47, 0.24, 1.12), 0.03, r, parent=e)


def gift_lid():
    b, r = mat("paper", (0.25, 0.085, 1.0), rough=0.42, sheen=0.2), mat("ribbon", (0.055, 0.012, 0.38), rough=0.30, sheen=0.4)
    e = empty("l", (0, 0, 0.32), (0, 0, math.radians(-24)))
    box("lid", (0, 0, 0), (1.58, 1.58, 0.30), 0.07, b, parent=e)
    box("v1", (0, 0, 0.005), (0.24, 1.60, 0.31), 0.03, r, parent=e)
    box("v2", (0, 0, 0.005), (1.60, 0.24, 0.31), 0.03, r, parent=e)
    for sx in (-1, 1):
        tube("bow", [(0, -0.02, 0.50), (sx * 0.30, -0.10, 0.80), (sx * 0.58, -0.04, 0.70), (sx * 0.42, 0.02, 0.50), (0, 0, 0.49)], 0.072, r)
        tube("end", [(0, -0.05, 0.50), (sx * 0.20, -0.36, 0.49), (sx * 0.30, -0.62, 0.48)], 0.06, r)
    ellipsoid("knot", (0, -0.05, 0.54), (0.14, 0.13, 0.12), r)


def chest(opened):
    wood, g = cloth((0.060, 0.016, 0.36), "chest", sheen=0.1, folds=0.0), gold()
    e = empty("chest", (0, 0, -0.45), (0, 0, math.radians(-18)))
    box("base", (0, 0, 0), (1.70, 1.10, 0.80), 0.06, wood, parent=e)
    for x in (-0.74, 0.74):
        box("strap", (x, 0, 0), (0.18, 1.15, 0.85), 0.03, g, parent=e)
    box("edge", (0, 0, 0.385), (1.78, 1.17, 0.10), 0.03, g, parent=e)
    box("foot", (0, 0, -0.385), (1.78, 1.17, 0.09), 0.03, g, parent=e)
    hinge = empty("hinge", (0, 0.55, 0.42), (math.radians(-68 if opened else 0), 0, 0), e)
    lid = empty("lid", (0, -0.55, 0.0), (0, 0, 0), hinge)
    n = 28
    for x0, x1, rad, m in ((-0.85, 0.85, 0.55, wood), (-0.83, -0.65, 0.585, g), (0.65, 0.83, 0.585, g)):
        verts, faces = [], []
        for x in (x0, x1):
            for i in range(n + 1):
                a = math.pi * i / n
                verts.append((x, math.cos(a) * rad, math.sin(a) * rad * 0.82))
        for i in range(n):
            faces.append((i, i + 1, n + 2 + i, n + 1 + i))
        faces += [tuple(range(n + 1)), tuple(reversed(range(n + 1, 2 * n + 2)))]
        from buddy import _object
        o = _object("arc", verts, faces, m, lid)
        o.modifiers.new("b", "BEVEL").width = 0.012
    box("lidedge", (0, 0, 0.03), (1.78, 1.17, 0.08), 0.03, g, parent=lid)
    if opened:
        for i in range(46):
            a, r = i * 2.399, 0.10 * math.sqrt(i)
            k = empty("c", (r * math.cos(a) * 1.08, r * math.sin(a) * 0.62, 0.55 - r * 0.22 + 0.03 * math.sin(i * 5)), (math.sin(i * 3.1) * 0.7, math.cos(i * 1.9) * 0.7, i), e)
            ring("e", (0, 0, 0), 0.155, (0.03, 0.035), g, ribs=30, amp=0.12, parent=k)
            revolve("d", [(0, -0.02), (0.155, -0.02), (0.155, 0.02), (0, 0.02)], g, parent=k)
    else:
        box("lock", (0, -0.60, 0.40), (0.30, 0.10, 0.34), 0.05, g, parent=e)
        ellipsoid("key", (0, -0.665, 0.42), (0.05, 0.02, 0.05), mat("hole", INK, rough=0.5), parent=e)
        box("key2", (0, -0.66, 0.35), (0.035, 0.03, 0.11), 0.01, mat("hole", INK, rough=0.5), parent=e)


def cloud():
    m = mat("cloud", (0.50, 0.48, 0.76), rough=0.85, sss=0.3, sheen=0.4)
    for x, z, r in ((-0.68, -0.10, 0.42), (-0.28, 0.14, 0.56), (0.28, 0.20, 0.60), (0.74, -0.08, 0.42), (0.0, -0.18, 0.46), (-0.38, -0.20, 0.40), (0.42, -0.20, 0.42)):
        ellipsoid("puff", (x, 0.05 * math.sin(x * 9), z), (r, r * 0.8, r), m)


def clock():
    b, face = mat("case", VIOLET, rough=0.3, coat=0.5), mat("face", (0.86, 0.84, 0.98), rough=0.5)
    rx = (math.pi / 2, 0, 0)
    ring("case", (0, 0, 0), 0.70, (0.13, 0.22), b, rot=rx)
    revolve("face", [(0, -0.05), (0.70, -0.05), (0.70, 0.08), (0, 0.08)], face).rotation_euler = rx
    dark = mat("hand", (0.02, 0.03, 0.06), rough=0.4)
    for i in range(12):
        a = i * math.pi / 6
        r = 0.55
        ellipsoid("tick", (r * math.sin(a), -0.10, r * math.cos(a)), (0.035 if i % 3 else 0.05,) * 3, dark if i % 3 else b)
    tube("h", [(0, -0.12, 0), (-0.17, -0.12, 0.22)], 0.042, dark)
    tube("m", [(0, -0.13, 0), (0.30, -0.13, 0.30)], 0.032, dark)
    ellipsoid("pin", (0, -0.14, 0), (0.06, 0.04, 0.06), b)
    for sx in (-1, 1):
        o = ellipsoid("bell", (sx * 0.46, 0, 0.78), (0.24, 0.24, 0.17), steel(), rot=(0, sx * 0.62, 0))
        tube("leg", [(sx * 0.46, 0, -0.62), (sx * 0.62, -0.02, -0.92)], 0.065, steel())
    tube("top", [(-0.16, 0, 0.84), (0, 0, 1.06), (0.16, 0, 0.84)], 0.04, steel())


def empty_balloon():
    m = mat("limp", (0.12, 0.03, 0.70), rough=0.42, sss=0.1, folds=0.9, coat=0.2)
    pts = [(-0.95, 0, -0.05), (-0.60, 0, 0.02), (-0.10, 0, 0.05), (0.35, 0, 0.0), (0.62, 0, -0.06), (0.78, 0, -0.08)]
    o = tube("skin", pts, 0.42, m, taper=[0.35, 1.15, 1.30, 0.80, 0.22, 0.12])
    o.scale = (1, 1.1, 0.62)
    ring("lip", (0.80, 0, -0.04), 0.07, (0.035, 0.035), m, rot=(0, math.pi / 2, 0.1))
    tube("string", [(0.80, 0, -0.06), (1.0, -0.10, -0.14), (0.85, -0.35, -0.16), (1.12, -0.50, -0.16), (1.30, -0.30, -0.16)], 0.016, mat("s", WHITE, rough=0.6))


def laptop():
    shell = mat("alu", (0.045, 0.035, 0.085), rough=0.34, metal=0.5)
    box("base", (0, 0.05, -0.62), (1.70, 1.05, 0.07), 0.03, shell)
    lid = empty("lid", (0, -0.46, -0.60), (math.radians(14), 0, 0))
    box("screen", (0, 0, 0.55), (1.70, 0.06, 1.10), 0.03, shell, parent=lid)
    logo((0, -0.045, 0.56), 0.42, mat("lit", LILAC, emit=1.6), parent=lid)


def bank_card():
    e = empty("card", (0, 0, 0), (math.radians(-8), math.radians(-10), math.radians(20)))
    box("card", (0, 0, 0), (1.70, 0.05, 1.07), 0.022, mat("cardm", (0.095, 0.018, 0.62), rough=0.28, coat=0.8), parent=e)
    box("chip", (-0.52, -0.032, 0.10), (0.27, 0.02, 0.21), 0.009, gold(), parent=e)
    logo((0.58, -0.03, 0.28), 0.30, mat("mark", WHITE, rough=0.4, emit=0.4), parent=e)
    w = mat("ink", (0.75, 0.86, 1.0), rough=0.5)
    for i in range(4):
        box("num", (-0.50 + i * 0.30, -0.030, -0.18), (0.21, 0.012, 0.045), 0.005, w, parent=e)
    box("name", (-0.40, -0.030, -0.36), (0.42, 0.012, 0.035), 0.005, w, parent=e)


def yalda():
    cover, page = cloth((0.050, 0.014, 0.16), "cover", sheen=0.2, folds=0.0), mat("page", (0.86, 0.84, 0.76), rough=0.8)
    g = gold()
    e = empty("book", (-0.38, 0.05, -0.10), (math.radians(-14), 0, math.radians(16)))
    box("pages", (0, 0.0, 0), (0.92, 0.24, 1.26), 0.02, page, parent=e)
    for y in (-0.145, 0.145):
        box("cover", (-0.02, y, 0), (1.00, 0.045, 1.34), 0.02, cover, parent=e)
    box("spine", (-0.50, 0, 0), (0.05, 0.31, 1.34), 0.02, cover, parent=e)
    frame = [(-0.36, 0, -0.54), (0.36, 0, -0.54), (0.36, 0, 0.54), (-0.36, 0, 0.54)]
    for i in range(4):
        a, b = Vector(frame[i]), Vector(frame[(i + 1) % 4])
        tube("fr", [a + Vector((0, -0.175, 0)), b + Vector((0, -0.175, 0))], 0.016, g, parent=e)
    for i in range(8):
        a = i * math.pi / 4
        ellipsoid("ros", (0.13 * math.cos(a), -0.172, 0.13 * math.sin(a)), (0.075, 0.012, 0.035), g, rot=(0, -a, 0), parent=e)
    red = mat("anar", (0.62, 0.012, 0.045), rough=0.34, coat=0.4, sss=0.1)
    c = Vector((0.62, -0.28, -0.46))
    ellipsoid("anar", c, (0.36, 0.36, 0.34), red)
    for i in range(6):
        a = i * math.pi / 3
        ellipsoid("crown", c + Vector((0.075 * math.cos(a), 0.075 * math.sin(a), 0.37)), (0.035, 0.035, 0.085), red, rot=(0.35 * math.sin(a), 0.35 * math.cos(a), 0))


def haftsin():
    revolve("tray", [(0, -0.72), (1.02, -0.72), (1.12, -0.64), (1.08, -0.60), (0, -0.64)], mat("tray", (0.10, 0.03, 0.55), rough=0.25, coat=0.7))
    pot = mat("pot", (0.80, 0.87, 0.97), rough=0.4, coat=0.3)
    revolve("pot", [(0, -0.60), (0.30, -0.60), (0.40, -0.30), (0.36, -0.28), (0, -0.32)], pot).location = (0, 0.25, 0)
    grass = mat("grass", (0.05, 0.46, 0.10), rough=0.5)
    for i in range(70):
        a, r = i * 2.399, 0.038 * math.sqrt(i)
        x, y = r * math.cos(a), 0.25 + r * math.sin(a)
        tube("g", [(x, y, -0.32), (x * 1.15, y, 0.02), (x * 1.5, y + 0.02 * math.sin(i), 0.36 + 0.10 * math.sin(i * 1.3))], 0.018, grass, taper=[1, 0.9, 0.2])
    ring("bow", (0, 0.25, -0.20), 0.335, (0.03, 0.045), mat("red", (0.75, 0.02, 0.06), rough=0.35))
    red = mat("apple", (0.72, 0.015, 0.03), rough=0.25, coat=0.6)
    ellipsoid("apple", (-0.60, -0.22, -0.38), (0.25, 0.25, 0.23), red)
    tube("stalk", [(-0.60, -0.22, -0.18), (-0.57, -0.22, -0.06)], 0.016, mat("bark", (0.06, 0.03, 0.02), rough=0.8))
    revolve("bowl", [(0, -0.60), (0.18, -0.60), (0.24, -0.42), (0.21, -0.40), (0, -0.46)], pot).location = (0.62, -0.18, 0)
    for i in range(9):
        a, r = i * 2.399, 0.05 * math.sqrt(i)
        ellipsoid("seer", (0.62 + r * math.cos(a), -0.18 + r * math.sin(a), -0.38 + 0.02 * math.cos(i)), (0.055, 0.055, 0.065), mat("garlic", (0.90, 0.88, 0.95), rough=0.5))
    for x in (-0.12, 0.18):
        ellipsoid("sekke", (x, -0.52, -0.58), (0.12, 0.12, 0.025), gold())


def badge(level):
    tint = [(0.24, 0.20, 0.52), (0.16, 0.05, 0.90), (0.56, 0.56, 0.80), GOLD, GOLD][level]
    metal = gold(0.27) if level > 2 else mat("medal", tint, rough=0.27, metal=0.6, coat=0.5)
    core = mat("core", [(0.05, 0.035, 0.16), (0.050, 0.014, 0.34), (0.045, 0.022, 0.28), (0.050, 0.014, 0.26), (0.085, 0.018, 0.56)][level], rough=0.3, coat=0.8)
    pts = [(0.86 * math.cos(math.pi / 6 + i * math.pi / 3), 0.86 * math.sin(math.pi / 6 + i * math.pi / 3)) for i in range(6)]
    plate("rim", pts, (0, 0, 0), 0.12, 0.09, metal)
    plate("core", [(x * 0.80, y * 0.80) for x, y in pts], (0, -0.10, 0), 0.12, 0.03, core)
    y = -0.215
    mark = mat("sym", (0.86, 0.93, 1.0), rough=0.25, metal=0.2, emit=0.25) if level < 3 else gold(0.2)
    if level == 0:
        logo((0, y, 0.0), 0.72, mark)
    elif level == 1:
        star = []
        for i in range(8):
            r = 0.44 if i % 2 == 0 else 0.13
            star.append((r * math.sin(i * math.pi / 4), r * math.cos(i * math.pi / 4)))
        plate("star", star, (0, y, 0), 0.05, 0.02, mark)
    elif level == 2:
        for sx in (-1, 1):
            for i, (w, z) in enumerate(((0.50, 0.12), (0.41, 0.0), (0.30, -0.11))):
                tube("wing", [(sx * 0.10, y, z - 0.06), (sx * (0.10 + w * 0.5), y, z), (sx * (0.10 + w), y, z + 0.10)], 0.055, mark, taper=[1, 1, 0.35])
        ellipsoid("hub", (0, y, 0), (0.12, 0.06, 0.15), mark)
    elif level == 3:
        ring("wheel", (0, y, 0), 0.27, (0.045, 0.045), mark, rot=(math.pi / 2, 0, 0))
        for i in range(4):
            a = i * math.pi / 4
            tube("spoke", [(-0.44 * math.cos(a), y, -0.44 * math.sin(a)), (0.44 * math.cos(a), y, 0.44 * math.sin(a))], 0.032, mark)
        ellipsoid("hub", (0, y, 0), (0.10, 0.06, 0.10), mark)
    else:
        plate("crown", [(-0.40, -0.24), (0.40, -0.24), (0.47, 0.22), (0.21, 0.02), (0, 0.36), (-0.21, 0.02), (-0.47, 0.22)], (0, y, 0), 0.06, 0.025, mark)
        for x, z in ((-0.47, 0.25), (0, 0.39), (0.47, 0.25)):
            ellipsoid("ball", (x, y, z), (0.065, 0.05, 0.065), mark)
        for sx in (-1, 1):
            for i in range(5):
                a = math.radians(-62 + i * 24)
                ellipsoid("laurel", (sx * 1.02 * math.cos(a), 0.0, 0.98 * math.sin(a)), (0.075, 0.05, 0.17), gold(), rot=(0, sx * (a - 0.35), 0))


def hand():
    """A hand holding on to an edge, for peeking over a card."""
    from buddy import shell
    ellipsoid("palm", (0, 0, 0.02), (0.40, 0.30, 0.30), shell())
    for x in (-0.285, -0.095, 0.095, 0.285):
        ellipsoid("finger", (x, -0.24, -0.16), (0.105, 0.13, 0.22), shell(), power=2.4)


def melon():
    """Yalda table: slices of watermelon."""
    skin, rind, flesh, seed = mat("skin", (0.02, 0.16, 0.05), rough=0.4), mat("rind", (0.62, 0.78, 0.50), rough=0.5), mat("flesh", (0.80, 0.03, 0.07), rough=0.45, sss=0.2), mat("seed", (0.01, 0.006, 0.01), rough=0.3)
    for i, (x, r) in enumerate(((-0.55, -0.28), (0.0, 0.0), (0.55, 0.30))):
        e = empty("slice", (x, 0.12 * abs(i - 1), 0), (math.radians(-12), r, 0))
        for rad, th, m in ((0.98, 0.20, skin), (0.93, 0.205, rind), (0.86, 0.21, flesh)):
            pts = [(0.0, 0.52)] + [(rad * math.sin(math.radians(a)), 0.52 - rad * math.cos(math.radians(a))) for a in range(-32, 33, 4)]
            plate("p", pts, (0, 0, 0), th, 0.012, m, parent=e)
        for sx, sz in ((-0.12, -0.02), (0.13, -0.05), (0.0, 0.14), (-0.22, -0.20), (0.02, -0.18), (0.24, -0.19)):
            ellipsoid("seed", (sx, -0.125, sz), (0.022, 0.012, 0.036), seed, parent=e)


PROPS = {
    "balloon": (balloon, 2.5, 512), "coins": (coins, 2.4, 420), "gift_box": (gift_box, 2.9, 480), "gift_lid": (gift_lid, 2.9, 480),
    "chest": (lambda: chest(False), 2.6, 480), "chest_open": (lambda: chest(True), 2.9, 520), "cloud": (cloud, 2.6, 420), "clock": (clock, 2.6, 380),
    "empty_balloon": (empty_balloon, 2.8, 420), "laptop": (laptop, 2.4, 480), "bank_card": (bank_card, 2.2, 440), "yalda": (yalda, 2.4, 440),
    "haftsin": (haftsin, 2.6, 460), "hand": (hand, 1.1, 180), "melon": (melon, 2.4, 400),
    **{f"badge_{i + 1}": ((lambda i=i: badge(i)), 2.5, 320) for i in range(5)},
    **{f"coin_{i:02d}": ((lambda i=i: coin(math.pi * i / 12)), 2.1, 200) for i in range(12)},
}
