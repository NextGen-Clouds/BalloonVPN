"""Renders the layers of Balloon Buddy and the props to PNG.

    python art/render.py OUT_DIR JOB [JOB ...]
JOB is "outfit:<name>", "base:<name>", "arms:<name>", "acc:<name>", "shared", "props:<n>/<count>" or "prop:<name>".
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import bpy  # noqa: E402
import buddy as b  # noqa: E402
import props  # noqa: E402

LEG_FRAMES = 12
SIZE = 1024
THREADS = int(os.environ.get("THREADS", "0"))
SAMPLES = int(os.environ.get("SAMPLES", "40"))


def save(path):
    bpy.context.scene.render.filepath = path
    bpy.ops.render.render(write_still=True)


def show(layer, holdout=(), casters=()):
    """Only `layer` is seen. `holdout` cuts it, `casters` keep shading it without being seen."""
    keep = {o.name for o in layer} | {c.name for o in layer if o.type == "EMPTY" for c in o.children_recursive}
    cut = {o.name for o in holdout}
    cast = {o.name for o in casters}
    for o in bpy.context.scene.objects:
        if o.type not in ("MESH", "CURVE"):
            continue
        o.hide_render = o.name not in keep | cut | cast
        o.visible_camera = o.name in keep | cut
        o.is_holdout = o.name in cut


def outfit(name, out):
    b.reset(SAMPLES, SIZE, THREADS)
    head = b.head()
    torso, collar = b.body(name)
    arms = {s: b.arm(name, s) for s in (-1, 1)}
    hands = {s: b.arm(name, s, spread=True) for s in (-1, 1)}
    # the arms move, so they may not leave a shadow behind on the body
    show([*torso, *collar], casters=head)
    save(f"{out}/base_{name}.png")
    show(collar, holdout=head)
    save(f"{out}/collar_{name}.png")
    for s, side in ((-1, "l"), (1, "r")):
        # lit on its own: inside the body's shadow the sleeve would turn black
        show(arms[s])
        save(f"{out}/arm_{side}_{name}.png")
        show(hands[s])
        save(f"{out}/open_{side}_{name}.png")
    for i in range(LEG_FRAMES):
        bend = i / (LEG_FRAMES - 1)
        legs = [*b.leg(name, -1, bend), *b.leg(name, 1, bend)]
        show(legs, holdout=torso if bend > 0.3 else (), casters=torso)
        save(f"{out}/legs_{name}_{i:02d}.png")
        for o in legs:
            bpy.data.objects.remove(o)


def base(name, out):
    b.reset(SAMPLES, SIZE, THREADS)
    head = b.head()
    torso, collar = b.body(name)
    show([*torso, *collar], casters=head)
    save(f"{out}/base_{name}.png")


def arms_only(name, out):
    b.reset(SAMPLES, SIZE, THREADS)
    for s, side in ((-1, "l"), (1, "r")):
        layer = b.arm(name, s)
        show(layer)
        save(f"{out}/arm_{side}_{name}.png")


def shared(out, names=None):
    b.reset(SAMPLES, SIZE, THREADS)
    head = b.head()
    torso, collar = b.body("classic")
    if names is None:
        show(head, casters=[*torso, *collar])
        save(f"{out}/head.png")
    for name in names or b.ACCESSORIES:
        parts = b.accessory(name)
        if name == "backpack":
            pack = [o for o in parts if o.name.startswith("pack")]
            show(pack, casters=torso)
            save(f"{out}/acc_{name}_back.png")
            show([o for o in parts if o not in pack], holdout=[*torso, *collar, *head])
        elif name in b.ON_BODY:
            show(parts, holdout=head, casters=torso)
        else:
            show(parts, holdout=head)
        save(f"{out}/acc_{name}.png")
        for o in parts:
            bpy.data.objects.remove(o)


def prop(name, out):
    make, span, size = props.PROPS[name]
    b.reset(SAMPLES, size, THREADS, center=(0, 0, 0), span=span, shiny=True, elevation=12 if name in ("coins", "gift_box", "gift_lid", "chest", "chest_open", "haftsin", "laptop", "melon") else 4)
    make()
    save(f"{out}/prop_{name}.png")


if __name__ == "__main__":
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    for job in sys.argv[2:]:
        kind, _, arg = job.partition(":")
        if kind == "outfit":
            outfit(arg, out)
        elif kind == "base":
            base(arg, out)
        elif kind == "arms":
            arms_only(arg, out)
        elif kind == "acc":
            shared(out, [arg])
        elif kind == "shared":
            shared(out)
        elif kind == "props":
            n, count = map(int, arg.split("/"))
            for i, name in enumerate(sorted(props.PROPS)):
                if i % count == n:
                    prop(name, out)
        elif kind == "prop":
            prop(arg, out)
        print("DONE", job, flush=True)
