"""Write Easter Burrow's JSON and textures. Usage: python3 -I tools/build_data.py. Everything here is original."""
import json, math, os, random, struct, zlib

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")


def out(path, data):
    path = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(data, f, indent="\t", ensure_ascii=False)
        f.write("\n")


def recipe(name, r):
    """A recipe, and what puts it in the recipe book (which shows only unlocked ones): having any one ingredient, or for dyeing, the item to dye."""
    out(f"data/easter/recipe/{name}.json", r)
    wanted = [r["target"]] if "target" in r else r.get("ingredients") or r["key"].values()
    wanted = dict.fromkeys(i for w in wanted for i in (w if isinstance(w, list) else [w]))
    criteria = {"has_the_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipes": f"easter:{name}"}}}
    criteria |= {"has_" + w.split(":")[1]: {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": w}]}} for w in wanted}
    out(f"data/easter/advancement/recipes/{name}.json", {"parent": "minecraft:recipes/root", "criteria": criteria,
        "requirements": [list(criteria)], "rewards": {"recipes": [f"easter:{name}"]}})


def png(path, px):
    path = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    raw = b"".join(b"\0" + b"".join(bytes((*p, 255) if len(p) == 3 else p) for p in row) for row in px)
    def chunk(t, d):
        return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d))
    with open(path, "wb") as f:
        f.write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", len(px[0]), len(px), 8, 6, 0, 0, 0))
                + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def crystal(shades, edge, spark):
    """Glowing crystals, close together: each pixel belongs to the nearest of a few centres (wrapping, so it tiles)."""
    rng = random.Random(28)
    pts = [(rng.uniform(0, 16), rng.uniform(0, 16), rng.randrange(3)) for _ in range(11)]
    px = []
    for y in range(16):
        row = []
        for x in range(16):
            near = sorted((math.hypot(min(abs(x - a), 16 - abs(x - a)), min(abs(y - b), 16 - abs(y - b))), c) for a, b, c in pts)
            gap = near[1][0] - near[0][0]
            row.append(edge if gap < 0.6 else spark if near[0][0] < 1 else shades[near[0][1]])
        px.append(row)
    return px


def rgb(n, by=1.0):
    return tuple(max(0, min(255, round((n >> s & 255) * by))) for s in (16, 8, 0))


GLOW = {
    "sunstone": ([rgb(0xFFE36B), rgb(0xFFEC8C), rgb(0xFFDA50)], rgb(0xFFC93A), rgb(0xFFF7C4)),
    "skystone": ([rgb(0x86C9FF), rgb(0x91D0FF), rgb(0x7CC2FB)], rgb(0x74BBF7), rgb(0xA6DBFF)),
    "cloudstone": ([rgb(0xF4FAFF), rgb(0xFFFFFF), rgb(0xE9F4FF)], rgb(0xDCECFC), rgb(0xFFFFFF)),
}
for name, look in GLOW.items():
    png(f"assets/easter/textures/block/{name}.png", crystal(*look))
    # Not shaded, and always at full brightness, so that it glows from below too.
    out(f"assets/easter/models/block/{name}.json", {"parent": "minecraft:block/block",
        "textures": {"all": f"easter:block/{name}", "particle": "#all"},
        "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "shade_direction_override": "up", "light_emission": 15,
                      "faces": {d: {"texture": "#all", "cullface": d} for d in ("down", "up", "north", "south", "west", "east")}}]})
    out(f"assets/easter/blockstates/{name}.json", {"variants": {"": {"model": f"easter:block/{name}"}}})
out("assets/easter/blockstates/daylight.json", {"variants": {"": {"model": "minecraft:block/air"}}})

# ---- the egg factory
CHOCOLATE = {"milk": 0x7E4727, "dark": 0x432417, "white": 0xF6E7C6}
FOILS = [0xF78FB3, 0xFFD95A, 0x7EC8F5, 0x8FDB7A, 0xB99AF0, 0xFFA95E]  # the same as ModItems.FOILS
SIDES = ("north", "south", "west", "east")


def box(a, b, tex, **over):
    """One box of a model: tex on every face, or over[face]; None leaves a face out."""
    faces = {d: over.get(d, tex) for d in ("down", "up", *SIDES)}
    return {"from": a, "to": b, "faces": {d: ({"texture": t} if isinstance(t, str) else t) for d, t in faces.items() if t}}


def model(name, textures, elements):
    out(f"assets/easter/models/block/{name}.json", {"parent": "minecraft:block/block", "textures": textures, "elements": elements})


def facing(name):
    out(f"assets/easter/blockstates/{name}.json", {"variants": {f"facing={d}": {"model": f"easter:block/{name}", **({"y": y} if y else {})}
                                                                for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})


def frames(name, n, pixel, time=1):
    png(f"assets/easter/textures/block/{name}.png", [[pixel(x, y, f) for x in range(16)] for f in range(n) for y in range(16)])
    out(f"assets/easter/textures/block/{name}.png.mcmeta", {"animation": {"frametime": time, "interpolate": time > 1}})


TAU = 2 * math.pi
for kind, colour in CHOCOLATE.items():
    def swirl(x, y, f):
        a = f / 16 * TAU
        v = math.sin((x + 2 * math.sin(y / 16 * TAU + a)) / 16 * TAU * 2 + a) + math.sin((y - x) / 16 * TAU + a)
        return rgb(colour, 1.16 if v > 1.35 else 1.06 if v > 0.4 else 1 if v > -0.8 else 0.9)

    frames(f"{kind}_chocolate", 16, swirl, 4)
    tex = {"all": f"easter:block/{kind}_chocolate", "particle": "#all"}
    model(f"{kind}_chocolate", tex, [box([0, 0, 0], [16, 13, 16], "#all")])
    # Drawn only when there's a mould to fill (FactoryRenderer).
    out(f"assets/easter/models/block/{kind}_chocolate_stream.json", {"textures": {"particle": f"easter:block/{kind}_chocolate"}})
    for name in (f"{kind}_chocolate", f"{kind}_chocolate_stream"):
        out(f"assets/easter/blockstates/{name}.json", {"variants": {"": {"model": f"easter:block/{name}"}}})


RIVER = 0x66391F


# The chocolate that flows. The game shows the flowing one 32 x 32, moving down it.
def pool(x, y, f):
    a = f / 16 * TAU
    v = math.sin((y + 1.6 * math.sin(x / 16 * TAU + a)) / 16 * TAU * 2 + 0.8 * math.sin(x / 16 * TAU - a))
    return rgb(RIVER, 1.14 if v > 0.93 else 1.06 if v > 0.5 else 1 if v > -0.7 else 0.94)


def pour(x, y, f):
    v = math.sin(x / 32 * TAU * 5) * 1.3 + math.sin(((y - f * 2) / 32 * 2 + math.sin(x / 32 * TAU * 2) * 0.12) * TAU)
    return rgb(RIVER, 1.22 if v > 1.75 else 1.08 if v > 0.7 else 0.98 if v > -1 else 0.88)


frames("chocolate_still", 16, pool, 4)
png("assets/easter/textures/block/chocolate_flow.png", [[pour(x, y, f) for x in range(32)] for f in range(16) for y in range(32)])
out("assets/easter/textures/block/chocolate_flow.png.mcmeta", {"animation": {"frametime": 2}})
out("assets/easter/blockstates/chocolate.json", {"variants": {"": {"model": "easter:block/chocolate"}}})
out("assets/easter/models/block/chocolate.json", {"textures": {"particle": "easter:block/chocolate_still"}})
out("data/minecraft/tags/fluid/water.json", {"values": ["easter:chocolate", "easter:flowing_chocolate"]})


def belt(x, y, f):
    if x in (0, 15):
        return rgb(0xC9764F if x == 0 else 0xB5653F)
    if x in (1, 14):
        return rgb(0x3A3540)
    v = (y + f - abs(x - 7.5) * 0.7) % 8
    return rgb(0x6F6878) if v < 1.6 else rgb(0x5A5463) if v < 5 else rgb(0x524C5B)


frames("conveyor", 16, belt)
png("assets/easter/textures/block/conveyor_side.png", [[
    rgb(0xC9764F, 1.1 if y == 0 else 0.95) if y < 3 else rgb(0xE8B08A) if (x % 8 - 3.5) ** 2 + (y - 5) ** 2 < 2 else rgb(0xA85C3A) if y == 7 else rgb(0x453F4D) for x in range(16)] for y in range(16)])
model("conveyor", {"belt": "easter:block/conveyor", "side": "easter:block/conveyor_side", "particle": "#side"},
      [box([0, 0, 0], [16, 8, 16], None, up="#belt", down="#side", **{d: {"texture": "#side", "uv": [0, 0, 16, 8], "cullface": d} for d in SIDES})])
facing("conveyor")

COPPER = {"body": "minecraft:block/copper_block", "cut": "minecraft:block/cut_copper", "particle": "#body"}
for name in ("egg_press", "foil_wrapper", "paddle"):
    model(name, COPPER, [box([4, 13, 4], [12, 16, 12], "#cut"), box([6, 10, 6], [10, 13, 10], "#body")])
    out(f"assets/easter/blockstates/{name}.json", {"variants": {"axis=x": {"model": f"easter:block/{name}"},
                                                                 "axis=z": {"model": f"easter:block/{name}", "y": 90}}})

model("ingredient_hopper", {**COPPER, "wood": "minecraft:block/cherry_planks", "in": "easter:block/milk_chocolate"}, [
    box([2, 0, 2], [14, 5, 14], "#wood"), box([4, 5, 4], [12, 8, 12], "#cut"),
    box([1, 8, 1], [15, 10, 15], "#body"),
    box([0, 10, 0], [16, 16, 2], "#body"), box([0, 10, 14], [16, 16, 16], "#body"),
    box([0, 10, 2], [2, 16, 14], "#body"), box([14, 10, 2], [16, 16, 14], "#body"),
    box([2, 10, 2], [14, 13, 14], None, up="#in")])
facing("ingredient_hopper")
def nest_egg(x, z, y, tex):
    return [box([x - 2, y, z - 2], [x + 2, y + 5, z + 2], tex), box([x - 1.3, y + 5, z - 1.3], [x + 1.3, y + 6, z + 1.3], tex)]


model("egg_chute", {"wicker": "minecraft:block/bamboo_mosaic", "rim": "minecraft:block/stripped_bamboo_block", "grass": "minecraft:block/lime_wool", "particle": "#wicker",
    **{c: f"minecraft:block/{c}_concrete" for c in ("pink", "yellow", "light_blue", "purple")}}, [
    box([1, 0, 1], [15, 7, 15], "#wicker", up="#grass"),
    box([0, 6, 0], [16, 8, 1.5], "#rim"), box([0, 6, 14.5], [16, 8, 16], "#rim"),
    box([0, 6, 1.5], [1.5, 8, 14.5], "#rim"), box([14.5, 6, 1.5], [16, 8, 14.5], "#rim"),
    box([0.2, 8, 7], [1.4, 15, 9], "#rim"), box([14.6, 8, 7], [15.8, 15, 9], "#rim"), box([0.2, 15, 7], [15.8, 16, 9], "#rim"),
    *nest_egg(4.5, 4.5, 6, "#pink"), *nest_egg(11, 4.2, 5.5, "#yellow"), *nest_egg(5, 11.5, 5.5, "#light_blue"), *nest_egg(11.3, 11.3, 6, "#purple")])
facing("egg_chute")


# ---- heaps and baskets of eggs, in foil with bands of white
for i, colour in enumerate(FOILS):
    png(f"assets/easter/textures/block/foil_{i}.png", [[rgb(0xFFFFFF if (y + (x // 2) % 2) % 6 == 4 else colour, 1.07 if (x + y * 3) % 7 == 0 else 1) for x in range(16)] for y in range(16)])
FOIL_TEXTURES = {str(i): f"easter:block/foil_{i}" for i in range(6)}
WICKER = {"wicker": "minecraft:block/bamboo_mosaic", "rim": "minecraft:block/stripped_bamboo_block", "grass": "minecraft:block/lime_wool"}


def foil_egg(x, y, z, i):
    t = f"#{i % 6}"
    return [box([x - r, y + a, z - r], [x + r, y + b, z + r], t) for r, a, b in ((1.6, 0, 0.6), (2.3, 0.6, 3.6), (1.7, 3.6, 5), (1, 5, 5.8))]


def basket(r):
    a, b = 8 - r, 8 + r
    return [box([a + 1, 0, a + 1], [b - 1, 5, b - 1], "#wicker", up="#grass"),
            box([a, 4.5, a], [b, 6.5, a + 1.2], "#rim"), box([a, 4.5, b - 1.2], [b, 6.5, b], "#rim"),
            box([a, 4.5, a + 1.2], [a + 1.2, 6.5, b - 1.2], "#rim"), box([b - 1.2, 4.5, a + 1.2], [b, 6.5, b - 1.2], "#rim"),
            box([a + 0.1, 6.5, 7.2], [a + 1, 13, 8.8], "#rim"), box([b - 1, 6.5, 7.2], [b - 0.1, 13, 8.8], "#rim"), box([a + 0.1, 13, 7.2], [b - 0.1, 14, 8.8], "#rim")]


HEAP = [(4, 0, 4), (8.5, 0, 3.6), (12.2, 0, 5), (3.8, 0, 8.8), (8.2, 0, 8.4), (12.3, 0, 9.6), (4.6, 0, 12.4), (9.3, 0, 12.6),
        (6.2, 4.6, 6), (10.4, 4.6, 7), (7.4, 4.6, 10.6)]
heaps = []
for v in range(3):
    model(f"egg_heap_{v}", {**FOIL_TEXTURES, "particle": "#0"}, [b for k, (x, y, z) in enumerate(HEAP) for b in foil_egg(x, y, z, k * (v + 1) + v)])
    model(f"egg_heap_{v + 3}", {**FOIL_TEXTURES, **WICKER, "particle": "#wicker"}, basket(6) + [
        b for k, (x, z) in enumerate(((5.4, 5.4), (10.6, 5.2), (5.2, 10.6), (10.7, 10.8), (8, 8))) for b in foil_egg(x, 4.4 + (k == 4), z, k * 2 + v)])
    heaps += [{"model": f"easter:block/egg_heap_{m}", **({"y": y} if y else {})} for m in (v, v + 3) for y in (0, 90, 180, 270)]
out("assets/easter/blockstates/egg_heap.json", {"variants": {"": heaps}})
model("egg_heap", {**FOIL_TEXTURES, "particle": "#0"}, [b for k, (x, y, z) in enumerate(HEAP) for b in foil_egg(x, y, z, k)])
model("easter_basket", {**WICKER, "particle": "#wicker"}, basket(6))
out("assets/easter/blockstates/easter_basket.json", {"variants": {"": {"model": "easter:block/easter_basket"}}})
recipe("easter_basket", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": [" S ", "W W", "WWW"],
    "key": {"S": "minecraft:stick", "W": "minecraft:wheat"}, "result": {"id": "easter:easter_basket"}})


# ---- the hunt sign: paper on a board, with a rabbit's ears over it
def notice(x, y):
    if x in (0, 15) or y in (0, 11):
        return rgb(0xF78FB3 if (x + y) % 4 < 2 else 0xFFF3C9)
    return rgb(0xFFFBEF, 0.97 if (x * 7 + y * 5) % 13 == 0 else 1)


png("assets/easter/textures/block/hunt_sign.png", [[notice(x, y) if y < 12 else rgb(0xFFFBEF) for x in range(16)] for y in range(16)])
EAR = [b for x in (3, 9.5) for b in (box([x, 16, 7.3], [x + 3.5, 21.5, 8.7], "#fur"), box([x + 0.75, 21.5, 7.3], [x + 2.75, 23, 8.7], "#fur"),
                                     box([x + 1, 16, 7.1], [x + 2.5, 21, 8.9], "#pink"))]
model("hunt_sign", {"paper": "easter:block/hunt_sign", "wood": "minecraft:block/cherry_planks", "post": "minecraft:block/stripped_cherry_log", "fur": "minecraft:block/white_wool",
    "pink": "minecraft:block/pink_wool", "egg": "easter:block/painted_egg_3", "particle": "#wood"}, [
    box([2, 0, 7.2], [4, 4, 8.8], "#post"), box([12, 0, 7.2], [14, 4, 8.8], "#post"),
    box([0, 4, 7], [16, 16, 9], {"texture": "#wood", "uv": [0, 0, 16, 2]}, north={"texture": "#paper", "uv": [0, 0, 16, 12]}, south={"texture": "#wood", "uv": [0, 0, 16, 12]},
        west={"texture": "#wood", "uv": [0, 0, 2, 12]}, east={"texture": "#wood", "uv": [0, 0, 2, 12]}),
    # The egg painted on the back.
    *[box([8 - r, a, 9], [8 + r, b, 9.3], {"texture": "#egg", "uv": [8 - r, 16 - b, 8 + r, 16 - a]}) for r, a, b in ((2, 5, 6), (3, 6, 11), (2.2, 11, 13), (1.2, 13, 14))],
    *EAR])
facing("hunt_sign")
recipe("hunt_sign", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["PPP", "PEP", "S S"],
    "key": {"P": "#minecraft:planks", "E": "#minecraft:eggs", "S": "minecraft:stick"}, "result": {"id": "easter:hunt_sign"}})
out("data/easter/tags/block/hides_eggs.json", {"values": ["#minecraft:small_flowers", *[f"minecraft:{p}" for p in (
    "short_grass", "fern", "dead_bush", "bush", "firefly_bush", "short_dry_grass", "tall_dry_grass", "leaf_litter", "pink_petals", "wildflowers")]]})


# ---- the Easter Bunny's studio: paints, trial eggs and drawings of them
PATTERNS = [  # x round the egg, y down it: a colour of FOILS, or None for the egg's own
    lambda x, y: (0, 2, 1)[y // 2 % 3] if y % 4 < 2 else None,
    lambda x, y: (0, 1, 2, 3)[(x // 4 + y // 4) % 4] if (x % 4 - 1.5) ** 2 + (y % 4 - 1.5) ** 2 < 2.6 else None,
    lambda x, y: 4 if (y + abs(x % 6 - 3)) % 8 < 2 else 1 if (y + abs(x % 6 - 3)) % 8 == 4 else None,
    lambda x, y: 0 if (x % 5, y % 5) in ((1, 2), (3, 2), (2, 1), (2, 3)) else 1 if (x % 5, y % 5) == (2, 2) else 3 if y % 5 == 4 and x % 2 else None]
SHELLS = [0xFFF8EC, 0xFFFFFF, 0xDFF3FF, 0xFFF3C9]
trial, sketches = [], []
for i, pattern in enumerate(PATTERNS):
    png(f"assets/easter/textures/block/painted_egg_{i}.png", [[rgb(SHELLS[i] if pattern(x, y) is None else FOILS[pattern(x, y)]) for x in range(16)] for y in range(16)])
    model(f"painted_egg_{i}", {"egg": f"easter:block/painted_egg_{i}", "wood": "minecraft:block/stripped_cherry_log", "particle": "#egg"}, [
        box([5, 0, 5], [11, 1, 11], "#wood"), box([6.5, 1, 6.5], [9.5, 2, 9.5], "#wood")] + [
        box([8 - a, y0, 8 - b], [8 + a, y1, 8 + b], {"texture": "#egg", "uv": [8 - a, 16 - y1, 8 + a, 16 - y0]}, up={"texture": "#egg", "uv": [8 - a, 8 - b, 8 + a, 8 + b]}, down={"texture": "#egg", "uv": [8 - a, 8 - b, 8 + a, 8 + b]})
        for r, y0, y1 in ((2.4, 2, 3), (3.6, 3, 4.5), (4.2, 4.5, 8.5), (3.5, 8.5, 11), (2.5, 11, 12.8), (1.4, 12.8, 13.8)) for a, b in ((r, r * 0.62), (r * 0.62, r))])
    trial += [{"model": f"easter:block/painted_egg_{i}", **({"y": y} if y else {})} for y in (0, 90)]

    def drawing(x, y):
        dx, dy = x - 7.5, y - 8.5
        r = math.hypot(dx / 4.2, dy / (4.6 if dy > 0 else 5.6))
        if r < 1:
            c = pattern(x, y)
            return rgb(0x5B5560) if r > 0.8 else rgb(0xFFFDF6) if c is None or i == 3 and x > 8 else rgb(FOILS[c])  # one's not finished
        return rgb(0xE05A6A) if (x, y) in ((3, 2), (12, 2)) else rgb(0xB9B2A6) if y == 14 and x in (4, 5, 6, 8, 9, 11) else rgb(0xF6F0E0, 0.94 if x in (2, 13) or y in (1, 14) else 1)

    png(f"assets/easter/textures/block/egg_sketch_{i}.png", [[drawing(x, y) for x in range(16)] for y in range(16)])
    model(f"egg_sketch_{i}", {"paper": f"easter:block/egg_sketch_{i}", "particle": "#paper"}, [box([2, 1, 15.5], [14, 15, 16], {"texture": "#paper", "uv": [2, 1, 3, 2]},
        north={"texture": "#paper", "uv": [2, 1, 14, 15]}, south={"texture": "#paper", "uv": [2, 1, 3, 15]})])
# One painted by a player: the cup's the model, the egg's drawn by the game as it's been painted
model("hand_painted_egg", {"wood": "minecraft:block/stripped_cherry_log", "particle": "#wood"}, [
    box([5, 0, 5], [11, 1, 11], "#wood"), box([6.5, 1, 6.5], [9.5, 2.2, 9.5], "#wood"),
    *[box([8 + x - w, 2, 8 + z - d], [8 + x + w, 3.4, 8 + z + d], "#wood") for x, z, w, d in ((0, 2.6, 2, 0.4), (0, -2.6, 2, 0.4), (2.6, 0, 0.4, 3), (-2.6, 0, 0.4, 3))]])
out("assets/easter/blockstates/hand_painted_egg.json", {"variants": {"": {"model": "easter:block/hand_painted_egg"}}})
out("assets/easter/models/item/hand_painted_egg.json", {"parent": "minecraft:block/block", "gui_light": "side", "textures": {"particle": "minecraft:block/white_concrete"}, "display": {
    "gui": {"rotation": [15, 0, 0], "scale": [1.4, 1.4, 1.4]}, "fixed": {"rotation": [0, 180, 0], "scale": [1.2, 1.2, 1.2]}, "ground": {"translation": [0, 3, 0], "scale": [0.6, 0.6, 0.6]},
    "thirdperson_righthand": {"rotation": [75, 0, 0], "translation": [0, 2, 0], "scale": [0.6, 0.6, 0.6]},
    "firstperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.7, 0.7, 0.7]}}})
# A hollow egg: drawn by the game, in its foil
out("assets/easter/blockstates/hollow_egg.json", {"variants": {"": {"model": "easter:block/hidden_egg"}}})
out("assets/easter/models/item/hollow_egg.json", {"parent": "minecraft:block/block", "gui_light": "front", "textures": {"particle": "minecraft:block/pink_concrete"}, "display": {
    "gui": {"rotation": [20, 30, 0], "scale": [1, 1, 1]}, "fixed": {"rotation": [0, 180, 0], "scale": [0.9, 0.9, 0.9]}, "ground": {"translation": [0, 3, 0], "scale": [0.5, 0.5, 0.5]},
    "thirdperson_righthand": {"rotation": [75, 0, 0], "translation": [0, 2.5, 0], "scale": [0.5, 0.5, 0.5]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 2.5, 0], "scale": [0.36, 0.36, 0.36]}}})
recipe("hollow_egg", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": [" E ", "E E", " E "],
    "key": {"E": [f"easter:{k}_chocolate_egg" for k in CHOCOLATE]}, "result": {"id": "easter:hollow_egg", "components": {"minecraft:dyed_color": FOILS[0]}}})
recipe("hollow_egg_foil", {"type": "minecraft:crafting_dye", "dye": "#minecraft:dyes", "result": {"id": "easter:hollow_egg"}, "target": "easter:hollow_egg"})
out("assets/easter/blockstates/painted_egg.json", {"variants": {"": trial}})
out("assets/easter/blockstates/egg_sketch.json", {"variants": {f"facing={d}": [{"model": f"easter:block/egg_sketch_{i}", **({"y": y} if y else {})} for i in range(4)]
                                                                for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
PAINTS = ("pink", "yellow", "light_blue", "lime")


def jar(x, z, high, paint):
    return [box([x - 2, 0, z - 2], [x + 2, high, z + 2], "#pot"), box([x - 2.2, high - 2.2, z - 2.2], [x + 2.2, high - 0.8, z + 2.2], f"#{paint}"),
            box([x - 1.5, high, z - 1.5], [x + 1.5, high + 0.2, z + 1.5], f"#{paint}")]


model("paint_jars", {"pot": "minecraft:block/white_concrete", "wood": "minecraft:block/stripped_cherry_log", "particle": "#pot", **{c: f"minecraft:block/{c}_concrete" for c in PAINTS}}, [
    *jar(4.5, 4.8, 5, "pink"), *jar(11, 4.4, 4, "yellow"), *jar(5, 11.2, 4, "light_blue"), *jar(11.4, 11, 5.5, "lime"),
    box([4.6, 5, 4.6], [5.3, 9, 5.3], "#wood"), box([11.2, 5.5, 10.8], [11.9, 8.6, 11.5], "#wood")])
out("assets/easter/blockstates/paint_jars.json", {"variants": {"": [{"model": "easter:block/paint_jars", **({"y": y} if y else {})} for y in (0, 90, 180, 270)]}})
for name, tex in (("painted_egg", 0), ("egg_sketch", 1)):
    out(f"assets/easter/models/block/{name}.json", {"parent": f"easter:block/{name}_{tex}"})
DYES = [f"minecraft:{c}_dye" for c in PAINTS]
recipe("paint_jars", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [*DYES, "minecraft:glass_bottle"], "result": {"id": "easter:paint_jars"}})
recipe("painted_egg", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": ["#minecraft:eggs", *DYES[:3]], "result": {"id": "easter:painted_egg"}})
recipe("egg_sketch", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": ["minecraft:paper", *DYES[:2]], "result": {"id": "easter:egg_sketch", "count": 2}})


def egg(kind):
    """An egg in foil, the top peeled back: one layer for the foil (white, dyed in the game), one for the chocolate."""
    foil, choc = [], []
    for y in range(16):
        a, b = [], []
        for x in range(16):
            dx, dy = x - 7.5, y - 8.5
            wide = 5.3 if dy > 0 else 4.9
            r = math.hypot(dx / wide, dy / (6 if dy > 0 else 7.3))
            shade = 1.12 if dx < -1 and dy < 0 and r < 0.75 else 0.78 if r > 0.84 or dx + dy > 6 else 1
            peel = y < 6 + (x % 3 == 1) + (x % 4 == 0)
            inside = r < 1
            band = 9 <= y <= 11 and (y == 10 or x % 2 == y // 2 % 2)
            a.append((*rgb(0xE6E6E6, shade * (1.12 if band else 1)), 255) if inside and not peel else (0, 0, 0, 0))
            b.append((*rgb(CHOCOLATE[kind], shade * (1.25 if (x, y) in ((6, 3), (5, 4)) else 1)), 255) if inside and peel else (0, 0, 0, 0))
        foil.append(a)
        choc.append(b)
    return foil, choc


HAND = {"milk": (0, {"minecraft:cocoa_beans": 2, "minecraft:sugar": 1, "minecraft:milk_bucket": 1}),
        "dark": (4, {"minecraft:cocoa_beans": 4, "minecraft:sugar": 1}),
        "white": (1, {"minecraft:cocoa_beans": 1, "minecraft:sugar": 2, "minecraft:milk_bucket": 1})}
for kind in CHOCOLATE:
    foil, choc = egg(kind)
    png("assets/easter/textures/item/egg_foil.png", foil)
    png(f"assets/easter/textures/item/{kind}_chocolate_egg.png", choc)
    out(f"assets/easter/models/item/{kind}_chocolate_egg.json", {"parent": "minecraft:item/generated", "textures": {
        "layer0": "easter:item/egg_foil", "layer1": f"easter:item/{kind}_chocolate_egg"}})
    wrap, needs = HAND[kind]
    out(f"assets/easter/items/{kind}_chocolate_egg.json", {"model": {"type": "minecraft:model", "model": f"easter:item/{kind}_chocolate_egg",
        "tints": [{"type": "minecraft:dye", "default": FOILS[wrap] - (1 << 24)}]}})
    recipe(f"{kind}_chocolate_egg", {"type": "minecraft:crafting_shapeless", "category": "misc",
        "ingredients": [i for i, n in needs.items() for _ in range(n)],
        "result": {"id": f"easter:{kind}_chocolate_egg", "count": 4, "components": {"minecraft:dyed_color": FOILS[wrap]}}})

# A mini egg: small, in a speckled sugar shell (white, dyed in the game).
def mini(x, y):
    dx, dy = x - 7.5, y - 8.5
    r = math.hypot(dx / 3.4, dy / (3.8 if dy > 0 else 4.7))
    if r >= 1:
        return (0, 0, 0, 0)
    speck = (x * 5 + y * 3) % 11 == 0 and r < 0.8
    return (*rgb(0xE6E6E6, 0.72 if speck else 1.12 if (x, y) in ((6, 5), (6, 6), (7, 5)) else 0.82 if r > 0.8 or dx + dy > 3.5 else 1), 255)


png("assets/easter/textures/item/mini_egg.png", [[mini(x, y) for x in range(16)] for y in range(16)])
out("assets/easter/models/item/mini_egg.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "easter:item/mini_egg"}})
out("assets/easter/items/mini_egg.json", {"model": {"type": "minecraft:model", "model": "easter:item/mini_egg", "tints": [{"type": "minecraft:dye", "default": FOILS[1] - (1 << 24)}]}})

# A hot cross bun: glazed, with sweet berries in it
def bun(x, y):
    dx, dy = x - 7.5, y - 8
    r = math.hypot(dx / 6.9, dy / (5.4 if dy < 0 else 4.7))
    if r >= 1:
        return (0, 0, 0, 0)
    if r < 0.93 and (6.5 < x < 8.5 or 6.5 < y < 8.5):
        return (*rgb(0xFFF6DE, 0.86 if r > 0.8 or x == 8 and y > 8 or y == 8 and x > 8 else 1), 255)
    if (x, y) in ((4, 5), (11, 5), (10, 10), (5, 11), (3, 9), (12, 9)):
        return (*rgb(0x7A2130), 255)
    return (*rgb(0xF0B565 if (x, y) in ((5, 4), (4, 6), (5, 5), (10, 4)) else 0x8C4A1C if r > 0.86 and dy > 0 else 0xA85F27 if r > 0.72 else 0xC97B35), 255)


png("assets/easter/textures/item/hot_cross_bun.png", [[bun(x, y) for x in range(16)] for y in range(16)])
recipe("hot_cross_bun", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": [" S ", "WWW", " B "],
    "key": {"S": "minecraft:sugar", "W": "minecraft:wheat", "B": "minecraft:sweet_berries"}, "result": {"id": "easter:hot_cross_bun", "count": 2}})

# ---- treasure
def golden(x, y):
    dx, dy = x - 7.5, y - 8.5
    r = math.hypot(dx / (5.3 if dy > 0 else 4.9), dy / (6 if dy > 0 else 7.3))
    if r >= 1:
        return (0, 0, 0, 0)
    shade = 1.12 if dx < -1 and dy < 0 and r < 0.75 else 0.72 if r > 0.84 or dx + dy > 6 else 1
    band = 6 <= y <= 10 and abs((x % 4) - 1.5) + abs(y - 8) < 1.6
    return (*(rgb(0xFFF6C8) if (x, y) in ((5, 5), (6, 4), (5, 6)) else rgb(0xE05A8C if band else 0xFFC833, shade)), 255)


png("assets/easter/textures/item/golden_egg.png", [[golden(x, y) for x in range(16)] for y in range(16)])
BUCKET = ["................", "................", "................", "....HHHHHHHH....", "...HccccccccH...", "...HccCCccccD...", "...LHcccccHDD...", "...LMHHHHHMDD...",
          "....LMMMMMMD....", "....LMcMMMMD....", "....LMcMMMMD....", ".....LMMMMD.....", ".....LMMMMD.....", "......DDDD......", "................", "................"]
BUCKET_COLOURS = {".": (0, 0, 0, 0), "H": (*rgb(0xE8E8E8), 255), "L": (*rgb(0xC4C4C4), 255), "M": (*rgb(0x9A9A9A), 255), "D": (*rgb(0x5E5E5E), 255),
                  "c": (*rgb(CHOCOLATE["milk"]), 255), "C": (*rgb(CHOCOLATE["milk"], 1.35), 255)}
png("assets/easter/textures/item/chocolate_bucket.png", [[BUCKET_COLOURS[c] for c in row] for row in BUCKET])
for name in ("golden_egg", "chocolate_bucket", "hot_cross_bun"):
    out(f"assets/easter/models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"easter:item/{name}"}})
    out(f"assets/easter/items/{name}.json", {"model": {"type": "minecraft:model", "model": f"easter:item/{name}"}})


def find(item, low=1, high=1, weight=1, **more):
    n = {"type": "minecraft:uniform", "min": low, "max": high} if high > low else low
    return {"type": "minecraft:item", "name": item, "weight": weight, "modifier": [{"type": "minecraft:set_count", "count": n}, *more.get("modifier", [])]}


out("data/easter/loot_table/chests/treasure.json", {"type": "minecraft:chest", "pools": [
    {"rolls": 1, "entries": [find("easter:golden_egg")]},
    {"rolls": 3, "entries": [find(f"easter:{k}_chocolate_egg", 2, 4, modifier=[{"type": "minecraft:set_components", "components": {"minecraft:dyed_color": f}}])
                             for k in CHOCOLATE for f in FOILS]},
    {"rolls": {"type": "minecraft:uniform", "min": 4, "max": 6}, "entries": [
        find("minecraft:emerald", 2, 6, 10), find("minecraft:gold_ingot", 3, 8, 10), find("minecraft:diamond", 1, 3, 6), find("minecraft:golden_carrot", 2, 5, 8),
        find("minecraft:amethyst_shard", 3, 8, 6), find("minecraft:name_tag", 1, 1, 4), find("minecraft:saddle", 1, 1, 3), find("minecraft:lead", 1, 2, 3),
        find("minecraft:cherry_sapling", 1, 3, 4), find("minecraft:experience_bottle", 3, 8, 6), find("minecraft:golden_apple", 1, 1, 3), find("easter:sunstone", 4, 8, 4)]}]})

# ---- the worker rabbits: 64 x 64, each material a plain patch (see WorkerRabbitModel)
png("assets/easter/textures/entity/white.png", [[(255, 255, 255)] * 16] * 16)
COATS = [(0xA9794F, 0xE9D3B4, 0xF7A8C4), (0xF4F1EC, 0xFFFFFF, 0x8CCBF2), (0x8F8A93, 0xDAD7DD, 0xFFE07A), (0x5C4033, 0xC9A98A, 0xA6DE95)]
for i, (fur, light, apron) in enumerate(COATS):
    rng = random.Random(i)
    patches = [(0, 0, 32, 32, fur, 0.06), (32, 0, 32, 16, light, 0.04), (32, 16, 32, 16, apron, 0.02), (0, 32, 16, 8, 0xF59AB0, 0.02),
               (16, 32, 16, 8, 0x1E1518, 0), (32, 32, 32, 16, 0xB98A54, 0.12), (0, 40, 16, 8, 0xFFFFFF, 0), (16, 40, 16, 8, 0xF78FB3, 0.05),
               (0, 48, 32, 16, 0x7E4727, 0.05)]
    px = [[(0, 0, 0, 0)] * 64 for _ in range(64)]
    for x0, y0, w, h, colour, rough in patches:
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                px[y][x] = (*rgb(colour, 1 + rng.uniform(-rough, rough)), 255)
    png(f"assets/easter/textures/entity/worker_rabbit_{i}.png", px)

# ---- the Easter Bunny: 128 x 128, in the same way (see EasterBunnyModel)
rng = random.Random(2027)
px = [[(0, 0, 0, 0)] * 128 for _ in range(128)]
for x0, y0, w, h, colour, rough in [(0, 0, 64, 64, 0xF7F2EA, 0.03), (64, 0, 64, 32, 0xFFFFFF, 0.01), (64, 32, 64, 32, 0xB99AF0, 0.03), (0, 64, 32, 16, 0xF59AB0, 0.02),
                                    (32, 64, 32, 16, 0x2A1D22, 0), (64, 64, 64, 32, 0xB98A54, 0.12), (0, 80, 32, 16, 0xFFD95A, 0.05), (32, 80, 32, 16, 0xF76F9B, 0.04),
                                    (0, 96, 32, 16, 0x7EC8F5, 0.03), (32, 96, 32, 16, 0x8FDB7A, 0.03), (64, 96, 32, 16, 0x8C6BD1, 0.03)]:
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            px[y][x] = (*rgb(colour, 1 + rng.uniform(-rough, rough)), 255)
png("assets/easter/textures/entity/easter_bunny.png", px)
out("assets/easter/blockstates/hidden_egg.json", {"variants": {"": {"model": "easter:block/hidden_egg"}}})
out("assets/easter/models/block/hidden_egg.json", {"textures": {"particle": "minecraft:block/pink_concrete"}})

ITEMS = {"sunstone": "Sunstone", "skystone": "Skystone", "cloudstone": "Cloudstone", "conveyor": "Conveyor Belt", "egg_press": "Egg Press",
         "foil_wrapper": "Foil Wrapper", "paddle": "Chocolate Paddle", "milk_chocolate": "Melted Milk Chocolate",
         "dark_chocolate": "Melted Dark Chocolate", "white_chocolate": "Melted White Chocolate",
         "easter_basket": "Easter Basket", "hunt_sign": "Egg Hunt Sign", "egg_heap": "Heap of Easter Eggs",
         "painted_egg": "Painted Egg", "hand_painted_egg": "Hand-painted Egg", "paint_jars": "Paint Jars", "egg_sketch": "Egg Design", "hollow_egg": "Large Hollow Egg"}
# How a block's shown in a slot, where its own view would be too small or side on: turn, scale, move up, and anything to add.
# In the hand, on the ground and in an item frame it's still the block's model.
ICONS = {"hunt_sign": ([0, 180, 0], 0.7, -2.4, [box([3, 4.8, 6.7], [13, 15.2, 7], None, north={"texture": "#drawing", "uv": [3, 3, 13, 14]})]),
         "egg_sketch": ([0, 180, 0], 1.1, 0, []), "painted_egg": ([0, 0, 0], 1.1, 1.2, []),
         "paint_jars": ([30, 225, 0], 1.05, 4.5, []), "easter_basket": ([30, 225, 0], 0.85, 0.5, [])}
for name, (turn, scale, up, more) in ICONS.items():
    own = os.path.join(ROOT, f"assets/easter/models/block/{name}.json")
    out(f"assets/easter/models/item/{name}_icon.json", {"parent": f"easter:block/{name}", "gui_light": "front", **({"textures": {"drawing": "easter:block/egg_sketch_0"}} if name == "hunt_sign" else {}),
        **({"elements": json.load(open(own))["elements"] + more} if more else {}),
        "display": {"gui": {"rotation": turn, "translation": [0, up, 0], "scale": [scale] * 3}}})
for name in ITEMS:
    keeps = {"hand_painted_egg": ["easter:egg_art"], "hollow_egg": ["easter:egg_gift", "minecraft:dyed_color"]}.get(name)
    out(f"assets/easter/items/{name}.json", {"model": {"type": "minecraft:special", "base": f"easter:item/{name}", "model": {"type": f"easter:{name}"}} if keeps
        else {"type": "minecraft:select", "property": "minecraft:display_context", "cases": [{"when": "gui", "model": {"type": "minecraft:model", "model": f"easter:item/{name}_icon"}}],
              "fallback": {"type": "minecraft:model", "model": f"easter:block/{name}"}} if name in ICONS
        else {"type": "minecraft:model", "model": f"easter:block/{name}"}})
    out(f"data/easter/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{
        **({} if name == "hollow_egg" else {"condition": {"type": "minecraft:survives_explosion"}}),  # what's inside is never lost
        "entries": [{"type": "minecraft:item", "name": f"easter:{name}", **({"modifier": {
            "type": "minecraft:copy_components", "include": [*keeps, "minecraft:custom_name"], "source": "block_entity"}} if keeps else {})}], "rolls": 1}]})
out("assets/easter/lang/en_us.json", {
    "itemGroup.easter": "Easter Burrow",
    **{f"block.easter.{k}": v for k, v in ITEMS.items()},
    **{f"block.easter.{k}_chocolate_stream": f"Pouring {k.title()} Chocolate" for k in CHOCOLATE},
    **{f"item.easter.{k}_chocolate_egg": f"{k.title()} Chocolate Egg" for k in CHOCOLATE},
    "block.easter.daylight": "Daylight",
    "block.easter.chocolate": "Chocolate",
    "item.easter.chocolate_bucket": "Bucket of Chocolate",
    "item.easter.mini_egg": "Mini Egg",
    "message.easter.hunt.placed": "Sneak and click with chocolate eggs to hide them, then ring the bell on the sign",
    "message.easter.hunt.hidden": "Hidden! That makes %s",
    "message.easter.hunt.hide.on": "The hunt's on: wait until it's over to hide more",
    "message.easter.hunt.hide.nowhere": "It won't stay there. Try on the ground, or in grass, flowers or leaves",
    "message.easter.hunt.hide.claimed": "You can't hide eggs here",
    "message.easter.hunt.none": "There are no eggs to find yet",
    "message.easter.hunt.wait": "No peeking! Wait for the bell",
    "message.easter.hunt.yours": "You hid this one. Leave it for the others",
    "message.easter.hunt.start": "The egg hunt is on! Eggs to find: %s. Minutes: %s",
    "message.easter.hunt.found": "You've found %s! %s still hidden",
    "message.easter.hunt.bar": "Egg hunt: %s of %s found, %s left",
    "message.easter.hunt.over": "The egg hunt is over! Eggs never found: %s",
    "message.easter.hunt.over.all": "The egg hunt is over! Every egg was found",
    "message.easter.hunt.place": "%s. %s: %s",
    "sign.easter.hunt.title": "Egg Hunt",
    "sign.easter.hunt.hidden": "Eggs hidden: %s",
    "sign.easter.hunt.minutes": "%s minutes",
    "sign.easter.hunt.over": "Hunt over!",
    "sign.easter.hunt.found": "Found: %s of %s",
    "sign.easter.hunt.place": "%s. %s  %s",
    "screen.easter.hunt.hidden": "Eggs hidden so far: %s",
    "screen.easter.hunt.how": "Sneak and click with an egg to hide it",
    "screen.easter.hunt.time": "Time",
    "screen.easter.hunt.minutes": "%s minutes",
    "screen.easter.hunt.size": "Reaches",
    "screen.easter.hunt.blocks": "%s blocks",
    "screen.easter.hunt.edge": "Show the edge",
    "screen.easter.hunt.start": "Ring the bell!",
    "screen.easter.hunt.stop": "End the hunt",
    "item.easter.hand_painted_egg.by": "Painted by %s",
    "message.easter.paint.how": "Click the jars with a chicken's egg to paint it",
    "message.easter.paint.dyes": "You don't have all of those dyes any more",
    "screen.easter.paint": "Paint an Egg",
    "screen.easter.paint.front": "Front",
    "screen.easter.paint.back": "Back",
    "screen.easter.paint.bare": "Bare shell",
    "screen.easter.paint.needs": "You need %s",
    **{f"screen.easter.paint.tool.{k}": v for k, v in {"brush": "Brush", "big_brush": "Big brush", "fill": "Fill", "ring": "Ring", "stamp": "Stamp"}.items()},
    **{f"screen.easter.paint.stamp.{k}": k.title() for k in ("heart", "flower", "star", "rabbit", "carrot", "chick", "zigzag", "waves", "dots", "plait")},
    "screen.easter.paint.times.name": "Repeat",
    "screen.easter.paint.times": "Repeat ×%s",
    "screen.easter.paint.times.tip": "Paints the same thing this many times round the egg",
    "screen.easter.paint.undo": "Undo",
    "screen.easter.paint.clear": "Clean egg",
    "screen.easter.paint.later": "Finish later",
    "screen.easter.paint.done": "Done",
    "item.easter.hot_cross_bun": "Hot Cross Bun",
    "item.easter.hollow_egg.empty": "Put it down, then click it with something to hide inside",
    "item.easter.hollow_egg.full": "There's something inside!",
    "item.easter.hollow_egg.from": "From %s",
    "message.easter.gift.how": "It's empty. Click it with something to hide that inside",
    "message.easter.gift.no": "That won't go in an egg",
    "message.easter.gift.hidden": "Hidden! Break the egg to pick it up, then give it to someone",
    "message.easter.gift.from": "A present from %s. Happy Easter!",
    "message.easter.bun": "Hot cross buns on Good Friday! Twice as filling today",
    "message.easter.fish": "Good Friday fish! Twice as filling today",
    "item.easter.golden_egg": "Golden Easter Egg",
    "message.easter.basket.filled": "The Easter Bunny has filled your basket!",
    "message.easter.basket.carrot": "The Easter Bunny has filled your basket. He loved the carrot, and left you something special!",
    "commands.easter.bunny.basket": "The Easter Bunny has filled the baskets of %s player(s)",
    "commands.easter.bunny.no_basket": "No empty basket of theirs near their bed or near them",
    **{f"sign.easter.store.{i + 1}": line for i, line in enumerate(("The Egg Store", "All packed and", "ready for", "Easter Sunday"))},
    "block.easter.ingredient_hopper": "Ingredient Hopper",
    "block.easter.egg_chute": "Egg Basket",
    "block.easter.hidden_egg": "Hidden Easter Egg",
    "entity.easter.easter_bunny": "The Easter Bunny",
    "message.easter.bunny.home": "The Easter Bunny has been! He's hidden %s eggs for you outside, near your bed",
    "message.easter.bunny.here": "The Easter Bunny has been! He's hidden %s eggs for you around here",
    "message.easter.egg.found": "%s of %s eggs found",
    "message.easter.egg.all": "You found all %s eggs! Happy Easter!",
    "message.easter.egg.kept": "The Easter Bunny hid this one for %s",
    "commands.easter.bunny.visit": "The Easter Bunny has hidden eggs for %s player(s)",
    "commands.easter.bunny.work": "The Easter Bunny is off to his desk, near %s player(s)",
    "commands.easter.bunny.no_work": "There's no Easter Bunny with a studio within 48 blocks",
    **{f"book.easter.notebook.{i + 1}": page for i, page in enumerate((
        "Egg Designs\n\nby the Easter Bunny\n\nNo peeking before Easter Sunday!",
        "No. 1: Stripes\n\nPink, blue, then yellow. Let each one dry first. The apprentices always forget.",
        "No. 2: Spots\n\nUse the end of the brush, not the bristles.\n\nNo. 3: Zigzags\n\nTurn the egg, not the brush.",
        "No. 4: Flowers\n\nNot finished. Too much pink? Ask the painters.\n\nNote to self: more carrots."))},
    "commands.easter.bunny.glimpse": "The Easter Bunny is about, near %s player(s)",
    "commands.easter.bunny.nowhere": "There's nowhere for him there: try outdoors, on open ground in the Overworld",
    **{f"sign.easter.bunny.{i + 1}": line for i, line in enumerate(("Easter Bunny", "Treats for carrots", "Out hiding eggs", "Easter Sunday"))},
    "entity.easter.worker_rabbit": "Factory Rabbit",
    "message.easter.hopper.needs": "Still needs: %s cocoa beans, %s sugar, %s milk",
    "message.easter.hopper.started": "%s eggs on their way! Collect them from the big basket just past the packing shed in %s seconds",
    "message.easter.hopper.broken": "This isn't joined to a factory",
    "message.easter.chute.ready": "Your eggs are ready!",
    "message.easter.chute.wait": "Your eggs are on the belt: %s seconds to go",
    "message.easter.chute.empty": "Nothing of yours yet. Fill the hopper at the start of the line",
    "message.easter.chute.collected": "%s chocolate eggs, fresh off the line",
    **{f"sign.easter.hopper.{i + 1}": line for i, line in enumerate(("Make your own!", "2 cocoa beans", "1 sugar, 1 milk", "makes 12 eggs"))},
    **{f"sign.easter.chute.{i + 1}": line for i, line in enumerate(("", "Collect your", "eggs here", ""))},
    "commands.easter.date.real": "Today is %s. The next Easter Sunday is %s",
    "commands.easter.date.pretend": "Pretending today is %s. The next Easter Sunday is %s",
    "commands.easter.date.bad": "%s isn't a day: use friday, saturday, sunday, monday, YYYY-MM-DD or real",
    "biome.easter.warren": "The Warren",
})

out("data/easter/worldgen/structure/warren.json", {"type": "easter:warren", "biomes": "#easter:has_structure/warren",
    "spawn_overrides": {}, "step": "surface_structures"})
out("data/easter/worldgen/structure_set/warrens.json", {
    "placement": {"type": "minecraft:random_spread", "exclusion_zone": {"chunk_count": 12, "other_set": "minecraft:villages"},
                  "salt": 280327, "spacing": 24, "separation": 10},
    "structures": [{"structure": "easter:warren", "weight": 1}]})
out("data/easter/tags/worldgen/biome/has_structure/warren.json", {"values": [
    "minecraft:meadow", "minecraft:flower_forest", "minecraft:cherry_grove", "minecraft:plains", "minecraft:sunflower_plains"]})

NONE = {c: [] for c in ("ambient", "axolotls", "misc", "monster", "underground_water_creature", "water_ambient", "water_creature")}
out("data/easter/worldgen/biome/warren.json", {
    "attributes": {
        "minecraft:audio/background_music": {"default": {"max_delay": 12000, "min_delay": 6000, "sound": "minecraft:music.overworld.meadow"}},
        "minecraft:audio/ambient_sounds": {},
        "minecraft:gameplay/natural_mob_spawns": {"spawn_costs": {}, "spawns_by_category": {**NONE, "creature": [
            {"type": "minecraft:rabbit", "count": {"type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": 3}, "weight": 3},
            {"type": "minecraft:chicken", "count": {"type": "minecraft:uniform", "min_inclusive": 1, "max_inclusive": 3}, "weight": 2}]}},
        "minecraft:visual/ambient_light_color": "#5a5848",
        "minecraft:visual/block_light_tint": "#fffaf0",
        "minecraft:visual/fog_color": "#d8efc0",
        "minecraft:visual/sky_color": "#a8dcff",
    },
    "carvers": [], "downfall": 0.8, "effects": {"water_color": "#3fc4e4", "grass_color": "#7fd04a", "foliage_color": "#6cc23e"},
    "features": [], "has_precipitation": False, "temperature": 0.7})
