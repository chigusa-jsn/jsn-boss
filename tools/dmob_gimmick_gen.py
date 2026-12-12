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


if __name__ == "__main__":
    names = sys.argv[1:]
    for f in ALL:
        if not names or f.__name__ in names:
            f()
