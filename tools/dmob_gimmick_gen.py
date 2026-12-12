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


if __name__ == "__main__":
    names = sys.argv[1:]
    for f in ALL:
        if not names or f.__name__ in names:
            f()
