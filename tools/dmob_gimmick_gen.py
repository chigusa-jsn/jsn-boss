"""ボスのギミックで置くもの（GimmickPart）のモデル。 python3 tools/dmob_gimmick_gen.py
  lightning_rod 避雷針（雷の獅子）   yarn_ball 毛玉（風の猫）
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from geo_tools import Model, hexc
from dmob_fire_gen import B, L, glow_all
from dmob_moon_gen import speckle

ALL = []


def part(fn):
    ALL.append(fn)
    return fn


@part
def lightning_rod():
    m = Model("lightning_rod", 64, 64, seed=601)
    m.bone("root", [0, 0, 0])
    m.bone("base", [0, 0, 0], parent="root", cubes=[B([-4, 0, -4], [8, 3, 8], "stone", "base"), B([-3, 3, -3], [6, 2, 6], "copper", "collar")])
    m.bone("rod", [0, 5, 0], parent="root", cubes=[
        B([-1, 5, -1], [2, 26, 2], "copper", "pole"),
        B([-3, 14, -0.5], [6, 1, 1], "copper", "arm1"), B([-0.5, 22, -3], [1, 1, 6], "copper", "arm2"),
        B([-2, 31, -2], [4, 4, 4], "orb", "orb")])
    pal = {"stone": ("#5a5a64", "#8a8a96", "#2a2a30"), "copper": ("#c87a4a", "#f0b080", "#7a4020"),
           "orb": ("#9ae8ff", "#ffffff", "#3a9ad8")}

    def det(m, mat, tag, face, rect):
        if mat == "orb": glow_all(m, rect)
        if mat == "copper" and face != "down": speckle(m, rect, "#5aa890", max(1, rect[2] * rect[3] // 8))
    m.paint(pal, det)
    m.save()


@part
def yarn_ball():
    m = Model("yarn_ball", 64, 64, seed=602)
    m.bone("root", [0, 0, 0])
    m.bone("ball", [0, 6, 0], parent="root", cubes=[
        B([-6, 0, -6], [12, 12, 12], "yarn", "core"), B([-6.5, 3, -6.5], [13, 6, 13], "yarn2", "band", [0, 30, 0]),
        B([-1, 11, -7], [2, 2, 5], "yarn2", "tail", [-30, 0, 0]), B([-1, 9, 5], [2, 2, 2], "glow", "bell")])
    pal = {"yarn": ("#e86a8a", "#ffa8c0", "#9a3050"), "yarn2": ("#f08aa4", "#ffc8d8", "#a84060"), "glow": ("#ffe27a", "#ffffff", "#c09030")}

    def det(m, mat, tag, face, rect):
        fx, fy, fw, fh = rect
        if mat == "glow": glow_all(m, rect)
        if mat in ("yarn", "yarn2"):
            for j in range(0, fh, 2):
                for k in range(fw):
                    if (k + j) % 4 == 0: m.put(fx + k, fy + j, hexc("#c04868"))
    m.paint(pal, det)
    m.save()


@part
def stone_pillar():
    m = Model("stone_pillar", 128, 128, seed=603)
    m.bone("root", [0, 0, 0])
    m.bone("pillar", [0, 0, 0], parent="root", cubes=[
        B([-7, 0, -7], [14, 4, 14], "stone_dark", "base"), B([-6, 4, -6], [12, 30, 12], "stone", "shaft"),
        B([-7, 34, -7], [14, 4, 14], "stone_dark", "cap"), B([-2, 20, -6.5], [4, 4, 1], "rune", "rune")])
    pal = {"stone": ("#8a7a68", "#b0a08a", "#4a4036"), "stone_dark": ("#5a5048", "#7a6e62", "#2a2420"), "rune": ("#c060ff", "#f0d0ff", "#6a20a0")}

    def det(m, mat, tag, face, rect):
        fx, fy, fw, fh = rect
        if mat == "rune": glow_all(m, rect)
        if mat == "stone" and face != "down":
            speckle(m, rect, "#6a5e50", fw * fh // 6)
            for y in range(0, fh, 6):
                for k in range(fw): m.put(fx + k, fy + y, hexc("#5a5044"))
    m.paint(pal, det)
    m.save()


@part
def generator():
    m = Model("generator", 128, 64, seed=604)
    m.bone("root", [0, 0, 0])
    m.bone("body", [0, 0, 0], parent="root", cubes=[
        B([-6, 0, -6], [12, 3, 12], "steel_dark", "base"), B([-4, 3, -4], [8, 12, 8], "steel", "body"),
        B([-5, 6, -5], [10, 2, 10], "copper", "coil1"), B([-5, 10, -5], [10, 2, 10], "copper", "coil2"),
        B([-1, 15, -1], [2, 4, 2], "steel", "mast")])
    m.bone("core", [0, 21, 0], parent="body", cubes=[B([-2, 19, -2], [4, 4, 4], "core", "core")])
    pal = {"steel": ("#8a909a", "#c0c6d0", "#4a4e56"), "steel_dark": ("#4a4e56", "#6a6e76", "#24262a"),
           "copper": ("#c87a4a", "#f0b080", "#7a4020"), "core": ("#ff5a3a", "#ffd0a0", "#a01a10")}

    def det(m, mat, tag, face, rect):
        fx, fy, fw, fh = rect
        if mat == "core": glow_all(m, rect)
        if tag == "body" and face in ("north", "south", "east", "west"):
            for y in (2, 5, 8):
                for k in range(1, fw - 1): m.put(fx + k, fy + y, hexc("#ff7a3a"), glow=True)
    m.paint(pal, det)
    m.save()


@part
def spider_drone():
    m = Model("spider_drone", 64, 64, seed=605)
    m.bone("root", [0, 0, 0])
    m.bone("body", [0, 3, 0], parent="root", cubes=[
        B([-3, 2, -3], [6, 3, 6], "steel", "body"), B([-1.5, 5, -1.5], [3, 1, 3], "lamp", "lamp")])
    for side, sx in (("right", -1), ("left", 1)):
        for i, z in enumerate((-2, 0, 2)):
            x0 = 3 if sx > 0 else -7
            m.bone(f"{side}_leg{i}", [sx * 3, 3, z], parent="root", cubes=[
                B([x0, 3, z - 0.5], [4, 1, 1], "steel_dark", f"leg{i}"), B([x0 + (3 if sx > 0 else 0), 0, z - 0.5], [1, 3, 1], "steel_dark", f"foot{i}")])
    pal = {"steel": ("#8a909a", "#c0c6d0", "#4a4e56"), "steel_dark": ("#4a4e56", "#6a6e76", "#24262a"), "lamp": ("#ff3a3a", "#ffc0c0", "#a01010")}

    def det(m, mat, tag, face, rect):
        if mat == "lamp": glow_all(m, rect)
    m.paint(pal, det)
    m.save()


@part
def night_egg():
    m = Model("night_egg", 128, 64, seed=606)
    m.bone("root", [0, 0, 0])
    m.bone("nest", [0, 0, 0], parent="root", cubes=[
        B([-7, 0, -7], [14, 2, 14], "twig", "nest"), B([-7, 2, -7], [14, 2, 2], "twig", "rimN"), B([-7, 2, 5], [14, 2, 2], "twig", "rimS"),
        B([-7, 2, -5], [2, 2, 10], "twig", "rimW"), B([5, 2, -5], [2, 2, 10], "twig", "rimE")])
    m.bone("egg", [0, 2, 0], parent="root", cubes=[
        B([-4, 2, -4], [8, 9, 8], "shell", "egg"), B([-3, 11, -3], [6, 2, 6], "shell", "top"), B([-3, 1, -3], [6, 1, 6], "shell", "bottom")])
    pal = {"twig": ("#4a3a2a", "#6a5440", "#241a12"), "shell": ("#2a2e4a", "#4a5070", "#14162a")}

    def det(m, mat, tag, face, rect):
        fx, fy, fw, fh = rect
        if mat == "shell" and face != "down":
            speckle(m, rect, "#9ae0ff", max(1, fw * fh // 10))
            for k in range(fw):
                if (k * 7) % 5 == 0: m.put(fx + k, fy + fh // 2, hexc("#c0f0ff"), glow=True)
        if mat == "twig": speckle(m, rect, "#2a1e14", fw * fh // 4)
    m.paint(pal, det)
    m.save()


@part
def shadow_blade():
    m = Model("shadow_blade", 64, 64, seed=607)
    m.bone("root", [0, 0, 0])
    m.bone("blade", [0, 0, 0], parent="root", cubes=[
        B([-1, 0, -0.5], [2, 16, 1], "blade", "blade"), B([-3, 16, -1], [6, 2, 2], "hilt", "guard"),
        B([-0.5, 18, -0.5], [1, 5, 1], "hilt", "grip"), B([-1, 23, -1], [2, 2, 2], "gem", "pommel")])
    m.bone("pool", [0, 0, 0], parent="root", cubes=[B([-6, 0, -6], [12, 0, 12], "pool", "pool")])
    pal = {"blade": ("#1a1424", "#4a3a5a", "#08060c"), "hilt": ("#2a2a30", "#5a5a64", "#101014"),
           "gem": ("#ff2a3a", "#ffc0c0", "#901018"), "pool": ("#100818", "#2a1838", "#000000")}

    def det(m, mat, tag, face, rect):
        fx, fy, fw, fh = rect
        if mat == "gem": glow_all(m, rect)
        if mat == "blade" and face in ("north", "south"):
            for y in range(fh): m.put(fx + fw // 2, fy + y, hexc("#ff3a4a"), glow=True)
    m.paint(pal, det)
    m.save()


def simple(name, tw, th, seed, bones, pal, glow=(), extra=None):
    m = Model(name, tw, th, seed=seed)
    m.bone("root", [0, 0, 0])
    for bname, pivot, cubes in bones:
        m.bone(bname, pivot, parent="root", cubes=cubes)

    def det(m, mat, tag, face, rect):
        if mat in glow: glow_all(m, rect)
        if extra: extra(m, mat, tag, face, rect)
    m.paint(pal, det)
    m.save()


@part
def rune_stone():
    def ex(m, mat, tag, face, rect):
        fx, fy, fw, fh = rect
        if mat == "stone" and face in ("north", "south", "east", "west"):
            speckle(m, rect, "#4a5260", fw * fh // 6)
            cx = fx + fw // 2
            for y in range(3, fh - 3): m.put(cx, fy + y, hexc("#ffd75a"), glow=True)
            for k in (-2, -1, 1, 2): m.put(cx + k, fy + 5 + abs(k), hexc("#ffd75a"), glow=True)
    simple("rune_stone", 128, 64, 608, [
        ("stone", [0, 0, 0], [B([-6, 0, -6], [12, 2, 12], "dark", "base"), B([-4, 2, -3], [8, 22, 6], "stone", "slab"), B([-3, 24, -2], [6, 3, 4], "stone", "top")]),
        ("chain", [0, 12, 0], [B([-5, 10, -4], [10, 2, 8], "gold", "band")])],
        {"stone": ("#7a8290", "#a8b0bc", "#3a4048"), "dark": ("#3a4048", "#5a6068", "#1a1e22"), "gold": ("#ffd75a", "#fff2b0", "#b08a20")},
        glow=("gold",), extra=ex)


@part
def king_crown():
    simple("king_crown", 64, 64, 609, [
        ("crown", [0, 0, 0], [B([-5, 0, -5], [10, 4, 10], "gold", "ring"),
                               B([-5, 4, -5], [2, 3, 2], "gold", "p1"), B([3, 4, -5], [2, 3, 2], "gold", "p2"),
                               B([-5, 4, 3], [2, 3, 2], "gold", "p3"), B([3, 4, 3], [2, 3, 2], "gold", "p4"),
                               B([-1, 1, -6], [2, 2, 1], "gem", "gem")])],
        {"gold": ("#c8a040", "#f0d070", "#6a5020"), "gem": ("#3aff6a", "#d0ffd8", "#108030")}, glow=("gem",),
        extra=lambda m, mat, tag, face, rect: speckle(m, rect, "#4a6a30", max(1, rect[2] * rect[3] // 8)) if mat == "gold" else None)


@part
def stone_lantern():
    simple("stone_lantern", 128, 64, 610, [
        ("lantern", [0, 0, 0], [B([-5, 0, -5], [10, 2, 10], "stone", "base"), B([-2, 2, -2], [4, 10, 4], "stone", "post"),
                                B([-4, 12, -4], [8, 2, 8], "stone", "deck"), B([-3, 14, -3], [6, 5, 6], "light", "box"),
                                B([-6, 19, -6], [12, 2, 12], "stone", "roof"), B([-1, 21, -1], [2, 2, 2], "stone", "knob")])],
        {"stone": ("#c8c4bc", "#e8e4dc", "#7a766e"), "light": ("#fff6d0", "#ffffff", "#e8c870")}, glow=("light",),
        extra=lambda m, mat, tag, face, rect: speckle(m, rect, "#9a968e", rect[2] * rect[3] // 6) if mat == "stone" else None)


@part
def water_seal():
    simple("water_seal", 128, 64, 611, [
        ("seal", [0, 0, 0], [B([-5, 0, -5], [10, 3, 10], "shell", "base"), B([-4, 3, -4], [8, 6, 8], "shell", "body"),
                             B([-2, 9, -2], [4, 4, 4], "gem", "gem")])],
        {"shell": ("#e8d8c0", "#fff4e0", "#9a8870"), "gem": ("#3ab0ff", "#d0f0ff", "#1060a0")}, glow=("gem",),
        extra=lambda m, mat, tag, face, rect: [m.put(rect[0] + k, rect[1] + j, hexc("#c8b498")) for j in range(0, rect[3], 2) for k in range(rect[2]) if (k + j) % 3 == 0] if mat == "shell" and face != "down" else None)


@part
def creeper_egg():
    def ex(m, mat, tag, face, rect):
        fx, fy, fw, fh = rect
        if mat == "egg" and face != "down":
            speckle(m, rect, "#2a7a2a", fw * fh // 4)
            for k in range(0, fw, 3): m.put(fx + k, fy + (k * 5) % max(1, fh), hexc("#c8ffc0"), glow=True)
    simple("creeper_egg", 64, 64, 612, [
        ("egg", [0, 0, 0], [B([-4, 0, -4], [8, 2, 8], "egg", "bottom"), B([-5, 2, -5], [10, 8, 10], "egg", "body"), B([-3, 10, -3], [6, 3, 6], "egg", "top")]),
        ("vine", [0, 0, 0], [B([-6, 0, -6], [12, 1, 12], "moss", "moss")])],
        {"egg": ("#4ab04a", "#7ae07a", "#1a5a1a"), "moss": ("#3a6a2a", "#5a8a3a", "#1a3a12")}, extra=ex)


@part
def candelabra():
    simple("candelabra", 64, 64, 613, [
        ("stand", [0, 0, 0], [B([-4, 0, -4], [8, 2, 8], "iron", "foot"), B([-1, 2, -1], [2, 18, 2], "iron", "pole"),
                              B([-7, 18, -1], [14, 2, 2], "iron", "arm"), B([-7, 20, -1], [2, 3, 2], "wax", "c1"),
                              B([-1, 20, -1], [2, 4, 2], "wax", "c2"), B([5, 20, -1], [2, 3, 2], "wax", "c3"),
                              B([-7, 23, -1], [2, 2, 2], "flame", "f1"), B([-1, 24, -1], [2, 2, 2], "flame", "f2"), B([5, 23, -1], [2, 2, 2], "flame", "f3")])],
        {"iron": ("#3a3a40", "#6a6a74", "#18181c"), "wax": ("#f0e6c8", "#ffffff", "#b0a080"), "flame": ("#ff9a2a", "#fff0a0", "#c04010")}, glow=("flame",))


@part
def void_crystal():
    simple("void_crystal", 64, 64, 614, [
        ("crystal", [0, 8, 0], [B([-3, 2, -3], [6, 12, 6], "crystal", "core", [0, 45, 0]), B([-2, 0, -2], [4, 2, 4], "crystal", "tipb", [0, 45, 0]),
                                B([-2, 14, -2], [4, 2, 4], "crystal", "tipt", [0, 45, 0])])],
        {"crystal": ("#5a1a8a", "#c080ff", "#2a0848")}, glow=("crystal",))



@part
def withered_root():
    def ex(m, mat, tag, face, rect):
        fx, fy, fw, fh = rect
        if mat == "bark" and face != "down":
            for k in range(0, fw, 2):
                for y in range(fh): 
                    if (y + k) % 5 == 0: m.put(fx + k, fy + y, hexc("#1a1410"))
        if mat == "rot":
            for k in range(0, fw, 3): m.put(fx + k, fy + (k * 7) % max(1, fh), hexc("#c060ff"), glow=True)
    simple("withered_root", 128, 64, 615, [
        ("roots", [0, 0, 0], [B([-6, 0, -6], [12, 2, 12], "rot", "base"), B([-3, 2, -3], [6, 10, 6], "bark", "trunk", [0, 0, 8]),
                             B([-2, 10, -4], [4, 8, 4], "bark", "bend", [20, 0, -10]), B([-1, 16, -6], [2, 6, 2], "bark", "tip", [40, 0, 0]),
                             B([2, 1, -1], [6, 2, 2], "bark", "side1", [0, 30, 20]), B([-8, 1, 0], [6, 2, 2], "bark", "side2", [0, -20, -20])])],
        {"bark": ("#3a2a22", "#5a4436", "#1a120e"), "rot": ("#2a1a30", "#4a2a5a", "#120818")}, glow=(), extra=ex)


@part
def sprout():
    simple("sprout", 64, 64, 616, [
        ("sprout", [0, 0, 0], [B([-3, 0, -3], [6, 1, 6], "soil", "soil"), B([-1, 1, -1], [2, 7, 2], "stem", "stem"),
                               B([1, 6, -1], [5, 1, 3], "leaf", "leafR", [0, 0, -20]), B([-6, 5, -2], [5, 1, 3], "leaf", "leafL", [0, 0, 20]),
                               B([-1, 8, -1], [2, 2, 2], "bud", "bud")])],
        {"soil": ("#4a3424", "#6a4c34", "#2a1c12"), "stem": ("#5aa040", "#8ad060", "#2a6020"), "leaf": ("#70c050", "#a8f080", "#3a7a28"),
         "bud": ("#ff9a3a", "#ffe0a0", "#c05010")}, glow=("bud",))


@part
def white_flower():
    simple("white_flower", 64, 64, 617, [
        ("flower", [0, 0, 0], [B([-1, 0, -1], [2, 10, 2], "stem", "stem"), B([-1, 4, -1], [4, 1, 2], "stem", "leaf"),
                               B([-4, 10, -4], [8, 2, 8], "petal", "petals"), B([-3, 12, -3], [6, 1, 6], "petal", "inner"),
                               B([-1, 12, -1], [2, 2, 2], "core", "core")])],
        {"stem": ("#5aa040", "#8ad060", "#2a6020"), "petal": ("#f4f4ff", "#ffffff", "#c8c8e0"), "core": ("#ffd75a", "#fff4b0", "#c09020")},
        glow=("petal", "core"))


@part
def element_crystal():
    simple("element_crystal", 64, 64, 618, [
        ("crystal", [0, 6, 0], [B([-2, 2, -2], [4, 10, 4], "crystal", "core", [0, 45, 0]), B([-1, 0, -1], [2, 2, 2], "crystal", "tipb", [0, 45, 0]),
                                B([-1, 12, -1], [2, 3, 2], "crystal", "tipt", [0, 45, 0])]),
        ("base", [0, 0, 0], [B([-4, 0, -4], [8, 1, 8], "stone", "base")])],
        {"crystal": ("#d8e8ff", "#ffffff", "#8aa0c8"), "stone": ("#5a5a64", "#8a8a96", "#2a2a30")}, glow=("crystal",))


if __name__ == "__main__":
    names = sys.argv[1:]
    for f in ALL:
        if not names or f.__name__ in names:
            f()
