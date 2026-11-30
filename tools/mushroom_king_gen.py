"""キノコの王様：モデル＋テクスチャ＋発光マスク。 python3 tools/mushroom_king_gen.py
のんびり歩く大きなキノコ。茶色いかさに光る胞子の斑点、かさの上に小さな金の冠、柄に眠そうな顔、苔のひげ。
子分（mushroom_minion）は同じモデルを小さくして使う。正面は -Z。全体を K 倍の大きさで作る。
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from geo_tools import Model, mirror, hexc

K = 2.0
m = Model("mushroom_king", 256, 256, seed=131)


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
m.bone("body", p(0, 4, 0), parent="root", cubes=[
    c([-4, 4, -4], [8, 12, 8], "stem", "stem"),
    c([-4.5, 4, -4.5], [9, 2, 9], "moss", "moss"),
])
m.bone("cap", p(0, 16, 0), parent="body", cubes=[
    c([-9, 16, -9], [18, 5, 18], "cap", "cap"),
    c([-7, 21, -7], [14, 2, 14], "cap", "cap_top"),
    c([-8.5, 15.5, -8.5], [17, 0.5, 17], "gill", "gill"),
])
m.bone("crown", p(0, 23, 0), parent="cap", cubes=[
    c([-3, 23, -3], [6, 2, 6], "gold", "crown"),
    c([-3, 25, -3], [1, 1, 1], "gold", "crown_pt"), c([2, 25, -3], [1, 1, 1], "gold", "crown_pt"),
    c([-3, 25, 2], [1, 1, 1], "gold", "crown_pt"), c([2, 25, 2], [1, 1, 1], "gold", "crown_pt"),
    c([-0.5, 25, -3.2], [1, 1.5, 1], "gem", "crown_gem"),
])
ARM = [c([-6, 8, -1], [2, 6, 2], "stem", "arm"), c([-6.5, 7, -1.5], [3, 2, 3], "moss", "hand")]
m.bone("right_arm", p(-4, 13, 0), parent="body", cubes=ARM)
m.bone("left_arm", p(4, 13, 0), parent="body", cubes=mirror(ARM))
LEG = [c([-3.5, 0, -1.5], [3, 4, 3], "stem", "leg"), c([-3.8, 0, -2], [3.6, 1, 3.6], "moss", "foot")]
m.bone("right_leg", p(-2, 4, 0), parent="root", cubes=LEG)
m.bone("left_leg", p(2, 4, 0), parent="root", cubes=mirror(LEG))

# ---------------------------------------------------------------- texture
PAL = {
    "stem": ("#e8dcc0", "#f6eedc", "#b8a888"),
    "moss": ("#5a8a3a", "#7aaa4a", "#3a5a22"),
    "cap": ("#a8542a", "#c8703a", "#6a3018"),
    "gill": ("#d8c8a0", "#eadcb8", "#a89870"),
    "gold": ("#d8a820", "#ffe070", "#8a6a10"),
    "gem": ("#4ad8c8", "#a8fff0", "#1a8a80"),
}
SPORE = hexc("#8ff0e0")


def details(m, mat, tag, face, rect):
    fx, fy, fw, fh = rect
    r = m.rng
    # かさ：クリーム色の斑点の中が、ほんのり光る胞子
    if mat == "cap" and face != "down":
        for _ in range(max(1, fw * fh // 45)):
            k, j = r.randrange(max(1, fw - 2)), r.randrange(max(1, fh - 2))
            for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
                m.put(fx + k + dx, fy + j + dy, hexc("#f4e8c8"))
            m.put(fx + k, fy + j, SPORE, glow=True)
    # かさの裏：ひだ
    if mat == "gill" and face == "down":
        cx, cy = fx + fw // 2, fy + fh // 2
        for k in range(fw):
            for j in range(fh):
                if (abs(k - fw // 2) + abs(j - fh // 2)) % 3 == 0:
                    m.put(fx + k, fy + j, hexc("#a89870"))
    # 顔：眠そうな目、赤いほっぺ、小さな口
    if tag == "stem" and face == "north":
        ey = fy + fh // 3
        for sx in (fw // 4, fw - fw // 4 - 3):
            for k in range(3):
                m.put(fx + sx + k, ey, hexc("#2a1a10"))
            m.put(fx + sx + 1, ey + 1, hexc("#2a1a10"))
            m.put(fx + sx, ey + 3, hexc("#e8988a")); m.put(fx + sx + 1, ey + 3, hexc("#e8988a"))
        m.put(fx + fw // 2 - 1, ey + 4, hexc("#6a3a28")); m.put(fx + fw // 2, ey + 4, hexc("#6a3a28"))
    if mat == "stem" and face != "north" and face != "down":
        for _ in range(max(1, fw * fh // 40)):
            m.put(fx + r.randrange(fw), fy + r.randrange(fh), hexc("#d4c6a4"))
    if mat == "moss":
        for _ in range(max(1, fw * fh // 6)):
            m.put(fx + r.randrange(fw), fy + r.randrange(fh), hexc("#3a5a22") if r.random() < 0.6 else hexc("#8fd05a"))
    if mat == "gem":
        for j in range(fh):
            for k in range(fw):
                m.put(fx + k, fy + j, hexc("#4ad8c8"), glow=True)


m.paint(PAL, details, glow_mats=set(), outline_skip={"stem", "cap", "moss", "gill"},
        soft={"mats": {"stem", "cap"}, "y": (0, 50), "dark": 0.8})
m.save()
