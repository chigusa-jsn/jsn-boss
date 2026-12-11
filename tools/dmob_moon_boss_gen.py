"""月のボス：玉兎。 python3 tools/dmob_moon_boss_gen.py"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from geo_tools import Model, hexc
from dmob_fire_gen import B, L, glow_all
from dmob_moon_gen import eyes, speckle, STAR


def gyokuto():
    m = Model("gyokuto", 128, 128, seed=401)
    m.bone("root", [0, 0, 0])
    LEG = [B([-5, 0, -3], [5, 10, 6], "fur", "leg"), B([-5.5, 0, -6], [6, 3, 9], "fur", "foot")]
    m.bone("right_leg", [-2.5, 10, 0], parent="root", cubes=LEG)
    m.bone("left_leg", [2.5, 10, 0], parent="root", cubes=L(LEG))
    m.bone("body", [0, 10, 0], parent="root", cubes=[
        B([-6, 10, -4], [12, 14, 8], "fur", "torso"),
        B([-6.5, 10, -4.5], [13, 6, 9], "hakama", "hakama"),
        B([-6.5, 16, -4.5], [13, 8, 9], "robe", "robe"),
        B([-7, 16, -5], [14, 2, 10], "obi", "obi"),
        B([-1.5, 17, -5.5], [3, 3, 1], "glow", "knot"),
        B([-2, 11, 4], [4, 4, 3], "fur", "tail")])
    m.bone("head", [0, 24, 0], parent="body", cubes=[
        B([-5, 24, -5], [10, 9, 9], "fur", "head"),
        B([-2, 25, -6], [4, 3, 1], "fur", "muzzle"),
        B([-4.5, 32, -0.5], [3, 14, 2], "fur", "ear", [-6, 0, -10]),
        B([1.5, 32, -0.5], [3, 14, 2], "fur", "ear_l", [-6, 0, 10]),
        B([-1, 33, -2], [2, 2, 2], "glow", "jewel")])
    ARM = [B([-10, 13, -2], [4, 11, 4], "robe", "arm"), B([-10, 12, -2], [4, 3, 4], "fur", "paw")]
    m.bone("right_arm", [-8, 23, 0], parent="body", cubes=ARM)
    m.bone("left_arm", [8, 23, 0], parent="body", cubes=L(ARM))
    # 杵（両手で持つ大きな杵）
    m.bone("kine", [-8, 13, -2], parent="right_arm", cubes=[
        B([-9, 12, -14], [2, 2, 16], "wood", "handle"),
        B([-12, 9, -22], [8, 8, 9], "wood2", "mallet"),
        B([-12.5, 8.5, -18], [9, 9, 1], "gold", "band")])
    pal = {"fur": ("#f8f6ff", "#ffffff", "#bcb8d4"), "robe": ("#f4f0f8", "#ffffff", "#b0a8c8"),
           "hakama": ("#c0304a", "#e05a70", "#7a1a2a"), "obi": ("#e0b84a", "#fff0a0", "#9a7420"),
           "glow": STAR, "wood": ("#9a7a52", "#ba9a72", "#5a4430"), "wood2": ("#b08a5a", "#d0aa7a", "#6a5032"),
           "gold": ("#e0b84a", "#fff0a0", "#9a7420")}

    def det(m, mat, tag, face, rect):
        fx, fy, fw, fh = rect
        if mat == "glow": glow_all(m, rect)
        if tag == "head" and face == "north":
            eyes(m, rect, (2, 6), 4, "#e04a6a", 2)
            m.put(fx + 1, fy + 6, hexc("#ffb0c8")); m.put(fx + 8, fy + 6, hexc("#ffb0c8"))
            for k in (3, 4, 5, 6): m.put(fx + k, fy + 1, hexc("#ffe27a"), glow=True)   # 額の月
        if tag in ("ear", "ear_l") and face == "north":
            for j in range(1, fh - 1): m.put(fx + 1, fy + j, hexc("#ffc8d8"))
        if mat == "robe" and face in ("north", "south"):
            speckle(m, rect, "#c8c0e0", fw * fh // 10)
        if tag == "muzzle" and face == "north":
            m.put(fx + 1, fy, hexc("#e07a90")); m.put(fx + 2, fy, hexc("#e07a90"))
    m.paint(pal, det)
    m.save()


if __name__ == "__main__":
    gyokuto()
