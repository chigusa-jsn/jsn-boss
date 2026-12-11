"""月の都の敵（5-C）。 python3 tools/dmob_moon3_gen.py
  rabbit_soldier うさぎ兵（弱）   moon_ghost 月の亡霊（強・飛ぶ）
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from geo_tools import Model, hexc
from dmob_fire_gen import B, L, glow_all
from dmob_moon_gen import eyes, speckle, GLOW_BLUE, STAR
from dmob_moon2_gen import translucent


def rabbit_soldier():
    m = Model("rabbit_soldier", 128, 64, seed=301)
    m.bone("root", [0, 0, 0])
    LEG = [B([-3, 0, -1.5], [3, 9, 3], "fur", "leg"), B([-3, 0, -3], [3, 2, 5], "fur", "foot")]
    m.bone("right_leg", [-1.5, 9, 0], parent="root", cubes=LEG)
    m.bone("left_leg", [1.5, 9, 0], parent="root", cubes=L(LEG))
    m.bone("body", [0, 9, 0], parent="root", cubes=[
        B([-3.5, 9, -2], [7, 9, 4], "armor", "torso"), B([-4, 9, -2.5], [8, 2, 5], "cloth", "belt"),
        B([-1, 13, -2.5], [2, 2, 1], "gold", "crest"), B([-1, 9, 2], [2, 2, 2], "fur", "tail")])
    m.bone("head", [0, 18, 0], parent="body", cubes=[
        B([-3, 18, -3], [6, 6, 6], "fur", "head"), B([-3.5, 22, -3.5], [7, 2, 7], "armor", "helm"),
        B([-2.5, 24, 0], [2, 7, 1], "fur", "ear", [-8, 0, -8]), B([0.5, 24, 0], [2, 7, 1], "fur", "ear_l", [-8, 0, 8])])
    ARM = [B([-5.5, 10, -1], [2, 8, 2], "armor", "arm")]
    m.bone("right_arm", [-4.5, 17, 0], parent="body", cubes=ARM)
    m.bone("spear", [-4.5, 10, 0], parent="right_arm", cubes=[
        B([-5, 10, -10], [1, 1, 20], "wood", "shaft"), B([-5.5, 9.5, -13], [2, 2, 3], "blade", "tip")])
    m.bone("left_arm", [4.5, 17, 0], parent="body", cubes=L(ARM) + [B([5.5, 9, -4], [1, 7, 7], "armor", "shield")])
    pal = {"fur": ("#f4f2fa", "#ffffff", "#bcb8cc"), "armor": ("#b8c2d4", "#e8eef8", "#6a7488"), "cloth": ("#c0304a", "#e05a70", "#7a1a2a"),
           "gold": STAR, "wood": ("#8a6a4a", "#aa8a6a", "#5a4430"), "blade": ("#dfeaff", "#ffffff", "#8aa0c0")}

    def det(m, mat, tag, face, rect):
        fx, fy, fw, fh = rect
        if mat == "gold": glow_all(m, rect)
        if tag == "head" and face == "north":
            eyes(m, rect, (1, 4), 2, "#e04a6a")
            m.put(fx + 2, fy + 4, hexc("#ffb0c8")); m.put(fx + 3, fy + 4, hexc("#ffb0c8"))
        if tag in ("ear", "ear_l") and face == "north":
            for j in range(1, fh - 1): m.put(fx + fw // 2, fy + j, hexc("#ffc8d8"))
        if tag == "shield" and face in ("east", "west"):
            for k in range(2, fw - 2): m.put(fx + k, fy + fh // 2, hexc("#ffe27a"), glow=True)
    m.paint(pal, det)
    m.save()


def moon_ghost():
    m = Model("moon_ghost", 128, 64, seed=302)
    m.bone("root", [0, 0, 0])
    m.bone("body", [0, 4, 0], parent="root", cubes=[
        B([-4, 4, -3], [8, 9, 6], "robe", "skirt"), B([-3, 0, -2], [6, 4, 4], "robe", "tail"),
        B([-3.5, 13, -2.5], [7, 8, 5], "robe2", "torso"), B([-4, 17, -3], [8, 1, 6], "obi", "obi")])
    m.bone("head", [0, 21, 0], parent="body", cubes=[
        B([-3, 21, -3], [6, 6, 6], "skin", "head"), B([-3.5, 22, -1], [7, 8, 5], "hair", "hair"),
        B([-3.5, 26, -3.5], [7, 2, 4], "hair", "bangs"), B([-1, 28, 0], [2, 2, 2], "glow", "ornament")])
    SLEEVE = [B([-8, 12, -2.5], [4, 9, 5], "robe2", "sleeve"), B([-8.5, 9, -3], [5, 4, 6], "robe", "cuff")]
    m.bone("right_arm", [-5, 20, 0], parent="body", cubes=SLEEVE)
    m.bone("left_arm", [5, 20, 0], parent="body", cubes=L(SLEEVE))
    pal = {"robe": ("#8a9ad8", "#b8c4f4", "#4a5690"), "robe2": ("#c8d0f4", "#eef0ff", "#7a86b8"), "obi": ("#e0b84a", "#fff0a0", "#9a7420"),
           "skin": ("#e8eef8", "#ffffff", "#a8b0c8"), "hair": ("#1a1a30", "#34345a", "#0a0a16"), "glow": GLOW_BLUE}

    def det(m, mat, tag, face, rect):
        if mat == "glow": glow_all(m, rect)
        translucent(m, rect, 150, glow=mat in ("robe", "robe2"))
        if tag == "head" and face == "north":
            eyes(m, rect, (1, 4), 3, "#7ad8ff")
        if mat == "robe" and face in ("north", "south"): speckle(m, rect, "#fff4c0", rect[2] * rect[3] // 12, glow=True)
    m.paint(pal, det)
    m.save()


if __name__ == "__main__":
    rabbit_soldier(); moon_ghost()
