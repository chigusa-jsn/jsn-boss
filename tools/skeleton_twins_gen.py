"""骸骨の双子（剣士・弓使い）と、合体した「双魂の骸骨騎士」：モデル＋テクスチャ＋発光マスク。
python3 tools/skeleton_twins_gen.py
剣士は黒い骨と大きな曲刀・小さな丸盾、弓使いは青白い骨と長弓。おそろいの破れたマントと額の紋。
騎士は左半分が黒、右半分が青白の骨で、腕が4本（上の2本で曲刀、下の2本で長弓）。正面は -Z。
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from geo_tools import Model, mirror, hexc

BONE = {
    "dark": ("#2e2a36", "#4c4658", "#121016"),
    "pale": ("#d4e0e8", "#f4fbff", "#8a9aa6"),
}
EYES = {"dark": [hexc("#ff4a3a"), hexc("#ffc0a0")], "pale": [hexc("#7fe3ff"), hexc("#e8fbff")]}


def build(name, variant, K, seed):
    m = Model(name, 256, 256, seed=seed)

    def c(o, s, mat, tag, rot=None, pivot=None):
        out = [[round(v * K * 2) / 2 for v in o], [0 if v == 0 else max(1, round(v * K)) for v in s], mat, tag]
        x = {}
        if rot: x["rot"] = list(rot)
        if pivot: x["pivot"] = [round(v * K * 2) / 2 for v in pivot]
        if x: out.append(x)
        return tuple(out)

    def p(*xyz):
        return [round(v * K * 2) / 2 for v in xyz]

    knight = variant == "knight"
    # 左右で骨の色を分ける（騎士は右が黒、左が青白。双子はどちらも同じ色）
    RB = "bone_dark" if variant in ("sword", "knight") else "bone_pale"
    LB = "bone_pale" if variant in ("bow", "knight") else "bone_dark"
    cloth = "cloth"

    m.bone("root", [0, 0, 0])
    m.bone("body", p(0, 13, 0), parent="root", cubes=[
        c([-3, 11, -1.5], [3, 2, 3], RB, "pelvis"), c([0, 11, -1.5], [3, 2, 3], LB, "pelvis"),
        c([-0.75, 13, -0.25], [1.5, 4, 1.5], RB, "spine"),
        c([-3.5, 16, -2], [3.5, 7, 4], RB, "ribs"), c([0, 16, -2], [3.5, 7, 4], LB, "ribs"),
        c([-4.5, 22, -1.5], [4.5, 1.5, 3], RB, "collar"), c([0, 22, -1.5], [4.5, 1.5, 3], LB, "collar"),
        c([-4.5, 22.6, -1.9], [9, 0.6, 0.4], "gold", "clasp"),
    ] + ([c([-3.5, 13, -2.2], [7, 1, 4.4], "gold", "belt")] if knight else []))

    m.bone("cape", p(0, 23, 2), parent="body", rotation=[6, 0, 0], cubes=[
        c([-4.5, 8, 2], [9, 15, 0], cloth, "cape"),
    ])

    m.bone("head", p(0, 23.5, 0), parent="body", cubes=[
        c([-3.5, 24, -3.5], [3.5, 6.5, 7], RB, "skull"), c([0, 24, -3.5], [3.5, 6.5, 7], LB, "skull"),
        c([-2.5, 22.8, -3.6], [5, 1.4, 4], RB if variant != "bow" else LB, "jaw"),
        c([-0.6, 28.5, -3.7], [1.2, 1.2, 0.3], "gold", "mark"),
    ] + ([c([-4, 30.5, -1], [1, 3, 1], RB, "horn", rot=[0, 0, 20]), c([3, 30.5, -1], [1, 3, 1], LB, "horn", rot=[0, 0, -20])] if knight else []))

    def arm(side, y0, mat, name_, parent="body", weapon=None, rot=None):
        sx = -1 if side == "r" else 1
        x = sx * 5
        cubes = [c([x - 0.75, y0 - 7, -0.75], [1.5, 7, 1.5], mat, "upper_arm"),
                 c([x - 1.25, y0 - 1, -1.25], [2.5, 1.5, 2.5], mat, "shoulder"),
                 c([x - 0.7, y0 - 13, -0.7], [1.4, 6, 1.4], mat, "forearm"),
                 c([x - 1, y0 - 14.5, -1], [2, 1.5, 2], mat, "hand")]
        m.bone(name_, p(x, y0, 0), parent=parent, rotation=rot, cubes=cubes)
        if weapon:
            m.bone(name_ + "_item", p(x, y0 - 14, 0), parent=name_, cubes=weapon(x, y0 - 14))

    def scimitar(x, y):
        return [c([x - 0.5, y - 0.5, -1.5], [1, 1, 3], "grip", "grip"),
                c([x - 1.5, y - 1, -2.5], [3, 2, 1], "gold", "guard"),
                c([x - 0.3, y - 1, -11], [0.6, 2.2, 8.5], "steel", "blade"),
                c([x - 0.3, y - 0.2, -14], [0.6, 2, 3], "steel", "blade_tip", rot=[-20, 0, 0], pivot=[x, y, -11])]

    def buckler(x, y):
        sx = 1 if x > 0 else -1
        return [c([x + sx * 1.0 - (0 if sx > 0 else 0.8), y + 2, -2.5], [0.8, 5, 5], "steel", "shield"),
                c([x + sx * 1.6 - (0 if sx > 0 else 0.5), y + 4, -0.5], [0.5, 1, 1], "gold", "boss")]

    def longbow(x, y):
        return [c([x - 0.6, y - 1.5, -0.6], [1.2, 3, 1.2], "grip", "bow_grip"),
                c([x - 0.6, y + 1.5, -0.6], [1.2, 10, 1.2], "wood", "limb", rot=[-14, 0, 0], pivot=[x, y + 1.5, 0]),
                c([x - 0.6, y - 11.5, -0.6], [1.2, 10, 1.2], "wood", "limb", rot=[14, 0, 0], pivot=[x, y - 1.5, 0]),
                c([x - 0.6, y + 11, 2.0], [1.2, 1, 1.2], "gold", "nock"), c([x - 0.6, y - 12, 2.0], [1.2, 1, 1.2], "gold", "nock"),
                c([x - 0.1, y - 11, 2.4], [0.2, 22, 0.2], "string", "string")]

    if variant == "sword":
        arm("r", 22, RB, "right_arm", weapon=scimitar)
        arm("l", 22, LB, "left_arm", weapon=buckler)
    elif variant == "bow":
        arm("r", 22, RB, "right_arm")
        arm("l", 22, LB, "left_arm", weapon=longbow)
    else:
        arm("r", 22, RB, "right_arm", weapon=scimitar)
        arm("l", 22, LB, "left_arm", weapon=scimitar)
        arm("r", 18.5, RB, "right_arm2", rot=[0, 0, 10])
        arm("l", 18.5, LB, "left_arm2", weapon=longbow, rot=[0, 0, -10])

    LEG = [c([-2.75, 5, -0.75], [1.5, 6, 1.5], RB, "thigh"), c([-2.75, 0.5, -0.7], [1.4, 4.5, 1.4], RB, "shin"),
           c([-3, 0, -2.5], [2, 1, 3.5], RB, "foot")]
    m.bone("right_leg", p(-2, 11, 0), parent="root", cubes=LEG)
    m.bone("left_leg", p(2, 11, 0), parent="root", cubes=[(o, s, LB, t, *rest) for (o, s, _m, t, *rest) in mirror(LEG)])

    # ------------------------------------------------------------ texture
    cape_col = {"sword": ("#5a1a22", "#8a2a30", "#2a0a10"), "bow": ("#1f2e4a", "#33507a", "#0c1424"),
                "knight": ("#3a2240", "#5a3a68", "#160a1a")}[variant]
    PAL = {
        "bone_dark": BONE["dark"], "bone_pale": BONE["pale"],
        "cloth": cape_col,
        "gold": ("#c9a227", "#f0d56a", "#6a4e10"),
        "steel": ("#b8bec8", "#eef2f6", "#5a606a"),
        "grip": ("#3a2a22", "#5a4436", "#1a120e"),
        "wood": ("#6a4a2e", "#9a7046", "#2e1e10"),
        "string": ("#e8e8e0", "#ffffff", "#a8a8a0"),
    }

    def details(m, mat, tag, face, rect):
        fx, fy, fw, fh = rect
        r = m.rng
        side = "dark" if mat == "bone_dark" else "pale"
        # 肋骨：横のすき間を抜く
        if tag == "ribs" and face in ("north", "south", "west", "east"):
            for j in range(1, fh - 1, 2):
                for k in range(1 if face in ("north", "south") else 0, fw - (1 if face in ("north", "south") else 0)):
                    m.clear(fx + k, fy + j)
        # 頭蓋骨：目のくぼみに光る目
        if tag == "skull" and face == "north":
            ye, xe = fh // 2 - 1, fw // 2 - 1
            for (dx, dy) in ((0, 0), (1, 0), (0, 1), (1, 1)):
                m.put(fx + xe + dx, fy + ye + dy, hexc("#08060a"))
            m.put(fx + xe + (1 if mat == "bone_dark" else 0), fy + ye + 1, EYES[side][0], glow=True)
        if tag == "jaw" and face == "north":
            for k in range(0, fw, 2):
                m.put(fx + k, fy, hexc("#f0ece0") if side == "dark" else hexc("#ffffff"))
        # 骨のひび
        if mat.startswith("bone") and face not in ("down",) and fw * fh > 6:
            for _ in range(max(1, fw * fh // 30)):
                k, j = r.randrange(fw), r.randrange(fh)
                m.put(fx + k, fy + j, hexc(BONE[side][2]))
        # マント：裾がぼろぼろ、おそろいの紋
        if mat == "cloth":
            for k in range(fw):
                h = r.randrange(0, 5)
                for j in range(fh - h, fh):
                    m.clear(fx + k, fy + j)
            if face in ("south", "north") and fw > 8:
                cx, cy = fx + fw // 2, fy + fh // 3
                for (dx, dy) in ((0, -2), (-1, -1), (1, -1), (-2, 0), (2, 0), (-1, 1), (1, 1), (0, 2)):
                    m.put(cx + dx, cy + dy, hexc("#c9a227"))
                m.put(cx, cy, EYES["dark"][0], glow=True)
                m.put(cx - 1, cy, EYES["pale"][0], glow=True) if variant == "knight" else None
        if tag == "mark":
            for j in range(fh):
                for k in range(fw):
                    m.put(fx + k, fy + j, hexc("#f0d56a"), glow=(j + k) % 2 == 0)
        if tag == "limb" and face not in ("down", "up"):
            for j in range(0, fh, 3):
                for k in range(fw):
                    m.put(fx + k, fy + j, hexc("#c9a227"))
        if tag == "blade" and face in ("west", "east"):
            for k in range(fw):
                m.put(fx + k, fy, hexc("#ffffff"))
        if tag == "string":
            for j in range(fh):
                for k in range(fw):
                    m.put(fx + k, fy + j, hexc("#e8e8e0"))

    m.paint(PAL, details, glow_mats=set(), outline_skip={"cloth", "string"})
    m.save()


build("skeleton_twin_sword", "sword", 1.25, 91)
build("skeleton_twin_bow", "bow", 1.25, 92)
build("skeleton_knight", "knight", 1.6, 93)
