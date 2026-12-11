"""かぐや姫と、ギミックで出てくるもの。 python3 tools/dmob_kaguya_gen.py
  kaguya かぐや姫（ボス）  kaguya_bamboo 光る竹  moon_envoy 月の使者
  treasure_bowl 仏の御石の鉢  treasure_branch 蓬莱の玉の枝  treasure_robe 火鼠の皮衣
  treasure_jewel 龍の首の珠  treasure_shell 燕の子安貝
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from geo_tools import Model, hexc
from dmob_fire_gen import B, L, glow_all
from dmob_moon_gen import eyes, speckle, STAR, GLOW_BLUE
from dmob_moon2_gen import translucent


def kaguya():
    m = Model("kaguya", 128, 128, seed=501)
    m.bone("root", [0, 0, 0])
    m.bone("body", [0, 4, 0], parent="root", cubes=[
        B([-6, 0, -4], [12, 6, 9], "kimono3", "hem"), B([-5, 6, -3.5], [10, 8, 7], "kimono2", "skirt"),
        B([-4, 14, -2.5], [8, 9, 5], "kimono1", "torso"), B([-4.5, 16, -3], [9, 2, 6], "obi", "obi"),
        B([-4.5, 21, -3], [9, 2, 6], "kimono3", "collar")])
    m.bone("head", [0, 23, 0], parent="body", cubes=[
        B([-3.5, 23, -3.5], [7, 7, 7], "skin", "head"),
        B([-4, 24, -2], [8, 7, 6], "hair", "hair_back"), B([-4, 28, -4], [8, 3, 3], "hair", "bangs"),
        B([-3.5, 4, 2], [7, 20, 3], "hair", "hair_long"),
        B([-0.5, 30, -1], [1, 2, 1], "gold", "kanzashi"), B([-2.5, 31, -1], [5, 1, 1], "gold", "crown")])
    SLEEVE = [B([-10, 13, -3], [5, 9, 6], "kimono1", "sleeve"), B([-11, 8, -3.5], [6, 6, 7], "kimono2", "sleeve_low")]
    m.bone("right_arm", [-5, 22, 0], parent="body", cubes=SLEEVE)
    m.bone("left_arm", [5, 22, 0], parent="body", cubes=L(SLEEVE))
    m.bone("fan", [-8, 12, -3], parent="right_arm", cubes=[B([-11, 11, -6], [6, 5, 1], "gold", "fan", [0, 0, 15])])
    # 羽衣（体のまわりに浮かぶ帯）
    m.bone("hagoromo", [0, 18, 0], parent="body", cubes=[
        B([-12, 16, 3], [24, 1, 2], "veil", "veil_back"), B([-13, 6, 2], [1, 11, 2], "veil", "veil_r"),
        B([12, 6, 2], [1, 11, 2], "veil", "veil_l")])
    pal = {"kimono1": ("#f4e8f8", "#ffffff", "#b8a0c8"), "kimono2": ("#c05a8a", "#e88ab4", "#7a2a54"),
           "kimono3": ("#5a3a9a", "#8a6ad0", "#2a1a54"), "obi": ("#e0b84a", "#fff0a0", "#9a7420"),
           "skin": ("#fbefe8", "#ffffff", "#d8c0b8"), "hair": ("#14121e", "#2a2640", "#08060c"),
           "gold": STAR, "veil": ("#cfe8ff", "#ffffff", "#8ab0e0")}

    def det(m, mat, tag, face, rect):
        fx, fy, fw, fh = rect
        if mat == "gold": glow_all(m, rect)
        if mat == "veil": translucent(m, rect, 150, glow=True)
        if tag == "head" and face == "north":
            eyes(m, rect, (1, 4), 3, "#6a4ad0", 2)
            m.put(fx + 3, fy + 5, hexc("#e05a7a"))
        if mat in ("kimono1", "kimono2", "kimono3") and face in ("north", "south", "east", "west"):
            speckle(m, rect, "#ffe27a" if mat != "kimono1" else "#d8b8f0", fw * fh // 12, glow=mat == "kimono3")
    m.paint(pal, det)
    m.save()


def kaguya_bamboo():
    m = Model("kaguya_bamboo", 64, 64, seed=502)
    m.bone("root", [0, 0, 0])
    cubes = []
    for i in range(4):
        cubes.append(B([-2, i * 16, -2], [4, 15, 4], "stalk", f"seg{i}"))
        cubes.append(B([-2.5, i * 16 + 15, -2.5], [5, 1, 5], "node", f"node{i}"))
    cubes += [B([2, 40, -0.5], [6, 1, 1], "leaf", "leaf1", [0, 0, 20]), B([-8, 50, -0.5], [6, 1, 1], "leaf", "leaf2", [0, 0, -20])]
    m.bone("stalk", [0, 0, 0], parent="root", cubes=cubes)
    pal = {"stalk": ("#c8ffb0", "#f4ffe8", "#6ac080"), "node": ("#fff0a0", "#ffffff", "#c0a040"), "leaf": ("#8ae09a", "#c8ffd0", "#3a8a50")}

    def det(m, mat, tag, face, rect):
        glow_all(m, rect)
    m.paint(pal, det)
    m.save()


def moon_envoy():
    m = Model("moon_envoy", 128, 64, seed=503)
    m.bone("root", [0, 0, 0])
    m.bone("cloud", [0, 0, 0], parent="root", cubes=[
        B([-8, 0, -6], [16, 4, 12], "cloud", "c1"), B([-6, 3, -4], [12, 2, 8], "cloud", "c2"), B([-10, 1, -3], [3, 2, 6], "cloud", "c3"),
        B([7, 1, -3], [3, 2, 6], "cloud", "c4")])
    m.bone("body", [0, 5, 0], parent="root", cubes=[
        B([-4, 5, -3], [8, 12, 6], "robe", "robe"), B([-4.5, 13, -3.5], [9, 2, 7], "gold", "belt")])
    m.bone("head", [0, 17, 0], parent="body", cubes=[B([-3, 17, -3], [6, 6, 6], "mask", "head"),
                                                    B([-3.5, 22, -3.5], [7, 3, 7], "robe2", "hat"), B([-1, 25, -1], [2, 4, 2], "robe2", "hat_top")])
    ARM = [B([-7, 9, -2], [3, 8, 4], "robe", "sleeve")]
    m.bone("right_arm", [-4, 16, 0], parent="body", cubes=ARM)
    m.bone("left_arm", [4, 16, 0], parent="body", cubes=L(ARM))
    pal = {"cloud": ("#f4f4ff", "#ffffff", "#c0c4e0"), "robe": ("#f0f0f8", "#ffffff", "#a8a8c4"), "robe2": ("#3a3a7a", "#5a5aa8", "#1a1a40"),
           "gold": STAR, "mask": ("#ffffff", "#ffffff", "#c8c8d8")}

    def det(m, mat, tag, face, rect):
        if mat == "gold": glow_all(m, rect)
        if mat == "cloud": translucent(m, rect, 200, glow=True)
        if tag == "head" and face == "north":
            fx, fy, fw, fh = rect
            for k in (1, 4): m.put(fx + k, fy + 2, hexc("#1a1a30"))
            m.put(fx + 2, fy + 4, hexc("#c0304a")); m.put(fx + 3, fy + 4, hexc("#c0304a"))
    m.paint(pal, det)
    m.save()


def treasure(name, cubes, pal, glowmats=()):
    m = Model(name, 64, 64, seed=sum(map(ord, name)))
    m.bone("root", [0, 0, 0])
    m.bone("item", [0, 8, 0], parent="root", cubes=cubes)

    def det(m, mat, tag, face, rect):
        if mat in glowmats: glow_all(m, rect)
    m.paint(pal, det)
    m.save()


def treasures():
    treasure("treasure_bowl", [B([-4, 4, -4], [8, 1, 8], "stone", "base"), B([-5, 5, -5], [10, 4, 10], "stone", "bowl"),
                               B([-4, 8.5, -4], [8, 1, 8], "glow", "inside")],
             {"stone": ("#5a5a64", "#8a8a96", "#2a2a30"), "glow": ("#fff0a0", "#ffffff", "#e0c060")}, ("glow",))
    treasure("treasure_branch", [B([-0.5, 2, -0.5], [1, 12, 1], "gold", "trunk"), B([-4, 9, -0.5], [4, 1, 1], "gold", "br1", [0, 0, 30]),
                                 B([0.5, 11, -0.5], [4, 1, 1], "gold", "br2", [0, 0, -30]),
                                 B([-5, 11, -1], [2, 2, 2], "pearl", "p1"), B([3, 13, -1], [2, 2, 2], "pearl", "p2"), B([-1, 14, -1], [2, 2, 2], "pearl", "p3")],
             {"gold": ("#e0b84a", "#fff0a0", "#9a7420"), "pearl": ("#ffffff", "#ffffff", "#c8d8ff")}, ("pearl", "gold"))
    treasure("treasure_robe", [B([-5, 2, -1], [10, 12, 2], "fur", "robe"), B([-8, 9, -1], [3, 5, 2], "fur", "sl_r"), B([5, 9, -1], [3, 5, 2], "fur", "sl_l"),
                               B([-5.5, 2, -1.5], [11, 1, 3], "flame", "hem")],
             {"fur": ("#e8e4dc", "#ffffff", "#ff6a2a"), "flame": ("#ff7a2a", "#ffe08a", "#c0401a")}, ("flame",))
    treasure("treasure_jewel", [B([-3, 4, -3], [6, 6, 6], "jewel", "jewel"), B([-4, 6, -1], [8, 2, 2], "jewel2", "ring1"),
                                B([-1, 6, -4], [2, 2, 8], "jewel2", "ring2")],
             {"jewel": ("#4ad0ff", "#e8ffff", "#1a6aa0"), "jewel2": ("#ffe27a", "#ffffff", "#c09030")}, ("jewel", "jewel2"))
    treasure("treasure_shell", [B([-4, 4, -3], [8, 3, 6], "shell", "lower"), B([-4, 7, -2], [8, 3, 5], "shell2", "upper", [-25, 0, 0], [0, 7, 3]),
                                B([-1, 6, -2], [2, 2, 2], "pearl", "pearl")],
             {"shell": ("#f0d8c8", "#ffffff", "#b08a78"), "shell2": ("#f8e4d8", "#ffffff", "#c09a88"), "pearl": ("#ffffff", "#ffffff", "#c8d8ff")}, ("pearl",))


if __name__ == "__main__":
    kaguya(); kaguya_bamboo(); moon_envoy(); treasures()
