"""泡沢のケルピー：モデル＋テクスチャ＋発光マスク。 python3 tools/kelpie_gen.py
水をまとった馬。たてがみと尻尾は水でできていて半透明、脚の先は蹄ではなく波になって消えている。
地面から少し浮いて駆ける。正面は -Z。全体を K 倍の大きさで作る。
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from geo_tools import Model, mirror, hexc

K = 1.6
m = Model("kelpie", 256, 256, seed=83)


def c(o, s, mat, tag):
    return ([round(v * K * 2) / 2 for v in o], [max(0, round(v * K)) if v == 0 else max(1, round(v * K)) for v in s], mat, tag)


def p(*xyz):
    return [round(v * K * 2) / 2 for v in xyz]


# ---------------------------------------------------------------- model
m.bone("root", [0, 0, 0])
m.bone("body", p(0, 20, 0), parent="root", cubes=[
    c([-4.5, 16, -11], [9, 10, 10], "hide", "chest"),
    c([-4, 16.5, -1], [8, 9, 9], "hide", "belly"),
    c([-4.5, 16, 8], [9, 10, 6], "hide", "hips"),
    c([-3.5, 15.5, -9], [7, 1, 18], "belly", "underside"),
    c([-0.5, 26, -6], [1, 1.5, 14], "fin", "spine_fin"),
])

# 首と頭：長い馬の顔、ひれのような耳、金のくつわ
m.bone("neck", p(0, 24, -9), parent="body", rotation=[-30, 0, 0], cubes=[
    c([-2.5, 22, -13], [5, 14, 6], "hide", "neck"),
])
m.bone("head", p(0, 36, -11), parent="neck", rotation=[65, 0, 0], cubes=[
    c([-3, 34, -17], [6, 6, 7], "hide", "skull"),
    c([-2.5, 34, -23], [5, 5, 6], "hide", "muzzle"),
    c([-2.6, 35.5, -21], [5.2, 0.5, 2], "bridle", "bridle_nose"),
    c([-3.1, 35.5, -17], [6.2, 0.5, 1], "bridle", "bridle_cheek"),
])
FIN_EAR = [c([-3, 39, -13], [1, 3, 3], "fin", "fin_ear"), c([-3, 42, -12], [1, 2, 2], "fin", "fin_tip")]
m.bone("right_ear", p(-2.5, 39, -12), parent="head", rotation=[-20, 0, 15], cubes=FIN_EAR)
m.bone("left_ear", p(2.5, 39, -12), parent="head", rotation=[-20, 0, -15], cubes=mirror(FIN_EAR))

# 水のたてがみ：首の後ろを流れ落ちる（3節）
m.bone("mane1", p(0, 36, -7), parent="neck", cubes=[c([-1.5, 28, -7], [3, 9, 3], "water", "mane")])
m.bone("mane2", p(0, 28, -7), parent="mane1", cubes=[c([-1.5, 21, -7], [3, 7, 3], "water", "mane")])
m.bone("mane3", p(0, 27, -5), parent="body", rotation=[20, 0, 0], cubes=[c([-1, 25.5, -5], [2, 2, 7], "water", "mane_back")])

# 脚：細く長い。膝から下は水の波になって消える
LEG_F = [c([-4.2, 8, -9.3], [2.6, 10, 2.6], "hide", "leg"), c([-4.7, 4, -9.8], [3.6, 4, 3.6], "water", "wave"),
         c([-5.2, 3, -10.3], [4.6, 1.5, 4.6], "foam", "foam")]
LEG_H = [c([-4.3, 12, 8.5], [3.6, 6, 5], "hide", "thigh"), c([-4, 8, 10], [3, 4, 2.6], "hide", "leg"),
         c([-4.5, 4, 9.7], [4, 4, 3.6], "water", "wave"), c([-5, 3, 9.2], [5, 1.5, 4.6], "foam", "foam")]
m.bone("front_right", p(-3, 17, -8), parent="body", cubes=LEG_F)
m.bone("front_left", p(3, 17, -8), parent="body", cubes=mirror(LEG_F))
m.bone("hind_right", p(-3, 17, 11), parent="body", cubes=LEG_H)
m.bone("hind_left", p(3, 17, 11), parent="body", cubes=mirror(LEG_H))

# 水の尻尾（3節、後ろへ流れて垂れる）
m.bone("tail1", p(0, 24, 14), parent="body", rotation=[10, 0, 0], cubes=[c([-1.5, 22, 14], [3, 3, 7], "water", "tail")])
m.bone("tail2", p(0, 23.5, 21), parent="tail1", rotation=[-25, 0, 0], cubes=[c([-2, 21.5, 21], [4, 4, 8], "water", "tail")])
m.bone("tail3", p(0, 23.5, 29), parent="tail2", rotation=[-25, 0, 0], cubes=[
    c([-2.5, 21, 29], [5, 5, 6], "water", "tail_tip"),
    c([0, 19, 30], [0, 8, 8], "foam", "tail_splash"),
])

# ---------------------------------------------------------------- texture
PAL = {
    "hide": ("#1f6670", "#2f8f98", "#0f3a44"),
    "belly": ("#7fc8c4", "#a8e4de", "#4a8f8c"),
    "fin": ("#3fb8c4", "#8fe8f0", "#1f6670"),
    "water": ("#5fd0f0", "#bff4ff", "#2a8fb8"),
    "foam": ("#e4fbff", "#ffffff", "#9fdcec"),
    "bridle": ("#c9a227", "#f0d56a", "#7a5e12"),
}
EYE = [hexc("#9ff6ff"), hexc("#ffffff")]
SCALE = hexc("#18525c")
DROP = hexc("#bff4ff")


def details(m, mat, tag, face, rect):
    fx, fy, fw, fh = rect
    r = m.rng
    # 体：うろこのような模様と、体の横を流れる水の筋
    if mat == "hide" and face not in ("down",):
        for j in range(0, fh, 3):
            for k in range((j // 3) % 2, fw, 3):
                if r.random() < 0.55:
                    m.put(fx + k, fy + j, SCALE)
        if face in ("west", "east") and tag in ("chest", "belly", "hips", "neck"):
            for _ in range(max(1, fw // 9)):
                k, y0 = r.randrange(fw), r.randrange(max(1, fh - 4))
                for j in range(y0, min(fh, y0 + 4)):
                    m.put(fx + min(fw - 1, k + (j - y0) // 2), fy + j, DROP, glow=True)
    # 顔：光る水色の目
    if tag == "skull" and face in ("west", "east"):
        ye, xe = fh // 3, fw // 3
        m.put(fx + xe, fy + ye, EYE[0], glow=True)
        m.put(fx + xe + 1, fy + ye, EYE[1], glow=True)
        m.put(fx + xe, fy + ye + 1, EYE[0], glow=True)
    if tag == "muzzle" and face == "north":
        for k in (1, fw - 2):
            m.put(fx + k, fy + fh // 2, hexc("#0a262c"))
    # 水：半透明で、ところどころ光る
    if mat == "water":
        for j in range(fh):
            for k in range(fw):
                base = PAL["water"][0] if (k + 2 * j) % 7 else PAL["water"][1]
                glow = (k * 3 + j) % 5 == 0
                a = 170 if not glow else 210
                if tag in ("tail_tip", "wave") and j >= fh - 2 and r.random() < 0.4:
                    m.clear(fx + k, fy + j)
                else:
                    m.put(fx + k, fy + j, hexc(base), a=a, glow=glow)
    if mat == "foam":
        for j in range(fh):
            for k in range(fw):
                if r.random() < 0.3:
                    m.clear(fx + k, fy + j)
                else:
                    m.put(fx + k, fy + j, hexc("#e4fbff"), a=200, glow=r.random() < 0.3)
    if mat == "fin" and face not in ("down",):
        for k in range(0, fw, 2):
            for j in range(fh):
                m.put(fx + k, fy + j, hexc("#8fe8f0"), glow=j == 0)


m.paint(PAL, details, glow_mats=set(), outline_skip={"water", "foam", "hide", "belly"},
        soft={"mats": {"hide", "belly"}, "y": (0, 40), "dark": 0.8})
m.save()
