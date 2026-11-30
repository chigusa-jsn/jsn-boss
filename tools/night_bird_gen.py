"""夜翼の大怪鳥：モデル＋テクスチャ＋発光マスク。 python3 tools/night_bird_gen.py
骨と膜の翼を持つ、青白く光る目の巨大な夜の鳥。いつも空を飛んでいるので、体は水平。正面は -Z。
翼は 根元（right_wing）と 先（right_wing_tip）の2節で、羽ばたきはアニメーションで付ける。
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from geo_tools import Model, mirror, hexc

K = 2.0
m = Model("night_bird", 256, 256, seed=111)


def c(o, s, mat, tag, rot=None, pivot=None):
    out = [[round(v * K * 2) / 2 for v in o], [0 if v == 0 else max(1, round(v * K)) for v in s], mat, tag]
    x = {}
    if rot: x["rot"] = list(rot)
    if pivot: x["pivot"] = [round(v * K * 2) / 2 for v in pivot]
    if x: out.append(x)
    return tuple(out)


def p(*xyz):
    return [round(v * K * 2) / 2 for v in xyz]


m.bone("root", [0, 0, 0])
m.bone("body", p(0, 14, 0), parent="root", cubes=[
    c([-5, 10, -9], [10, 8, 10], "feather", "chest"),
    c([-4, 10.5, 1], [8, 7, 8], "feather", "back"),
    c([-4.5, 9.5, -8], [9, 1, 14], "belly", "belly"),
    c([-1, 17.5, -6], [2, 1.5, 12], "bone", "spine"),
])
m.bone("neck", p(0, 15, -9), parent="body", cubes=[c([-3, 12, -12], [6, 6, 4], "feather", "neck"),
                                                     c([-4, 11.5, -11], [8, 7, 2], "ruff", "ruff")])
m.bone("head", p(0, 15, -12), parent="neck", cubes=[
    c([-4, 12, -18], [8, 7, 6], "feather", "skull"),
    c([-1.5, 12.5, -22], [3, 3, 4], "beak", "beak"),
    c([-1, 12, -23], [2, 1.5, 1.5], "beak", "beak_hook"),
    c([-4.5, 17, -15], [2, 4, 2], "feather", "ear_tuft", rot=[-25, 0, 15], pivot=[-3.5, 17, -14]),
    c([2.5, 17, -15], [2, 4, 2], "feather", "ear_tuft", rot=[-25, 0, -15], pivot=[3.5, 17, -14]),
])

# 翼：骨の腕と、そのあいだに張った膜（薄い板）
WING = [c([-20, 16.5, -4.5], [15, 1.5, 1.5], "bone", "wing_bone"),
        c([-20, 16.4, -3], [15, 0.4, 12], "membrane", "membrane"),
        c([-20, 16, -5], [15, 1, 3], "feather", "wing_edge")]
TIP = [c([-34, 16.5, -4], [14, 1.2, 1.2], "bone", "wing_bone"),
       c([-34, 16.4, -3], [14, 0.4, 10], "membrane", "membrane_tip"),
       c([-36, 16.2, -5], [4, 1, 2], "bone", "claw")]
for bones in (((-1.0, "right_wing", "right_wing_tip"),), ((1.0, "left_wing", "left_wing_tip"),)):
    for sg, wname, tname in bones:
        cubes_w = WING if sg < 0 else mirror(WING)
        cubes_t = TIP if sg < 0 else mirror(TIP)
        m.bone(wname, p(sg * 5, 17, -3), parent="body", rotation=[0, sg * -8, sg * -14], cubes=cubes_w)
        m.bone(tname, p(sg * 20, 17, -3), parent=wname, rotation=[0, sg * -12, sg * 22], cubes=cubes_t)

# 尾羽の扇
m.bone("tail", p(0, 15, 9), parent="body", rotation=[-10, 0, 0], cubes=[
    c([-6, 14.5, 9], [12, 0.5, 12], "tailfan", "tailfan"),
    c([-1, 14, 9], [2, 1, 13], "bone", "tail_bone"),
])
# 脚とかぎ爪（つかむ技で前に出す）
TALON = [c([-3.5, 5, -2], [2, 5, 2], "bone", "leg"), c([-4, 3.5, -3.5], [3, 1.5, 4], "beak", "talon")]
m.bone("right_leg", p(-2.5, 10, -1), parent="body", rotation=[40, 0, 0], cubes=TALON)
m.bone("left_leg", p(2.5, 10, -1), parent="body", rotation=[40, 0, 0], cubes=mirror(TALON))

# ---------------------------------------------------------------- texture
PAL = {
    "feather": ("#1c2234", "#2e3850", "#0a0c14"),
    "ruff": ("#2a3248", "#45507a", "#10121c"),
    "belly": ("#3a4460", "#5a6688", "#1a1e2c"),
    "bone": ("#c8d0dc", "#eef2f8", "#7a8494"),
    "membrane": ("#26304a", "#3a4870", "#10141e"),
    "tailfan": ("#1c2234", "#34406a", "#0a0c14"),
    "beak": ("#2a2a30", "#4a4a54", "#0e0e12"),
}
EYE = [hexc("#9ff0ff"), hexc("#ffffff")]
GLOW = hexc("#7fd8ff")


def details(m, mat, tag, face, rect):
    fx, fy, fw, fh = rect
    r = m.rng
    if mat in ("feather", "ruff", "tailfan") and face not in ("down",):
        for j in range(0, fh, 2):
            for k in range((j // 2) % 2, fw, 2):
                if r.random() < 0.5:
                    m.put(fx + k, fy + j, hexc("#0e1220"))
    if tag == "skull" and face == "north":
        ye = fh // 2 - 1
        for k in (1, fw - 3):
            for (dx, dy) in ((0, 0), (1, 0), (0, 1), (1, 1)):
                m.put(fx + k + dx, fy + ye + dy, EYE[0], glow=True)
            m.put(fx + k + (1 if k < fw // 2 else 0), fy + ye, EYE[1], glow=True)
    if mat == "membrane":
        for j in range(fh):
            for k in range(fw):
                vein = (k % 6 == 0) or (j % 7 == 0 and k % 2 == 0)
                if vein:
                    m.put(fx + k, fy + j, hexc("#6a7898"), a=230, glow=(k + j) % 9 == 0)
                else:
                    m.put(fx + k, fy + j, hexc("#26304a"), a=200)
        if tag == "membrane_tip":                 # 膜の先はぎざぎざ
            for k in range(fw):
                for j in range(fh - r.randrange(0, 3), fh):
                    m.clear(fx + k, fy + j)
    if tag == "tailfan" and face in ("up", "down"):
        for k in range(1, fw, 3):
            for j in range(fh):
                m.put(fx + k, fy + j, hexc("#4a5888"))
            m.put(fx + k, fy + fh - 1, GLOW, glow=True)
    if tag == "belly" and face == "down":
        for j in range(0, fh, 3):
            for k in range(fw):
                if (k + j) % 4 == 0:
                    m.put(fx + k, fy + j, hexc("#8a96b8"))
    if tag == "spine" and face == "up":
        for j in range(0, fh, 2):
            m.put(fx + fw // 2, fy + j, GLOW, glow=True)


m.paint(PAL, details, glow_mats=set(), outline_skip={"membrane", "feather", "tailfan"},
        soft={"mats": {"feather", "belly"}, "y": (0, 44), "dark": 0.75})
m.save()
