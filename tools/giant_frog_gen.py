"""毒沼の大ガエル：モデル＋テクスチャ＋発光マスク。 python3 tools/giant_frog_gen.py
沼のぬしの大きなカエル。どっしり低い体、頭の上に飛び出した大きな目、紫に光る毒のいぼ、のどの鳴き袋。
舌（tongue）はふだん口の中にしまってあり、アニメーションで前へ伸ばす。正面は -Z。全体を K 倍の大きさで作る。
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from geo_tools import Model, mirror, hexc

K = 2.0
m = Model("giant_frog", 256, 256, seed=127)


def c(o, s, mat, tag, rot=None, pivot=None):
    out = [[round(v * K * 2) / 2 for v in o], [0 if v == 0 else max(1, round(v * K)) for v in s], mat, tag]
    x = {}
    if rot: x["rot"] = list(rot)
    if pivot: x["pivot"] = [round(v * K * 2) / 2 for v in pivot]
    if x: out.append(x)
    return tuple(out)


def p(*xyz):
    return [round(v * K * 2) / 2 for v in xyz]


# ---------------------------------------------------------------- model
m.bone("root", [0, 0, 0])
m.bone("body", p(0, 6, 0), parent="root", cubes=[
    c([-7, 3, -8], [14, 8, 15], "skin", "body"),
    c([-6, 2.5, -7], [12, 1, 13], "belly", "belly"),
    c([-5.5, 11, -5], [11, 1, 10], "skin", "back_hump"),
    c([-3, 11.5, -2], [2, 1, 2], "wart", "wart"),
    c([1.5, 11.5, 1], [2, 1, 2], "wart", "wart"),
    c([-4.5, 11.5, 3], [2, 1, 2], "wart", "wart"),
    c([3, 11.5, -4], [2, 1, 2], "wart", "wart"),
])

# 頭：平たくて口が大きい。下あご（jaw）がぱかっと開く
m.bone("head", p(0, 9, -7), parent="body", cubes=[
    c([-7.5, 8, -15], [15, 4, 8], "skin", "head"),
    c([-6.5, 7.5, -15.5], [13, 1, 1], "lip", "lip_upper"),
])
EYE = [c([-7, 11.5, -13], [4, 4, 4], "skin", "eye_lid"), c([-7.5, 12, -13.5], [4, 3, 3], "eye", "eye")]
m.bone("right_eye", p(-5, 12, -11), parent="head", cubes=EYE)
m.bone("left_eye", p(5, 12, -11), parent="head", cubes=mirror(EYE))
m.bone("jaw", p(0, 8, -8), parent="head", cubes=[
    c([-7, 5.5, -15], [14, 2.5, 8], "belly", "jaw"),
    c([-6.5, 7.8, -14.5], [13, 0.5, 7], "mouth", "mouth"),
])
m.bone("throat", p(0, 5.5, -10), parent="jaw", cubes=[c([-4.5, 3.5, -14], [9, 2.5, 6], "sac", "sac")])
m.bone("tongue", p(0, 7, -12), parent="jaw", cubes=[c([-1.5, 6.5, -14], [3, 1, 2], "tongue", "tongue"),
                                                    c([-2, 6.3, -14.5], [4, 1.5, 1], "tongue", "tongue_tip")])

# 前足：短くて、指先に丸い吸盤
FRONT = [c([-7.5, 1, -7], [3, 6, 3], "skin", "arm"), c([-8.5, 0, -9], [5, 1, 5], "toe", "hand")]
m.bone("front_right", p(-6, 6, -5.5), parent="body", cubes=FRONT)
m.bone("front_left", p(6, 6, -5.5), parent="body", cubes=mirror(FRONT))

# 後ろ足：たたんだ太もも → すね → 水かきのある大きな足
m.bone("hind_right", p(-6, 6, 4), parent="body", cubes=[c([-11, 2, 0], [5, 6, 9], "skin", "thigh")])
m.bone("hind_right_shin", p(-9, 3, 8), parent="hind_right", cubes=[c([-10.5, 1, -1], [3, 3, 9], "skin", "shin"),
                                                                   c([-11.5, 0, -6], [6, 1, 6], "toe", "foot")])
m.bone("hind_left", p(6, 6, 4), parent="body", cubes=mirror([c([-11, 2, 0], [5, 6, 9], "skin", "thigh")]))
m.bone("hind_left_shin", p(9, 3, 8), parent="hind_left", cubes=mirror([c([-10.5, 1, -1], [3, 3, 9], "skin", "shin"),
                                                                      c([-11.5, 0, -6], [6, 1, 6], "toe", "foot")]))

# ---------------------------------------------------------------- texture
PAL = {
    "skin": ("#4f7030", "#6f9442", "#2c4418"),
    "belly": ("#c9c47a", "#e4dfa0", "#8a8648"),
    "lip": ("#2c4418", "#3c5a22", "#1a2a0e"),
    "wart": ("#8a3aa8", "#c86bff", "#4a1a60"),
    "eye": ("#f0b020", "#ffd860", "#a06a08"),
    "mouth": ("#7a2a3a", "#a03a50", "#4a1420"),
    "sac": ("#e0dc98", "#f4f0c0", "#b0ac70"),
    "tongue": ("#d04a72", "#f07a9a", "#8a2444"),
    "toe": ("#3a5a22", "#5a7a32", "#22361a"),
}
SPOT = hexc("#8a3aa8")
SPOT_GLOW = hexc("#c86bff")
DARK = hexc("#22361a")


def details(m, mat, tag, face, rect):
    fx, fy, fw, fh = rect
    r = m.rng
    # 背中と頭：暗い斑点と、紫に光る毒のいぼ
    if mat == "skin" and face not in ("down",):
        for _ in range(max(1, fw * fh // 30)):
            k, j = r.randrange(fw), r.randrange(fh)
            m.put(fx + k, fy + j, DARK)
            if k + 1 < fw: m.put(fx + k + 1, fy + j, DARK)
        if face == "up" or tag in ("body", "thigh"):
            for _ in range(max(1, fw * fh // 70)):
                k, j = r.randrange(fw), r.randrange(fh)
                m.put(fx + k, fy + j, SPOT_GLOW, glow=True)
    if mat == "wart":
        for j in range(fh):
            for k in range(fw):
                m.put(fx + k, fy + j, SPOT_GLOW if (k + j) % 2 else SPOT, glow=(k + j) % 2 == 1)
    # 目：オレンジに縦長の黒い瞳
    if mat == "eye" and face in ("west", "east", "north", "south"):
        for j in range(fh):
            for k in range(fw):
                m.put(fx + k, fy + j, hexc("#e8a018") if (j == 0 or j == fh - 1) else hexc("#ffc838"))
        mid = fh // 2
        for k in range(1, fw - 1):              # 横長の黒い瞳
            m.put(fx + k, fy + mid, hexc("#100a04"))
            if fh > 4: m.put(fx + k, fy + mid - 1, hexc("#100a04"))
        m.put(fx + 1, fy + 1, hexc("#fff4c0"), glow=True)
    # 鳴き袋：うっすら筋
    if mat == "sac" and face == "down":
        for k in range(1, fw - 1, 4):
            m.put(fx + k, fy + fh // 2, hexc("#b8b860"))
    # 水かき：指の筋
    if mat == "toe" and face == "up":
        for k in range(0, fw, 3):
            for j in range(fh):
                m.put(fx + k, fy + j, hexc("#22361a"))


m.paint(PAL, details, glow_mats=set(), outline_skip={"skin", "belly", "sac"},
        soft={"mats": {"skin", "belly"}, "y": (0, 30), "dark": 0.75})
m.save()
