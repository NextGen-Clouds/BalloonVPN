"""Balloon Buddy, modelled after the brand's own pictures and rendered from code with Blender (bpy).

A white helmet with a black screen for a face, violet headphones and a dark hoodie with the shield.
The eyes are not rendered: they are light on a screen, and the app draws them so they can move.

Every part is rendered on the same square canvas, so the app can stack the layers and
move them like a puppet. render.py crops the layers and writes the offsets.
"""
import math

import bpy
from mathutils import Vector

SHELL = (0.80, 0.78, 0.93)
VIOLET = (0.105, 0.016, 0.66)
DEEP = (0.046, 0.009, 0.36)
LILAC = (0.52, 0.36, 1.0)
AUBERGINE = (0.026, 0.009, 0.105)
BLUE = (0.022, 0.19, 1.0)
SKY = (0.13, 0.57, 1.0)
INK = (0.010, 0.008, 0.020)
GOLD = (1.0, 0.66, 0.19)
WHITE = (0.84, 0.83, 0.96)

CANVAS_CENTER_Z = 1.25
CANVAS_SIZE = 4.5


# ---------------------------------------------------------------- scene

def reset(samples=48, size=900, threads=0, center=None, span=None, elevation=5, shiny=False):
    bpy.ops.wm.read_factory_settings(use_empty=True)
    s = bpy.context.scene
    s.render.engine = "CYCLES"
    s.cycles.device = "CPU"
    s.cycles.samples = samples
    if threads:
        s.render.threads_mode = "FIXED"
        s.render.threads = threads
    s.cycles.use_denoising = True
    s.cycles.denoiser = "OPENIMAGEDENOISE"
    s.cycles.max_bounces = 6
    s.cycles.transparent_max_bounces = 8
    s.render.film_transparent = True
    s.render.resolution_x = s.render.resolution_y = size
    s.render.image_settings.file_format = "PNG"
    s.render.image_settings.color_mode = "RGBA"
    s.view_settings.view_transform = "Khronos PBR Neutral"
    s.view_settings.exposure = -0.35
    s.render.use_persistent_data = True

    world = bpy.data.worlds.new("w")
    s.world = world
    world.use_nodes = True
    bg = world.node_tree.nodes["Background"]
    bg.inputs[0].default_value = (0.16, 0.12, 0.36, 1)
    bg.inputs[1].default_value = 0.55

    cam = bpy.data.objects.new("cam", bpy.data.cameras.new("cam"))
    s.collection.objects.link(cam)
    cam.data.type = "PERSP"
    cam.data.lens = 85
    cam.data.sensor_width = 36
    dist = (span or CANVAS_SIZE) * 85 / 36
    elev = math.radians(elevation)
    target = Vector(center or (0, 0, CANVAS_CENTER_Z))
    cam.location = target + Vector((0, -math.cos(elev) * dist, math.sin(elev) * dist))
    cam.rotation_euler = (target - cam.location).to_track_quat("-Z", "Y").to_euler()
    s.camera = cam

    key = area("key", (-2.6, -4.4, 5.0), 3.2, 430, (1.0, 0.97, 0.98))
    key.visible_glossy = shiny
    fill = area("fill", (3.6, -4.6, 1.6), 3.2, 105, (0.70, 0.62, 1.0))
    fill.visible_glossy = False
    area("rimL", (-3.4, 2.8, 2.2), 2.2, 700, (0.50, 0.12, 1.0))
    area("rimR", (3.4, 2.8, 2.4), 2.2, 820, (0.20, 0.16, 1.0))
    area("top", (0, 1.6, 5.4), 2.2, 170, (0.62, 0.52, 1.0))
    return s


def area(name, loc, size, power, color):
    d = bpy.data.lights.new(name, "AREA")
    d.shape = "DISK"
    d.size = size
    d.energy = power
    d.color = color
    o = bpy.data.objects.new(name, d)
    o.location = loc
    o.rotation_euler = (Vector((0, 0, 1.0)) - Vector(loc)).to_track_quat("-Z", "Y").to_euler()
    bpy.context.scene.collection.objects.link(o)
    return o


# ---------------------------------------------------------------- materials

def mat(name, color, rough=0.5, metal=0.0, sheen=0.0, coat=0.0, sss=0.0, emit=0.0,
        bump=0.0, scale=60.0, folds=0.0, alpha=1.0, trans=0.0, ior=1.45):
    key = f"{name}-{color}-{rough}-{emit}"
    m = bpy.data.materials.get(key)
    if m:
        return m
    m = bpy.data.materials.new(key)
    m.use_nodes = True
    nt = m.node_tree
    p = nt.nodes["Principled BSDF"]
    p.inputs["Base Color"].default_value = (*color, 1)
    p.inputs["Roughness"].default_value = rough
    p.inputs["Metallic"].default_value = metal
    p.inputs["IOR"].default_value = ior
    p.inputs["Alpha"].default_value = alpha
    p.inputs["Transmission Weight"].default_value = trans
    p.inputs["Sheen Weight"].default_value = sheen
    p.inputs["Sheen Roughness"].default_value = 0.45
    p.inputs["Sheen Tint"].default_value = (0.50, 0.30, 1.0, 1)
    p.inputs["Coat Weight"].default_value = coat
    p.inputs["Coat Roughness"].default_value = 0.12
    if sss:
        p.inputs["Subsurface Weight"].default_value = sss
        p.inputs["Subsurface Radius"].default_value = (0.4, 0.55, 1.0)
        p.inputs["Subsurface Scale"].default_value = 0.18
    if emit:
        p.inputs["Emission Color"].default_value = (*color, 1)
        p.inputs["Emission Strength"].default_value = emit
    last = None
    for strength, sc, dist in ((folds, 2.6, 0.22), (bump, scale, 0.012)):
        if not strength:
            continue
        tex = nt.nodes.new("ShaderNodeTexNoise")
        coord = nt.nodes.new("ShaderNodeTexCoord")
        tex.inputs["Scale"].default_value = sc
        tex.inputs["Detail"].default_value = 3
        nt.links.new(coord.outputs["Object"], tex.inputs["Vector"])
        b = nt.nodes.new("ShaderNodeBump")
        b.inputs["Strength"].default_value = strength
        b.inputs["Distance"].default_value = dist
        nt.links.new(tex.outputs["Fac"], b.inputs["Height"])
        if last:
            nt.links.new(last.outputs["Normal"], b.inputs["Normal"])
        last = b
    if last:
        nt.links.new(last.outputs["Normal"], p.inputs["Normal"])
    return m


def gold(rough=0.24):
    """Bright reward gold: part metal, part satin, so it stays warm in the dark blue studio."""
    return mat("gold", GOLD, rough=max(rough, 0.24), metal=0.5, coat=0.5, emit=0.24)


def cloth(color, name="cloth", rough=0.92, sheen=0.55, folds=0.5):
    return mat(name, color, rough=rough, sheen=sheen, bump=0.35, scale=140, folds=folds)


def shell():
    return mat("shell", SHELL, rough=0.36, sss=0.12, coat=0.25)


# ---------------------------------------------------------------- shapes

def _object(name, verts, faces, material, parent=None):
    me = bpy.data.meshes.new(name)
    me.from_pydata(verts, [], faces)
    me.update()
    for f in me.polygons:
        f.use_smooth = True
    o = bpy.data.objects.new(name, me)
    me.materials.append(material)
    bpy.context.scene.collection.objects.link(o)
    if parent:
        o.parent = parent
    return o


def revolve(name, profile, material, sx=1.0, sy=1.0, seg=96, warp=None, parent=None):
    """profile: (radius, z) from bottom to top, smoothed with a Catmull-Rom spline."""
    pts = []
    n = len(profile)
    for i in range(n - 1):
        p0, p1, p2, p3 = (profile[max(0, min(n - 1, i + k))] for k in (-1, 0, 1, 2))
        for s in range(10):
            t = s / 10
            pts.append(tuple(
                0.5 * (2 * p1[a] + (p2[a] - p0[a]) * t + (2 * p0[a] - 5 * p1[a] + 4 * p2[a] - p3[a]) * t * t
                       + (3 * p1[a] - p0[a] - 3 * p2[a] + p3[a]) * t ** 3) for a in (0, 1)))
    pts.append(profile[-1])
    verts, faces = [], []
    for r, z in pts:
        for j in range(seg):
            a = 2 * math.pi * j / seg
            v = (max(r, 0.0005) * math.cos(a) * sx, max(r, 0.0005) * math.sin(a) * sy, z)
            verts.append(warp(*v) if warp else v)
    for i in range(len(pts) - 1):
        for j in range(seg):
            k = (j + 1) % seg
            faces.append((i * seg + j, i * seg + k, (i + 1) * seg + k, (i + 1) * seg + j))
    faces.append(tuple(reversed(range(seg))))
    faces.append(tuple(range((len(pts) - 1) * seg, len(pts) * seg)))
    return _object(name, verts, faces, material, parent)


def ellipsoid(name, loc, radii, material, rot=(0, 0, 0), parent=None, power=2.0):
    """A sphere, or a rounder box when power is above 2."""
    seg, rings = 64, 40
    verts, faces = [], []
    e = 2.0 / power
    f = lambda c: math.copysign(abs(c) ** e, c)
    for i in range(rings + 1):
        th = math.pi * i / rings
        for j in range(seg):
            ph = 2 * math.pi * j / seg
            verts.append((radii[0] * f(math.sin(th)) * f(math.cos(ph)),
                          radii[1] * f(math.sin(th)) * f(math.sin(ph)),
                          radii[2] * f(math.cos(th))))
    for i in range(rings):
        for j in range(seg):
            k = (j + 1) % seg
            faces.append((i * seg + j, (i + 1) * seg + j, (i + 1) * seg + k, i * seg + k))
    o = _object(name, verts, faces, material, parent)
    o.location = loc
    o.rotation_euler = rot
    return o


def ring(name, loc, major, minor, material, ribs=0, amp=0.0, rot=(0, 0, 0), sy=1.0, parent=None, wave=None):
    """A torus with an oval section (minor = radial, vertical) and optional knitted ribs."""
    seg, sec = 192, 28
    verts, faces = [], []
    for i in range(seg):
        a = 2 * math.pi * i / seg
        k = 1 + amp * (0.5 + 0.5 * math.cos(ribs * a)) if ribs else 1
        dz, grow = wave(a) if wave else (0, 1)
        for j in range(sec):
            b = 2 * math.pi * j / sec
            r = major + minor[0] * grow * k * math.cos(b)
            verts.append((r * math.cos(a), r * math.sin(a) * sy, dz + minor[1] * grow * k * math.sin(b)))
    for i in range(seg):
        for j in range(sec):
            n, m = (i + 1) % seg, (j + 1) % sec
            faces.append((i * sec + j, n * sec + j, n * sec + m, i * sec + m))
    o = _object(name, verts, faces, material, parent)
    o.location = loc
    o.rotation_euler = rot
    return o


def tube(name, points, radius, material, parent=None, cyclic=False, taper=None):
    c = bpy.data.curves.new(name, "CURVE")
    c.dimensions = "3D"
    c.bevel_depth = radius
    c.bevel_resolution = 6
    c.use_fill_caps = True
    c.resolution_u = 16
    sp = c.splines.new("BEZIER")
    sp.bezier_points.add(len(points) - 1)
    for i, p in enumerate(points):
        b = sp.bezier_points[i]
        b.co = p
        b.handle_left_type = b.handle_right_type = "AUTO"
        if taper:
            b.radius = taper[i]
    sp.use_cyclic_u = cyclic
    o = bpy.data.objects.new(name, c)
    c.materials.append(material)
    bpy.context.scene.collection.objects.link(o)
    if parent:
        o.parent = parent
    return o


def box(name, loc, size, bevel, material, rot=(0, 0, 0), parent=None):
    x, y, z = (s / 2 for s in size)
    v = [(-x, -y, -z), (x, -y, -z), (x, y, -z), (-x, y, -z), (-x, -y, z), (x, -y, z), (x, y, z), (-x, y, z)]
    f = [(3, 2, 1, 0), (4, 5, 6, 7), (0, 1, 5, 4), (1, 2, 6, 5), (2, 3, 7, 6), (3, 0, 4, 7)]
    o = _object(name, v, f, material, parent)
    o.location = loc
    o.rotation_euler = rot
    b = o.modifiers.new("b", "BEVEL")
    b.width = bevel
    b.segments = 8
    b.limit_method = "NONE"
    return o


def plate(name, outline, loc, depth, bevel, material, rot=(0, 0, 0), parent=None):
    """An extruded flat outline in the XZ plane, facing the camera."""
    c = bpy.data.curves.new(name, "CURVE")
    c.dimensions = "2D"
    c.fill_mode = "BOTH"
    c.extrude = depth / 2
    c.bevel_depth = bevel
    c.bevel_resolution = 5
    sp = c.splines.new("POLY")
    sp.points.add(len(outline) - 1)
    for i, (x, y) in enumerate(outline):
        sp.points[i].co = (x, y, 0, 1)
    sp.use_cyclic_u = True
    o = bpy.data.objects.new(name, c)
    c.materials.append(material)
    bpy.context.scene.collection.objects.link(o)
    o.location = loc
    o.rotation_euler = (math.pi / 2 + rot[0], rot[1], rot[2])
    if parent:
        o.parent = parent
    return o


def empty(name, loc=(0, 0, 0), rot=(0, 0, 0), parent=None):
    o = bpy.data.objects.new(name, None)
    bpy.context.scene.collection.objects.link(o)
    o.location = loc
    o.rotation_euler = rot
    if parent:
        o.parent = parent
    return o


SHIELD = [(0.0, 0.56), (0.25, 0.42), (0.50, 0.335), (0.495, 0.06), (0.43, -0.15), (0.26, -0.38), (0.0, -0.585),
          (-0.26, -0.38), (-0.43, -0.15), (-0.495, 0.06), (-0.50, 0.335), (-0.25, 0.42)]


def logo(loc, s, material, parent=None, rot=(0, 0, 0), wifi_only=False, stroke=0.034):
    """The mark: a shield tied off like a balloon, with the signal inside. `s` is its width."""
    e = empty("logo", loc, rot, parent)
    w = stroke * s
    if not wifi_only:
        n = len(SHIELD)
        for i in range(n):
            (x0, z0), (x1, z1) = SHIELD[i], SHIELD[(i + 1) % n]
            tube("logo.s", [(x0 * s, 0, z0 * s), (x1 * s, 0, z1 * s)], w, material, parent=e)
        for sx in (-1, 1):
            tube("logo.k", [(0, 0, -0.585 * s), (sx * 0.075 * s, 0, -0.665 * s)], w, material, parent=e)
    y0 = -0.235 if not wifi_only else -0.27
    ellipsoid("logo.d", (0, 0, y0 * s), (0.078 * s, 0.03 * s, 0.078 * s), material, parent=e)
    for r in (0.24, 0.425):
        pts = [(r * s * math.sin(math.radians(a)), 0, (y0 + r * math.cos(math.radians(a))) * s) for a in range(-46, 47, 23)]
        tube("logo.w", pts, w * 1.35, material, parent=e)
    return e


# ---------------------------------------------------------------- the body

HEAD_Z = 1.63
HEAD = (1.06, 0.95, 0.895)
HEAD_P = 2.25
SHOULDER = (0.50, -0.02, 0.58)
HIP = (0.27, -0.02, 0.08)
EAR = (1.09, 0.02, 1.53)


def front(x, z, out=0.0):
    """The point on the front of the helmet at (x, z)."""
    k = 1 - abs(x / HEAD[0]) ** HEAD_P - abs((z - HEAD_Z) / HEAD[2]) ** HEAD_P
    return Vector((x, -HEAD[1] * max(0.0, k) ** (1 / HEAD_P) - out, z))


VISOR = (0.0, HEAD_Z - 0.075, 0.785, 0.545)


def visor_edge(a, scale=1.0):
    """The rounded outline of the screen, a little wider at the bottom, at angle a."""
    cx, cz, w, h = VISOR
    c, s = math.cos(a), math.sin(a)
    p = 2 / 3.1
    x = math.copysign(abs(c) ** p, c) * w * scale
    z = math.copysign(abs(s) ** p, s) * h * scale
    return cx + x * (1 - 0.055 * z / h), cz + z


def head(headphones="violet"):
    white = shell()
    parts = [ellipsoid("helmet", (0, 0, HEAD_Z), HEAD, white, power=HEAD_P)]
    # the violet patch on the crown
    cap = mat("patch", (0.066, 0.015, 0.40), rough=0.35, coat=0.4)
    verts, faces, n, m = [], [], 40, 12
    for i in range(m + 1):
        for j in range(n):
            a, r = 2 * math.pi * j / n, i / m
            x, y = 0.05 + 0.37 * r * math.cos(a), -0.33 + 0.27 * r * math.sin(a)
            k = max(0.0, 1 - abs(x / HEAD[0]) ** HEAD_P - abs(y / HEAD[1]) ** HEAD_P)
            verts.append((x, y, HEAD_Z + HEAD[2] * k ** (1 / HEAD_P) + 0.020 * (1 - r ** 6) - 0.004))
    for i in range(m):
        for j in range(n):
            k = (j + 1) % n
            faces.append((i * n + j, (i + 1) * n + j, (i + 1) * n + k, i * n + k))
    parts.append(_object("patch", verts, faces, cap))

    # the screen, a lens set into the shell, and the lip around it
    verts, faces, n, m = [], [], 128, 26
    for i in range(m + 1):
        r = i / m
        for j in range(n):
            x, z = visor_edge(2 * math.pi * j / n, r)
            verts.append(front(x, z, 0.030 * (1 - r ** 10) - 0.028 * r ** 14))
    for i in range(m):
        for j in range(n):
            k = (j + 1) % n
            faces.append((i * n + j, i * n + k, (i + 1) * n + k, (i + 1) * n + j))
    parts.append(_object("visor", verts, faces, mat("visor", (0.0035, 0.002, 0.010), rough=0.16, coat=0.55)))
    lip = [front(*visor_edge(2 * math.pi * j / 48, 1.02), -0.004) for j in range(48)]
    parts.append(tube("lip", lip, 0.030, white, cyclic=True))
    return parts + phones(headphones)


def phones(kind="violet"):
    main, dark, light = {
        "violet": ((0.066, 0.015, 0.40), (0.026, 0.007, 0.17), LILAC),
        "ice": ((0.76, 0.80, 0.95), (0.40, 0.44, 0.62), BLUE),
        "gold": (GOLD, (0.05, 0.02, 0.12), GOLD),
    }[kind]
    a = gold(0.26) if kind == "gold" else mat("phone", main, rough=0.34, coat=0.35)
    b = mat("phone2", dark, rough=0.42, coat=0.2)
    mark = gold(0.3) if kind == "gold" else mat("phonemark", light, rough=0.4, emit=0.55)
    parts = []
    # the band sits on the crown and widens towards the cups
    arc = []
    for i in range(41):
        t = math.radians(-78 + 156 * i / 40)
        arc.append((math.sin(t) * 1.135, math.cos(t) * 1.030 + HEAD_Z - 0.03, t))
    verts, faces = [], []
    sec = 20
    for x, z, t in arc:
        width = 0.165 + 0.03 * abs(math.sin(t)) ** 3
        thick = 0.066 + 0.022 * abs(math.sin(t)) ** 4
        for j in range(sec):
            q = 2 * math.pi * j / sec
            c, s_ = math.cos(q), math.sin(q)
            n = math.copysign(abs(c) ** 0.6, c) * thick
            y = math.copysign(abs(s_) ** 0.6, s_) * width
            verts.append((x + n * math.sin(t), y + 0.02, z + n * math.cos(t)))
    for i in range(len(arc) - 1):
        for j in range(sec):
            k = (j + 1) % sec
            faces.append((i * sec + j, i * sec + k, (i + 1) * sec + k, (i + 1) * sec + j))
    parts.append(_object("band", verts, faces, a))
    for sx in (-1, 1):
        x, y, z = sx * EAR[0], EAR[1], EAR[2]
        side = (0, math.pi / 2, 0)
        parts.append(ellipsoid("yoke", (sx * 1.13, y, z + 0.36), (0.075, 0.125, 0.16), b, power=3))
        parts.append(ring("cushion", (x - sx * 0.055, y, z), 0.285, (0.140, 0.110), b, rot=side))
        parts.append(ring("ringA", (x + sx * 0.055, y, z), 0.300, (0.105, 0.075), a, rot=side))
        cup = revolve("cup", [(0, -0.13), (0.36, -0.13), (0.400, -0.05), (0.385, 0.055), (0.30, 0.125), (0.16, 0.150), (0, 0.155)], a)
        cup.location = (x + sx * 0.115, y, z)
        cup.rotation_euler = (0, sx * math.pi / 2, 0)
        parts.append(cup)
        parts.append(ring("groove", (x + sx * 0.205, y, z), 0.290, (0.018, 0.014), b, rot=side))
    return parts


OUTFITS = ("classic", "white", "blue", "space", "pilot", "ninja", "winter", "vip")

STYLE = {
    # body, trim, cuffs, trousers, shoes, sole, mark, drawstrings
    "classic": (AUBERGINE, AUBERGINE, AUBERGINE, (0.022, 0.008, 0.090), DEEP, VIOLET, LILAC, WHITE),
    "white": ((0.70, 0.69, 0.84), (0.70, 0.69, 0.84), (0.70, 0.69, 0.84), (0.05, 0.03, 0.16), DEEP, VIOLET, VIOLET, VIOLET),
    "blue": ((0.016, 0.14, 0.86), (0.016, 0.14, 0.86), (0.012, 0.10, 0.66), (0.014, 0.016, 0.06), (0.03, 0.05, 0.16), BLUE, WHITE, WHITE),
    "space": ((0.72, 0.74, 0.88), (0.30, 0.32, 0.46), (0.03, 0.22, 0.95), (0.72, 0.74, 0.88), (0.42, 0.44, 0.62), BLUE, SKY, None),
    "pilot": ((0.018, 0.035, 0.14), (0.80, 0.80, 0.90), (0.012, 0.024, 0.10), (0.03, 0.03, 0.08), (0.02, 0.018, 0.035), GOLD, GOLD, None),
    "ninja": ((0.014, 0.012, 0.028), (0.022, 0.018, 0.040), (0.07, 0.05, 0.16), (0.014, 0.012, 0.028), (0.03, 0.025, 0.06), VIOLET, VIOLET, None),
    "winter": ((0.16, 0.055, 0.78), (0.78, 0.80, 0.96), (0.78, 0.80, 0.96), (0.03, 0.02, 0.11), (0.55, 0.52, 0.80), VIOLET, WHITE, None),
    "vip": ((0.010, 0.007, 0.018), GOLD, GOLD, (0.010, 0.007, 0.018), (0.02, 0.014, 0.03), GOLD, GOLD, GOLD),
}


def fabric(outfit, color, name="cloth"):
    if outfit == "vip" and color == GOLD:
        return gold(0.26)
    if outfit == "space":
        return mat("suit", color, rough=0.55, sheen=0.15, folds=0.4)
    if outfit == "winter" and name == "cloth":
        return mat("puffer", color, rough=0.38, sheen=0.2, folds=0.25, coat=0.15)
    if outfit == "vip":
        return cloth(color, "velvet", rough=0.7, sheen=1.0)
    return cloth(color, name, sheen=0.75 if color in (AUBERGINE, STYLE["classic"][3]) else 0.4)


def body(outfit):
    """Returns (torso, collar): the collar is drawn again over the head."""
    col, trim, cuffs, _, _, _, mark, strings = STYLE[outfit]
    m, t, c = fabric(outfit, col), fabric(outfit, trim, "trim"), fabric(outfit, cuffs, "rib")
    parts, collar = [], []
    prof = [(0.0, -0.08), (0.46, -0.08), (0.625, 0.00), (0.68, 0.20), (0.64, 0.44), (0.54, 0.64), (0.42, 0.80), (0.0, 0.86)]
    if outfit == "winter":
        for i, z in enumerate((0.07, 0.27, 0.46, 0.63)):
            r = (0.59, 0.61, 0.55, 0.44)[i]
            parts.append(ring(f"puff{i}", (0, 0, z), r * 0.62, (r * 0.52, 0.145), m, sy=0.88))
    parts.append(revolve("torso", prof, m, 1.0, 0.88))
    if outfit != "winter":
        parts.append(ring("hem", (0, 0, -0.015), 0.55, (0.075, 0.095), c, ribs=84, amp=0.10, sy=0.88))

    if outfit in ("classic", "white", "blue", "vip"):
        # a thick hood that opens in a V under the chin and piles up behind the neck
        def swell(a):
            f = max(0.0, -math.sin(a))
            return (0.07 * max(0, math.sin(a)) - 0.115 * f ** 5, 1.0 + 0.30 * max(0, math.sin(a)) - 0.16 * f ** 8)
        collar.append(ring("hood", (0, 0.0, 0.82), 0.495, (0.235, 0.165), m, sy=0.94, wave=swell))
        fold = lambda a: (-0.035 * max(0.0, -math.sin(a)) ** 6, 1.0 - 0.75 * max(0.0, -math.sin(a)) ** 10)
        collar.append(ring("fold", (0, -0.005, 0.735), 0.575, (0.135, 0.085), m, sy=0.94, wave=fold))
        if outfit == "vip":
            collar.append(ring("trim", (0, -0.01, 0.69), 0.655, (0.028, 0.026), t, sy=0.93))
        s = mat("string", strings, rough=0.5) if strings != GOLD else t
        for sx in (-1, 1):
            parts.append(tube("lace", [(sx * 0.17, -0.655, 0.67), (sx * 0.215, -0.690, 0.60), (sx * 0.225, -0.670, 0.52)], 0.021, s))
            parts.append(ellipsoid("tip", (sx * 0.225, -0.670, 0.505), (0.030, 0.030, 0.052), s, power=2.8))
        pocket = [(-0.27, 0.0), (-0.37, 0.03), (-0.37, 0.07), (-0.23, 0.20), (0.23, 0.20), (0.37, 0.07), (0.37, 0.03), (0.27, 0.0)]
        parts.append(plate("pocket", pocket, (0, -0.572, 0.020), 0.03, 0.024, m, rot=(0.03, 0, 0)))
        lm = mat("mark", mark, rough=0.35, emit=0.85) if mark != GOLD else t
        parts.append(logo((0.0, -0.630, 0.415), 0.23, lm, rot=(0.12, 0, 0)))
    elif outfit == "space":
        steel = mat("steel", (0.55, 0.58, 0.74), rough=0.28, metal=1.0)
        collar.append(ring("neck", (0, 0, 0.82), 0.56, (0.10, 0.10), steel, sy=0.95))
        collar.append(ring("neck2", (0, 0, 0.73), 0.585, (0.05, 0.03), mat("accent", BLUE, rough=0.4), sy=0.95))
        parts.append(box("panel", (0, -0.585, 0.33), (0.44, 0.12, 0.27), 0.05, mat("panel", (0.12, 0.11, 0.25), rough=0.4), rot=(0.05, 0, 0)))
        for i, cl in enumerate(((0.05, 0.95, 0.45), SKY, (1.0, 0.12, 0.2))):
            parts.append(ellipsoid("lamp", (-0.12 + i * 0.12, -0.655, 0.39), (0.032, 0.02, 0.032), mat("lamp", cl, emit=2.0)))
        parts.append(box("slot", (0, -0.655, 0.28), (0.28, 0.02, 0.05), 0.018, mat("slot", SKY, emit=0.7)))
        for sx in (-1, 1):
            parts.append(tube("hose", [(sx * 0.18, -0.62, 0.27), (sx * 0.42, -0.60, 0.19), (sx * 0.56, -0.38, 0.37)], 0.035, mat("accent", BLUE, rough=0.4)))
    elif outfit == "pilot":
        fur = cloth(trim, "fur", sheen=1.0)
        lump = lambda a: (0.03 * math.sin(a * 2), 1 + 0.10 * math.sin(a * 23) * math.sin(a * 11))
        collar.append(ring("fur", (0, 0, 0.80), 0.50, (0.21, 0.15), fur, sy=0.94, wave=lump))
        g = gold(0.26)
        parts.append(tube("zip", [(0, -0.60, 0.66), (0, -0.61, 0.33), (0, -0.59, 0.02)], 0.018, g))
        for sx in (-1, 1):
            parts.append(tube("wing", [(sx * 0.05 + 0.25, -0.585, 0.46), (sx * 0.12 + 0.25, -0.57, 0.485), (sx * 0.17 + 0.25, -0.55, 0.49)], 0.022, g, taper=[1.3, 1, 0.3]))
        parts.append(ellipsoid("badge", (0.25, -0.585, 0.46), (0.04, 0.025, 0.045), g))
        parts.append(tube("flap", [(-0.36, -0.505, 0.33), (-0.25, -0.57, 0.34), (-0.14, -0.605, 0.33)], 0.02, c))
    elif outfit == "ninja":
        for i, (z, tilt) in enumerate(((0.83, 0.05), (0.76, -0.07), (0.69, 0.04))):
            collar.append(ring(f"wrap{i}", (0, 0, z), 0.50 + i * 0.03, (0.13, 0.075), t, sy=0.94, rot=(0, tilt, 0)))
        parts.append(tube("cross1", [(0.36, -0.38, 0.68), (0.08, -0.595, 0.43), (-0.30, -0.53, 0.18)], 0.035, c))
        parts.append(tube("cross2", [(-0.36, -0.38, 0.68), (-0.08, -0.595, 0.43), (0.30, -0.53, 0.18)], 0.035, c))
        sash = cloth(VIOLET, "sash")
        parts.append(ring("sash", (0, 0, 0.11), 0.595, (0.10, 0.085), sash, sy=0.89))
        parts.append(ellipsoid("knot", (-0.24, -0.60, 0.11), (0.085, 0.07, 0.075), sash))
        parts.append(tube("tail1", [(-0.24, -0.62, 0.08), (-0.32, -0.66, -0.07), (-0.30, -0.64, -0.24)], 0.045, sash))
    elif outfit == "winter":
        scarf = cloth(trim, "scarf", sheen=0.9)
        collar.append(ring("scarf", (0, 0, 0.82), 0.51, (0.18, 0.125), scarf, ribs=60, amp=0.08, sy=0.94))
        collar.append(ring("scarf2", (0, 0, 0.71), 0.55, (0.14, 0.09), scarf, ribs=60, amp=0.08, sy=0.94, rot=(0, 0.08, 0)))
        collar.append(box("fall", (0.24, -0.64, 0.46), (0.21, 0.09, 0.42), 0.04, scarf, rot=(0.10, 0.06, 0)))
        parts.append(tube("zip", [(0, -0.58, 0.62), (0, -0.62, 0.33), (0, -0.60, 0.0)], 0.018, mat("steel", (0.55, 0.58, 0.74), rough=0.28, metal=1.0)))
    return parts, collar


def arm(outfit, side, spread=False):
    """side: -1 is the viewer's left. The arm hangs from the shoulder and is posed by its root."""
    col, _, cuffs, _, _, _, _, _ = STYLE[outfit]
    m, c = fabric(outfit, col), fabric(outfit, cuffs, "rib")
    root = empty("arm", (side * SHOULDER[0], SHOULDER[1], SHOULDER[2]), (0, -side * math.radians(26), 0))
    parts = []
    if outfit == "winter":
        for i, z in enumerate((-0.05, -0.18, -0.31)):
            parts.append(ellipsoid(f"slv{i}", (0, 0, z), (0.185 - i * 0.01, 0.185, 0.095), m, parent=root))
    else:
        parts.append(revolve("sleeve", [(0.0, -0.42), (0.165, -0.42), (0.203, -0.34), (0.192, -0.25), (0.212, -0.16), (0.200, -0.07), (0.195, 0.01), (0.14, 0.12), (0.0, 0.16)], m, parent=root))
    if outfit == "pilot":
        for i in range(2):
            parts.append(ring("stripe", (0, 0, -0.27 - i * 0.055), 0.168, (0.014, 0.014), gold(0.26), parent=root))
    if outfit == "space":
        parts.append(ring("stripe", (0, 0, -0.20), 0.172, (0.022, 0.035), mat("accent", BLUE, rough=0.4), parent=root))
    parts.append(ring("cuff", (0, 0, -0.435), 0.130, (0.058, 0.062), c, ribs=34, amp=0.12, parent=root))
    glove = {"space": mat("suit", (0.42, 0.44, 0.62), rough=0.55, sheen=0.15, folds=0.4), "winter": cloth((0.03, 0.02, 0.11), "mitten"),
             "ninja": cloth((0.03, 0.025, 0.06), "mitten")}.get(outfit, shell())
    if spread:
        # an open hand, palm to the viewer
        c0 = Vector((0, -0.03, -0.635))
        parts.append(ellipsoid("palm", c0, (0.182, 0.100, 0.165), glove, parent=root, power=2.4))
        for a, l, k in ((-38, 0.150, -1.5), (-14, 0.185, -0.5), (11, 0.185, 0.5), (35, 0.150, 1.5)):
            q = math.radians(a) * side
            d = Vector((math.sin(q), 0, -math.cos(q)))
            parts.append(ellipsoid("finger", c0 + d * (0.135 + l * 0.45), (0.066, 0.062, l * 0.82), glove, rot=(0, -q, 0), parent=root, power=2.3))
        parts.append(ellipsoid("thumb", (-side * 0.200, -0.045, -0.560), (0.070, 0.064, 0.130), glove, rot=(0, side * 1.05, 0), parent=root, power=2.3))
    else:
        parts.append(ellipsoid("palm", (0, -0.01, -0.585), (0.162, 0.135, 0.150), glove, parent=root, power=2.3))
        for i in range(4):
            y = -0.116 + i * 0.074
            parts.append(ellipsoid("finger", (side * 0.014, y, -0.700 + 0.014 * abs(i - 1.5)), (0.067, 0.047, 0.100), glove, parent=root, power=2.3))
        parts.append(ellipsoid("thumb", (-side * 0.112, -0.090, -0.585), (0.058, 0.058, 0.108), glove, rot=(0.25, side * 0.45, 0), parent=root, power=2.3))
    return parts


def leg(outfit, side, bend):
    """bend: 0 hangs down, 1 sits with the foot towards the viewer."""
    _, _, _, trousers, shoes, sole, _, _ = STYLE[outfit]
    m = fabric(outfit, trousers, "trousers")
    ang = math.radians(3 + 80 * bend)
    root = empty("leg", (side * (HIP[0] + 0.06 * bend), HIP[1] - 0.20 * bend, HIP[2] + 0.04 * bend), (-ang, 0, side * math.radians(4 + 17 * bend)))
    foot = empty("foot", (0, 0, -0.42), (math.radians(3 + 9 * bend), 0, 0), root)
    s = mat("shoe", shoes, rough=0.45, coat=0.1, sheen=0.1) if outfit != "vip" else mat("patent", shoes, rough=0.15, coat=1.0)
    so = mat("sole", sole, rough=0.5) if sole != GOLD else gold(0.26)
    band = mat("midsole", WHITE, rough=0.45)
    parts = [
        revolve("shin", [(0.0, -0.41), (0.155, -0.41), (0.200, -0.33), (0.190, -0.24), (0.222, -0.12), (0.21, 0.05), (0.0, 0.13)], m, parent=root),
        ring("ankle", (0, 0, -0.355), 0.140, (0.040, 0.038), m, ribs=30, amp=0.12, parent=root),
        ellipsoid("shoe", (0, -0.085, 0.005), (0.208, 0.282, 0.165), s, parent=foot, power=2.3),
        ellipsoid("toe", (0, -0.262, -0.020), (0.172, 0.112, 0.112), s, parent=foot, power=2.4),
        ellipsoid("mid", (0, -0.085, -0.085), (0.222, 0.300, 0.060), band, parent=foot, power=2.9),
        ellipsoid("sole", (0, -0.085, -0.118), (0.205, 0.283, 0.055), so, parent=foot, power=2.9),
    ]
    for i in range(3):
        y, z = -0.20 + i * 0.065, 0.120 + i * 0.022
        parts.append(tube("lace", [(-0.085, y, z - 0.02), (0, y - 0.012, z), (0.085, y, z - 0.02)], 0.016, band, parent=foot))
    return parts


EYE = (0.335, HEAD_Z - 0.03)


def eyes(kind="open"):
    """Only for previews and still pictures. The app draws the living ones."""
    glow = mat("eye", (0.72, 0.52, 1.0), emit=2.3)
    parts = []
    for sx in (-1, 1):
        x, z = sx * EYE[0], EYE[1]
        if kind == "happy":
            pts = [front(x + dx, z + dz, 0.045) for dx, dz in ((-0.15, -0.045), (-0.09, 0.045), (0, 0.08), (0.09, 0.045), (0.15, -0.045))]
            parts.append(tube("arc", pts, 0.034, glow, taper=[0.8, 1, 1, 1, 0.8]))
        else:
            parts.append(ellipsoid("eye", front(x, z, 0.03), (0.110, 0.022, 0.155), glow, rot=(0, 0, math.asin(x / HEAD[0]) * 0.7)))
    return parts


# ---------------------------------------------------------------- accessories

ACCESSORIES = ("headphones", "goldphones", "sunglasses", "cap", "crown", "backpack", "gaming", "birthday", "nightcap",
               "santa", "nowruz", "blackfriday", "headband", "stethoscope")
ON_BODY = ("backpack", "stethoscope")
TOP = HEAD_Z + HEAD[2]


def around(z, grow=0.0):
    """Radius of the helmet, side to side, at height z."""
    return HEAD[0] * max(0.0, 1 - abs((z - HEAD_Z) / HEAD[2]) ** HEAD_P) ** (1 / HEAD_P) + grow


def accessory(name):
    g = gold(0.24)
    parts = []
    if name == "headphones":
        parts += phones("ice")
    elif name == "goldphones":
        parts += phones("gold")
    elif name in ("sunglasses", "gaming"):
        dark = name == "sunglasses"
        frame = mat("frame", (0.085, 0.055, 0.22), rough=0.22, coat=0.8) if dark else mat("gframe", (0.62, 0.62, 0.86), rough=0.3, coat=0.5)
        lens = mat("lens", (0.040, 0.022, 0.115), rough=0.10, coat=0.6) if dark else mat("glens", (0.02, 0.22, 1.0), rough=0.08, coat=1.0, emit=0.25, alpha=0.40)
        z0 = EYE[1] + 0.045
        for sx in (-1, 1):
            outline = [(-0.33, 0.17), (0.33, 0.19), (0.35, 0.08), (0.27, -0.17), (0.10, -0.235), (-0.12, -0.225), (-0.27, -0.12), (-0.345, 0.05)]
            cx = sx * 0.395
            pts = [front(cx + x * sx, z0 + z, 0.105) for x, z in outline]
            parts.append(tube("rim", pts, 0.036, frame, cyclic=True))
            c = front(cx, z0 - 0.02, 0.100)
            verts = [tuple(c)]
            loop = []
            n = 72
            bez = []
            for i in range(len(outline)):
                p0, p1, p2, p3 = (outline[(i + k) % len(outline)] for k in (-1, 0, 1, 2))
                for q in range(n // len(outline)):
                    t = q / (n // len(outline))
                    bez.append(tuple(0.5 * (2 * p1[a] + (p2[a] - p0[a]) * t + (2 * p0[a] - 5 * p1[a] + 4 * p2[a] - p3[a]) * t * t + (3 * p1[a] - p0[a] - 3 * p2[a] + p3[a]) * t ** 3) for a in (0, 1)))
            faces = []
            rings_ = 8
            for r in range(1, rings_ + 1):
                for x, z in bez:
                    k = r / rings_
                    verts.append(tuple(front(cx + x * sx * k, z0 - 0.02 * (1 - k) + z * k, 0.105)))
            m = len(bez)
            for j in range(m):
                faces.append((0, 1 + j, 1 + (j + 1) % m))
            for r in range(rings_ - 1):
                for j in range(m):
                    k = (j + 1) % m
                    faces.append((1 + r * m + j, 1 + (r + 1) * m + j, 1 + (r + 1) * m + k, 1 + r * m + k))
            parts.append(_object("lens", verts, faces, lens))
            if dark:
                for dx, w in ((-0.09, 0.030), (0.0, 0.014)):
                    a_, b_ = front(cx + dx + 0.07, z0 + 0.115, 0.125), front(cx + dx - 0.05, z0 - 0.125, 0.125)
                    parts.append(tube("shine", [a_, (a_ + b_) / 2, b_], w, mat("shine", (0.55, 0.45, 0.95), emit=0.7, alpha=0.6)))
            parts.append(tube("temple", [front(sx * 0.73, z0 + 0.13, 0.10), Vector((sx * 0.98, -0.42, z0 + 0.12)), Vector((sx * 1.06, -0.12, z0 + 0.10))], 0.040, frame))
        parts.append(tube("bridge", [front(-0.075, z0 + 0.09, 0.11), front(0, z0 + 0.12, 0.12), front(0.075, z0 + 0.09, 0.11)], 0.036, frame))
    elif name in ("cap", "blackfriday"):
        c = cloth(BLUE, "cap") if name == "cap" else cloth((0.012, 0.010, 0.022), "cap2")
        z = HEAD_Z + 0.50
        r = around(z, 0.055)
        o = revolve("dome", [(r, 0), (r * 1.0, 0.11), (r * 0.93, 0.28), (r * 0.72, 0.45), (r * 0.38, 0.545), (0, 0.57)], c, 1, 0.93)
        o.location = (0, 0.02, z)
        o.rotation_euler = (math.radians(-6), 0, 0)
        parts.append(o)
        parts.append(ellipsoid("button", (0, -0.05, z + 0.58), (0.06, 0.06, 0.035), c))
        parts.append(ellipsoid("brim", (0, -r * 0.90, z + 0.015), (r * 0.74, 0.46, 0.048), c, rot=(math.radians(10), 0, 0), power=2.2))
        y = -r * 0.945
        if name == "cap":
            parts.append(logo((0, y + 0.012, z + 0.27), 0.27, mat("mark", WHITE, rough=0.4, emit=0.4), rot=(-0.20, 0, 0)))
        else:
            pct = mat("pct", LILAC, rough=0.3, emit=1.0)
            parts.append(tube("slash", [(-0.08, y - 0.01, z + 0.15), (0.08, y + 0.045, z + 0.37)], 0.025, pct))
            parts.append(ring("o1", (-0.10, y + 0.035, z + 0.335), 0.044, (0.019, 0.019), pct, rot=(math.pi / 2 - 0.2, 0, 0)))
            parts.append(ring("o2", (0.10, y - 0.005, z + 0.185), 0.044, (0.019, 0.019), pct, rot=(math.pi / 2 - 0.2, 0, 0)))
    elif name == "crown":
        z = TOP - 0.02
        r0, seg, up = 0.50, 160, 14
        for part, dr in (("out", 0.0), ("in", -0.045)):
            verts, faces = [], []
            for i in range(up + 1):
                for j in range(seg):
                    a = 2 * math.pi * j / seg
                    peak = 0.20 + 0.23 * (0.5 + 0.5 * math.cos(6 * a + math.pi)) ** 1.5
                    h = peak * i / up
                    r = r0 + dr + 0.10 * h
                    verts.append((r * math.cos(a), r * math.sin(a) * 0.95, h))
            for i in range(up):
                for j in range(seg):
                    k = (j + 1) % seg
                    faces.append((i * seg + j, i * seg + k, (i + 1) * seg + k, (i + 1) * seg + j))
            o = _object("crown." + part, verts, faces, g)
            o.location = (0, 0, z)
            parts.append(o)
        parts.append(ring("base", (0, 0, z + 0.02), r0, (0.045, 0.055), g, sy=0.95))
        gem = mat("gem", VIOLET, rough=0.05, coat=1.0, emit=0.7)
        for i in range(6):
            a = -math.pi / 2 + i * math.pi / 3
            rr = r0 + 0.04
            parts.append(ellipsoid("gem", (rr * math.cos(a), rr * math.sin(a) * 0.95, z + 0.13), (0.055, 0.055, 0.065), gem))
            rr = r0 + 0.045
            parts.append(ellipsoid("ball", (rr * math.cos(a), rr * math.sin(a) * 0.95, z + 0.45), (0.045, 0.045, 0.045), g))
    elif name == "backpack":
        c = cloth((0.030, 0.012, 0.13), "pack", sheen=0.8)
        parts.append(ellipsoid("pack", (0, 0.72, 0.48), (0.86, 0.34, 0.66), c, power=3.0))
        for sx in (-1, 1):
            strap = [(sx * 0.40, 0.10, 0.80), (sx * 0.43, -0.38, 0.68), (sx * 0.45, -0.52, 0.42), (sx * 0.53, -0.38, 0.16), (sx * 0.60, 0.02, 0.08)]
            parts.append(tube("strap", strap, 0.058, c))
            parts.append(box("clip", (sx * 0.445, -0.555, 0.42), (0.11, 0.05, 0.075), 0.018, mat("steel", (0.55, 0.58, 0.74), rough=0.28, metal=1.0), rot=(0.1, 0, sx * 0.4)))
    elif name == "birthday":
        z, r = TOP - 0.10, 0.46
        party = mat("party", VIOLET, rough=0.45, sheen=0.2)
        o = revolve("cone", [(r, 0), (r * 0.80, 0.17), (r * 0.50, 0.40), (r * 0.18 + 0.02, 0.66), (0, 0.72)], party)
        o.location = (0, 0, z)
        parts.append(o)
        for i, (h, k) in enumerate(((0.12, 0.90), (0.31, 0.64), (0.49, 0.40))):
            parts.append(ring(f"stripe{i}", (0, 0, z + h), r * k, (0.028, 0.026), mat("bandw", (0.90, 0.86, 1.0), rough=0.5), rot=(0, 0.16, 0)))
        parts.append(ellipsoid("pom", (0, 0, z + 0.75), (0.12, 0.12, 0.12), cloth((1.0, 0.78, 0.30), "pom", sheen=1.0)))
    elif name in ("nightcap", "santa"):
        z = HEAD_Z + 0.50
        c = cloth((0.10, 0.035, 0.52), "night") if name == "nightcap" else cloth((0.62, 0.012, 0.035), "santa")
        w = cloth((0.84, 0.83, 0.98), "fluff", sheen=1.0)
        r = around(z, 0.04)
        prof = [(r * 1.02, 0), (r * 0.98, 0.18), (r * 0.76, 0.42), (r * 0.44, 0.66), (r * 0.20, 0.86), (0.02, 0.96)]
        bend = lambda x, y, h: (x + 0.95 * max(0, h - 0.20) ** 1.7, y, h - 0.72 * max(0, h - 0.34) ** 1.7)
        o = revolve("sock", prof, c, 1, 0.92, warp=bend)
        o.location = (0, 0, z)
        parts.append(o)
        parts.append(ring("brim", (0, 0, z + 0.02), r * 0.97, (0.115, 0.110), w, sy=0.93))
        parts.append(ellipsoid("pom", (0.95 * 0.78 ** 1.7 + 0.02, 0, z + 0.98 - 0.72 * 0.63 ** 1.7), (0.135, 0.135, 0.135), w))
    elif name == "nowruz":
        leaf, stem = mat("leaf", (0.045, 0.42, 0.12), rough=0.5, sheen=0.3), mat("stem", (0.05, 0.28, 0.08), rough=0.6)
        z = HEAD_Z + 0.64
        r = around(z, 0.05)
        parts.append(ring("vine", (0, 0, z), r, (0.045, 0.045), stem, sy=0.93))
        for i in range(28):
            a = 2 * math.pi * i / 28
            parts.append(ellipsoid("leaf", (r * 1.03 * math.cos(a), r * 0.96 * math.sin(a), z + 0.045 * math.sin(i * 2.4)), (0.125, 0.03, 0.06), leaf,
                                   rot=(0.5 * math.sin(i * 1.7), 0.7 * math.cos(i * 2.1), a + math.pi / 2)))
        for deg, col in ((-90, (0.95, 0.30, 0.52)), (-58, (0.92, 0.90, 1.0)), (-122, (0.92, 0.90, 1.0)), (-28, (0.95, 0.30, 0.52)), (-152, (0.95, 0.30, 0.52))):
            a = math.radians(deg)
            c = Vector((r * 1.06 * math.cos(a), r * 1.00 * math.sin(a), z + 0.02))
            out = Vector((math.cos(a), math.sin(a), 0))
            side = Vector((-math.sin(a), math.cos(a), 0))
            pm = mat("petal", col, rough=0.55, sheen=0.4)
            for j in range(5):
                b = 2 * math.pi * j / 5 + 0.3
                parts.append(ellipsoid("petal", c + side * (0.082 * math.cos(b)) + Vector((0, 0, 0.082 * math.sin(b))) + out * 0.03, (0.068, 0.068, 0.068), pm))
            parts.append(ellipsoid("heart", c + out * 0.095, (0.042, 0.042, 0.042), mat("heart", (1.0, 0.78, 0.2), rough=0.5)))
    elif name == "headband":
        blue = cloth(VIOLET, "sash")
        verts, faces, n, m = [], [], 160, 10
        z0, z1 = HEAD_Z + 0.53, HEAD_Z + 0.73
        for i in range(m + 1):
            z = z0 + (z1 - z0) * i / m
            puff = 0.035 * math.sin(math.pi * i / m) ** 0.5 + 0.008
            for j in range(n):
                a = 2 * math.pi * j / n
                c, s_ = math.cos(a), math.sin(a)
                e = 2 / HEAD_P
                r = around(z)
                verts.append(((r + puff) * math.copysign(abs(c) ** e, c), (r / HEAD[0] * HEAD[1] + puff) * math.copysign(abs(s_) ** e, s_), z))
        for i in range(m):
            for j in range(n):
                k = (j + 1) % n
                faces.append((i * n + j, i * n + k, (i + 1) * n + k, (i + 1) * n + j))
        parts.append(_object("wrap", verts, faces, blue))
        parts.append(tube("t1", [(0.86, 0.30, z1 - 0.06), (1.16, 0.34, z1 + 0.06), (1.42, 0.28, z1 - 0.02)], 0.055, blue, taper=[1, 1, 0.6]))
        parts.append(tube("t2", [(0.86, 0.30, z1 - 0.08), (1.18, 0.38, z1 - 0.10), (1.36, 0.34, z1 - 0.26)], 0.055, blue, taper=[1, 1, 0.6]))
    elif name == "stethoscope":
        t = mat("tubing", (0.02, 0.16, 0.85), rough=0.35, coat=0.4)
        steel = mat("steel", (0.55, 0.58, 0.74), rough=0.28, metal=1.0)
        parts.append(tube("loop", [(-0.52, -0.34, 0.86), (-0.38, -0.66, 0.60), (-0.14, -0.72, 0.36), (0.12, -0.72, 0.33), (0.33, -0.68, 0.50), (0.52, -0.34, 0.86)], 0.036, t))
        parts.append(tube("drop", [(-0.02, -0.73, 0.33), (0.0, -0.76, 0.23), (0.13, -0.75, 0.13)], 0.032, t))
        parts.append(ellipsoid("bell", (0.17, -0.76, 0.10), (0.105, 0.045, 0.105), steel, power=2.8))
        parts.append(ellipsoid("disc", (0.17, -0.805, 0.10), (0.07, 0.012, 0.07), mat("disc", WHITE, rough=0.5)))
    return parts
