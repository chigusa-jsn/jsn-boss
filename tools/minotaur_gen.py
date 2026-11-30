"""三面六臂のミノタウロスと、第2形態の3体の分身：モデル＋テクスチャ＋発光マスク。
python3 tools/minotaur_gen.py
本体：牛の頭が3つ（真ん中：赤い目、右：金の目、左：紫の目）、腕が6本（上：大斧、真ん中：大弓、下：魔法の光）。
分身：斧の牛（赤い目・大きい・斧2本）、弓の牛（金の目・細い・大弓）、魔法の牛（紫の目・浮いている・光の玉）。
正面は -Z。
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from geo_tools import Model, mirror, hexc

EYE = {"red": hexc("#ff3a2a"), "gold": hexc("#ffd84a"), "purple": hexc("#c86bff")}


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

    thin = variant == "bow"
    W = 0.8 if thin else 1.0     # 体の太さ

    m.bone("root", [0, 0, 0])
    # 胴：たくましい胸と腹、西洋風の外套、腰布
    m.bone("body", p(0, 16, 0), parent="root", cubes=[
        c([-6 * W, 15, -3.5], [12 * W, 5, 7], "fur", "waist"),
        c([-7 * W, 20, -4], [14 * W, 9, 8], "fur", "chest"),
        c([-6.5 * W, 21, -4.3], [13 * W, 7, 0.5], "skin", "pecs"),
        c([-7.5 * W, 24, 3.8], [15 * W, 6, 1], "coat", "coat_back"),
        c([-7.6 * W, 26.5, -4.4], [15.2 * W, 3, 8.8], "coat", "coat_collar"),
        c([-6.5 * W, 14.5, -4], [13 * W, 1.5, 8], "leather", "belt"),
        c([-0.8, 14.6, -4.3], [1.6, 1.3, 0.4], "gold", "buckle"),
        c([-4 * W, 7, -4.2], [8 * W, 8, 0], "cloth", "loincloth"),
        c([-4 * W, 6, 4.1], [8 * W, 9, 0], "cloth", "loincloth_back"),
        c([-7.5 * W, 7, 4.5], [15 * W, 18, 0], "coat", "coat_tail"),
    ])

    heads = [("head", 0, "red")]
    if variant == "main":
        heads += [("head_right", -1, "gold"), ("head_left", 1, "purple")]
    elif variant == "bow":
        heads = [("head", 0, "gold")]
    elif variant == "magic":
        heads = [("head", 0, "purple")]

    m.bone("neck", p(0, 29, -1), parent="body", cubes=[c([-3, 28, -3.5], [6, 3, 6], "fur", "neck")])
    for hn, side, eye in heads:
        x = side * 9
        rot = [0, side * 30, side * -12] if side else None
        cubes = [
            c([x - 3.5, 30, -6], [7, 7, 7], "fur", "skull_" + eye),
            c([x - 2.5, 30, -9.5], [5, 4, 4], "muzzle", "muzzle"),
            c([x - 0.8, 30.5, -9.8], [1.6, 0.8, 0.4], "gold", "nose_ring"),
            c([x - 6.5, 35, -4], [3.5, 1.5, 1.5], "horn", "horn"),
            c([x - 7.5, 36, -4], [1.5, 3, 1.5], "horn", "horn_tip"),
            c([x + 3, 35, -4], [3.5, 1.5, 1.5], "horn", "horn"),
            c([x + 6, 36, -4], [1.5, 3, 1.5], "horn", "horn_tip"),
            c([x - 4.5, 33, -3], [1.5, 1, 2], "fur", "ear"), c([x + 3, 33, -3], [1.5, 1, 2], "fur", "ear"),
        ]
        m.bone(hn, p(x, 31, -2), parent="neck", rotation=rot, cubes=cubes)

    def arm(name_, side, y0, mat="fur", rot=None, item=None, thick=1.0):
        sx = -1 if side == "r" else 1
        x = sx * (7.5 * W + 1.5)
        t = thick
        cubes = [c([x - 2 * t, y0 - 7, -2 * t], [4 * t, 8, 4 * t], mat, "upper"),
                 c([x - 1.8 * t, y0 - 13, -1.8 * t], [3.6 * t, 6, 3.6 * t], "skin", "forearm"),
                 c([x - 2.1 * t, y0 - 10, -2.1 * t], [4.2 * t, 1.5, 4.2 * t], "leather", "bracer"),
                 c([x - 1.8 * t, y0 - 15, -1.8 * t], [3.6 * t, 2, 3.6 * t], "skin", "fist")]
        m.bone(name_, p(x, y0, 0), parent="body", rotation=rot, cubes=cubes)
        if item:
            m.bone(name_ + "_item", p(x, y0 - 14, 0), parent=name_, cubes=item(x, y0 - 14),
                   rotation=[-70, 0, 0] if item is axe else None)

    def axe(x, y):
        return [c([x - 0.6, y - 4, -0.6], [1.2, 16, 1.2], "wood", "haft"),
                c([x - 0.4, y + 7, -5.5], [0.8, 6, 5], "steel", "axe_head"),
                c([x - 0.4, y + 8, -7.5], [0.8, 4, 2], "steel", "axe_edge"),
                c([x - 0.7, y + 9, -1], [1.4, 2, 2], "gold", "axe_ring")]

    def bow(x, y):
        return [c([x - 0.7, y - 2, -0.7], [1.4, 4, 1.4], "leather", "bow_grip"),
                c([x - 0.6, y + 2, -0.6], [1.2, 11, 1.2], "wood", "limb", rot=[-15, 0, 0], pivot=[x, y + 2, 0]),
                c([x - 0.6, y - 13, -0.6], [1.2, 11, 1.2], "wood", "limb", rot=[15, 0, 0], pivot=[x, y - 2, 0]),
                c([x - 0.1, y - 12, 2.8], [0.2, 24, 0.2], "string", "string")]

    def orb(x, y):
        return [c([x - 1.5, y - 3.5, -1.5], [3, 3, 3], "magic", "orb"), c([x - 0.8, y - 2.8, -0.8], [1.6, 1.6, 1.6], "magic_core", "orb_core")]

    if variant == "main":
        arm("right_arm", "r", 28, rot=[0, 0, -12], item=axe)
        arm("left_arm", "l", 28, rot=[0, 0, 12], item=axe)
        arm("right_arm2", "r", 24, rot=[0, 0, -22], thick=0.85)
        arm("left_arm2", "l", 24, rot=[0, 0, 22], item=bow, thick=0.85)
        arm("right_arm3", "r", 20, rot=[0, 0, -32], item=orb, thick=0.75)
        arm("left_arm3", "l", 20, rot=[0, 0, 32], item=orb, thick=0.75)
    elif variant == "axe":
        arm("right_arm", "r", 28, rot=[0, 0, -8], item=axe, thick=1.15)
        arm("left_arm", "l", 28, rot=[0, 0, 8], item=axe, thick=1.15)
    elif variant == "bow":
        arm("right_arm", "r", 28, rot=[0, 0, -6], thick=0.85)
        arm("left_arm", "l", 28, rot=[0, 0, 6], item=bow, thick=0.85)
    else:
        arm("right_arm", "r", 28, rot=[0, 0, -10], item=orb, thick=0.8)
        arm("left_arm", "l", 28, rot=[0, 0, 10], item=orb, thick=0.8)

    # 脚：牛の脚とひづめ
    LEG = [c([-5.5 * W, 8, -2.5], [5 * W, 8, 5], "fur", "thigh"),
           c([-5 * W, 2, -1.5], [4 * W, 6, 4], "fur", "shin"),
           c([-5.5 * W, 0, -2.5], [5 * W, 2, 5], "hoof", "hoof")]
    m.bone("right_leg", p(-3 * W, 16, 0), parent="root", cubes=LEG)
    m.bone("left_leg", p(3 * W, 16, 0), parent="root", cubes=mirror(LEG))
    m.bone("tail", p(0, 15, 4), parent="body", rotation=[25, 0, 0], cubes=[c([-0.6, 6, 4], [1.2, 9, 1.2], "fur", "tail"),
                                                                       c([-1, 4, 4], [2, 3, 2], "dark", "tail_tuft")])

    # ------------------------------------------------------------ texture
    coat = {"main": ("#4a1a24", "#7a2a36", "#1e0a0e"), "axe": ("#5a1612", "#8a2a20", "#24080a"),
            "bow": ("#4a3a12", "#7a6020", "#1e160a"), "magic": ("#2e1a4a", "#4a2a7a", "#120a1e")}[variant]
    PAL = {
        "fur": ("#5a3a2a", "#7a5440", "#2a180e"),
        "skin": ("#6a4634", "#8a6048", "#321e14"),
        "muzzle": ("#8a6a5a", "#a88878", "#4a3428"),
        "dark": ("#2a1a12", "#3e2a1e", "#120a06"),
        "horn": ("#e8dcc0", "#fff8e8", "#9a8a6a"),
        "hoof": ("#2a2426", "#443c3e", "#0e0a0c"),
        "coat": coat,
        "cloth": ("#3a2a22", "#54402e", "#1a120c"),
        "leather": ("#4a2e1a", "#6a4428", "#20120a"),
        "gold": ("#c9a227", "#f0d56a", "#6a4e10"),
        "steel": ("#a8b0bc", "#e8eef4", "#4a505a"),
        "wood": ("#5a3a22", "#7a5432", "#2a1a0e"),
        "string": ("#e8e0d0", "#ffffff", "#a8a090"),
        "magic": ("#9a4aff", "#e0c0ff", "#4a1a8a"),
        "magic_core": ("#f4e8ff", "#ffffff", "#c8a8ff"),
    }

    def details(m, mat, tag, face, rect):
        fx, fy, fw, fh = rect
        r = m.rng
        if tag.startswith("skull_") and face == "north":
            col = EYE[tag[6:]]
            ye = fh // 2
            for k in (1, fw - 2):
                m.put(fx + k, fy + ye, hexc("#100808"))
                m.put(fx + k, fy + ye - 1, col, glow=True)
            for k in range(2, fw - 2):            # 額の白い模様
                if k == fw // 2 or k == fw // 2 - 1:
                    m.put(fx + k, fy + 1, hexc("#e8dcc0"))
        if mat == "fur" and face not in ("down",):
            for _ in range(max(1, fw * fh // 10)):
                m.put(fx + r.randrange(fw), fy + r.randrange(fh), hexc("#4a2e20"))
        if mat == "coat" and face not in ("down",):
            for k in range(fw):
                if k % 5 == 2:
                    for j in range(fh):
                        m.put(fx + k, fy + j, hexc(coat[2]))
            for k in range(fw):
                m.put(fx + k, fy, hexc("#c9a227"))
            if tag == "coat_tail":
                for k in range(fw):
                    h = r.randrange(0, 3)
                    for j in range(fh - h, fh):
                        m.clear(fx + k, fy + j)
        if mat == "cloth":
            for k in range(fw):
                if r.random() < 0.3:
                    m.clear(fx + k, fy + fh - 1)
        if mat == "magic" or mat == "magic_core":
            for j in range(fh):
                for k in range(fw):
                    m.put(fx + k, fy + j, hexc(PAL[mat][0] if (j + k) % 3 else PAL[mat][1]), glow=True)
        if tag == "axe_edge" and face in ("west", "east"):
            for j in range(fh):
                m.put(fx, fy + j, hexc("#ffffff"))
        if tag == "limb" and face not in ("down", "up"):
            for j in range(0, fh, 3):
                for k in range(fw):
                    m.put(fx + k, fy + j, hexc("#c9a227"))
        if tag == "pecs" and face == "north":
            for j in range(0, fh, 2):
                m.put(fx + fw // 2, fy + j, hexc("#321e14"))

    m.paint(PAL, details, glow_mats={"magic", "magic_core"}, outline_skip={"cloth", "string", "coat"})
    m.save()


build("minotaur", "main", 1.7, 101)
build("minotaur_axe", "axe", 1.3, 102)
build("minotaur_bow", "bow", 1.2, 103)
build("minotaur_magic", "magic", 1.15, 104)
