"""エンドの外側の島の敵（jsn-Craft の虚ろの社・砦・天空の塔）。 python3 tools/dmob_endisle_gen.py
  utsuro_musha 虚ろ武者（強）   uki_tourou 浮き灯籠（弱・飛ぶ）   shishou_kui 紫晶喰い（弱）
  utsuro_taisho 虚ろの大将（中ボス）  oo_tourou 大灯籠（中ボス・飛ぶ）  shishou_joou 紫晶の女王（中ボス）
  tokoyo_mamoribito 常世の守り人（天空の塔のボス・飛ぶ）
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from geo_tools import Model, hexc
from dmob_fire_gen import B as _B, L, glow_all


def B(o, s, *a):   # 大きさは整数に（テクスチャの面が整数でないと塗れない）
    return _B(o, [max(1, int(round(v))) for v in s], *a)
from dmob_moon_gen import eyes, speckle
from dmob_moon2_gen import translucent

ARMOR = ("#3a2a58", "#5a4288", "#1a1028")
TRIM = ("#c8a040", "#ffe080", "#7a5a10")
MIST = ("#8a5ad0", "#c8a0ff", "#4a2a80")
GLOWP = ("#d090ff", "#f8e8ff", "#8a4ad0")
BLADE = ("#cfc8e8", "#ffffff", "#7a70a0")
CRYS = ("#9a6ae0", "#e0c8ff", "#4a2a90")
SHELL = ("#2a2038", "#4a3a60", "#120c1a")
PAPER = ("#f0e4c8", "#fff8e8", "#a89878")
STONE = ("#c8cba0", "#e4e7c0", "#8a8c68")
ROBE = ("#e8e4f4", "#ffffff", "#9a94b4")
WING = ("#c8b8f0", "#f4eeff", "#7a6aa8")


def musha(name, scale_cape=False, seed=401):
    m = Model(name, 128, 128, seed=seed)
    m.bone("root", [0, 0, 0])
    LEG = [B([-3.5, 0, -2], [3.5, 12, 4], "armor", "leg"), B([-4, 0, -2.5], [4.5, 2, 5], "trim", "boot")]
    m.bone("right_leg", [-1.8, 12, 0], parent="root", cubes=LEG)
    m.bone("left_leg", [1.8, 12, 0], parent="root", cubes=L(LEG))
    body = [B([-4.5, 12, -2.5], [9, 11, 5], "armor", "torso"), B([-5.5, 9, -3.5], [11, 5, 7], "armor", "kusazuri"),
            B([-5, 18, -3], [10, 2, 6], "trim", "do_band"), B([-1, 13, -3.2], [2, 4, 1], "glowp", "core")]
    if scale_cape: body.append(B([-5, 4, 2.5], [10, 19, 1], "mist", "cape"))
    m.bone("body", [0, 12, 0], parent="root", cubes=body)
    m.bone("head", [0, 23, 0], parent="body", cubes=[
        B([-3.5, 23, -3.5], [7, 7, 7], "mist", "face"), B([-4.5, 28, -4.5], [9, 3, 9], "armor", "kabuto"),
        B([-5.5, 27, -2], [11, 2, 6], "armor", "shikoro"), B([-4, 30, -5], [2, 5, 1], "trim", "horn", [0, 0, 20]),
        B([2, 30, -5], [2, 5, 1], "trim", "horn_l", [0, 0, -20]), B([-1, 30, -5], [2, 2, 1], "glowp", "maedate")])
    ARM = [B([-8, 13, -2], [3.5, 10, 4], "armor", "arm"), B([-8.5, 19, -3], [4.5, 4, 6], "armor", "sode")]
    m.bone("right_arm", [-6, 22, 0], parent="body", cubes=ARM)
    m.bone("left_arm", [6, 22, 0], parent="body", cubes=L(ARM))
    L_ = 26 if scale_cape else 18
    m.bone("katana", [-6, 13, 0], parent="right_arm", cubes=[
        B([-7, 12.5, -3], [1.5, 1.5, 4], "trim", "tsuka"), B([-7.2, 12.3, -4], [2, 2, 1], "armor", "tsuba"),
        B([-6.9, 12.8, -4 - L_], [1.2, 1, L_], "blade", "blade")])
    pal = {"armor": ARMOR, "trim": TRIM, "mist": MIST, "glowp": GLOWP, "blade": BLADE}

    def det(m, mat, tag, face, rect):
        if mat == "glowp": glow_all(m, rect)
        if mat == "mist":
            translucent(m, rect, 175, glow=True)
            if tag == "face" and face == "north": eyes(m, rect, (1, 4), 3, "#ffe0ff")
        if mat == "armor" and face in ("north", "south", "east", "west"):
            fx, fy, fw, fh = rect
            for j in range(1, fh, 3):
                for k in range(fw): m.put(fx + k, fy + j, hexc(ARMOR[2]))
        if tag == "blade": glow_all(m, rect)
    m.paint(pal, det)
    m.save()


def lantern(name, big=False, seed=402):
    m = Model(name, 128, 128, seed=seed)
    m.bone("root", [0, 0, 0])
    if not big:   # 提灯のおばけ
        m.bone("body", [0, 8, 0], parent="root", cubes=[
            B([-4, 4, -4], [8, 10, 8], "paper", "body"), B([-3, 14, -3], [6, 2, 6], "wood", "cap"),
            B([-3, 2, -3], [6, 2, 6], "wood", "bottom"), B([-0.5, 16, -0.5], [1, 3, 1], "wood", "hook"),
            B([-1, 18, -1], [2, 2, 2], "flame", "flame")])
        m.bone("tongue", [0, 6, -4], parent="body", cubes=[B([-1.5, 3, -5], [3, 4, 1], "tongue", "tongue", [20, 0, 0])])
        m.bone("tassel", [0, 2, 0], parent="body", cubes=[B([-0.5, -3, -0.5], [1, 5, 1], "tassel", "tassel")])
    else:         # 大きな石灯籠
        m.bone("body", [0, 0, 0], parent="root", cubes=[
            B([-6, 0, -6], [12, 3, 12], "stone", "base"), B([-2.5, 3, -2.5], [5, 9, 5], "stone", "pillar"),
            B([-5, 12, -5], [10, 2, 10], "stone", "saddle"), B([-4.5, 14, -4.5], [9, 8, 9], "stone", "firebox"),
            B([-3.5, 15, -4.7], [7, 6, 1], "flame", "window"), B([-3.5, 15, 3.7], [7, 6, 1], "flame", "window_b"),
            B([-7, 22, -7], [14, 3, 14], "stone", "roof"), B([-4, 25, -4], [8, 2, 8], "stone", "roof2"),
            B([-1.5, 27, -1.5], [3, 3, 3], "glowp", "jewel")])
        for i, x in enumerate((-10, 10)):
            m.bone(f"orb{i}", [x, 18, 0], parent="body", cubes=[B([x - 1.5, 16.5, -1.5], [3, 3, 3], "flame", f"orb{i}")])
    pal = {"paper": PAPER, "wood": ("#3a2418", "#6a4428", "#1a0c06"), "flame": ("#b070ff", "#f0d8ff", "#6a30c0"),
           "tongue": ("#d04060", "#ff7090", "#801830"), "tassel": ("#8a3ad0", "#c080ff", "#4a1a80"), "stone": STONE, "glowp": GLOWP}

    def det(m, mat, tag, face, rect):
        if mat in ("flame", "glowp"): glow_all(m, rect)
        fx, fy, fw, fh = rect
        if tag == "body" and face in ("north", "south", "east", "west"):
            for j in range(1, fh, 2):
                for k in range(fw): m.put(fx + k, fy + j, hexc("#d8c8a8"))
            if face == "north":
                eyes(m, rect, (1, fw - 3), 3, "#c070ff")
                for k in range(2, fw - 2): m.put(fx + k, fy + fh - 4, hexc("#4a1a3a"))
            else:
                for j in range(2, fh - 2):
                    for k in range(2, fw - 2): m.put(fx + k, fy + j, hexc("#ffe8c0"), glow=True)
        if mat == "stone" and face in ("north", "south", "east", "west"): speckle(m, rect, "#a8aa84", fw * fh // 10)
    m.paint(pal, det)
    m.save()


def beetle(name, queen=False, seed=403):
    m = Model(name, 128, 128, seed=seed)
    m.bone("root", [0, 0, 0])
    m.bone("body", [0, 4, 0], parent="root", cubes=[
        B([-5, 3, -6], [10, 6, 13], "shell", "shell"), B([-4, 2, -7], [8, 4, 2], "shell", "thorax"),
        B([-1.5, 9, -3], [3, 5, 3], "crys", "c1", [-15, 0, 0]), B([-4, 8, 0], [2, 5, 2], "crys", "c2", [0, 0, 20]),
        B([2, 8, 2], [2, 6, 2], "crys", "c3", [0, 0, -20]), B([-1, 8, 4], [2, 4, 2], "crys", "c4", [15, 0, 0])]
        + ([B([-6, 8, -5], [2, 9, 2], "crys", "q1", [0, 0, 30]), B([4, 8, -5], [2, 9, 2], "crys", "q2", [0, 0, -30]),
            B([-1.5, 9, -6], [3, 11, 3], "crys", "q3", [-10, 0, 0])] if queen else []))
    m.bone("head", [0, 5, -7], parent="body", cubes=[
        B([-3, 3, -11], [6, 4, 4], "shell", "head"), B([-3.5, 3, -14], [2, 2, 4], "crys", "mand", [0, -20, 0]),
        B([1.5, 3, -14], [2, 2, 4], "crys", "mand_l", [0, 20, 0])]
        + ([B([-3, 7, -10], [6, 3, 2], "glowp", "crown")] if queen else []))
    for side, sx in (("r", -1), ("l", 1)):
        for i, z in enumerate((-4, 0, 4)):
            x = sx * 5
            m.bone(f"leg_{side}{i}", [x, 5, z], parent="body", cubes=[
                B([min(x, x + sx * 6), 4, z - 0.75], [6, 1.5, 1.5], "shell", f"leg_{side}{i}", [0, 0, sx * -30])])
    pal = {"shell": SHELL, "crys": CRYS, "glowp": GLOWP}

    def det(m, mat, tag, face, rect):
        if mat == "crys":
            glow_all(m, rect)
        if tag == "head" and face == "north": eyes(m, rect, (1, rect[2] - 2), 1, "#e0b0ff")
        if tag == "shell" and face == "up": speckle(m, rect, "#8a6ac8", rect[2] * rect[3] // 8, glow=True)
    m.paint(pal, det)
    m.save()


def guardian():
    m = Model("tokoyo_mamoribito", 256, 128, seed=404)
    m.bone("root", [0, 0, 0])
    m.bone("body", [0, 10, 0], parent="root", cubes=[
        B([-5, 0, -3.5], [10, 12, 7], "robe", "skirt"), B([-4.5, 12, -2.5], [9, 11, 5], "robe", "torso"),
        B([-5, 16, -3], [10, 2, 6], "trim", "obi"), B([-1.5, 18, -3.2], [3, 3, 1], "glowp", "mirror"),
        B([-6, 21, -3], [12, 2, 6], "trim", "collar")])
    m.bone("head", [0, 23, 0], parent="body", cubes=[
        B([-3.5, 23, -3.5], [7, 7, 7], "mask", "head"), B([-4, 27, -1], [8, 9, 5], "hair", "hair"),
        B([-6, 33, 1], [12, 12, 1], "halo", "halo")])
    SLEEVE = [B([-9, 12, -2.5], [4, 10, 5], "robe", "sleeve"), B([-9.5, 10, -3], [5, 4, 6], "trim", "cuff")]
    m.bone("right_arm", [-6, 22, 0], parent="body", cubes=SLEEVE)
    m.bone("left_arm", [6, 22, 0], parent="body", cubes=L(SLEEVE))
    m.bone("staff", [-7, 12, 0], parent="right_arm", cubes=[
        B([-7.5, -6, -0.5], [1, 30, 1], "trim", "shaft"), B([-9.5, 22, -0.5], [5, 5, 1], "glowp", "ring")])
    for side, sx in (("right_wing", -1), ("left_wing", 1)):
        m.bone(side, [sx * 3, 20, 3], parent="body", cubes=[
            B([min(sx * 3, sx * 3 + sx * 16), 10, 3], [16, 14, 1], "wing", side),
            B([min(sx * 3, sx * 3 + sx * 22), 14, 3.2], [22, 8, 1], "wing", side + "_tip")])
    pal = {"robe": ROBE, "trim": TRIM, "glowp": GLOWP, "mask": ("#f4f0ff", "#ffffff", "#a8a0c8"), "hair": ("#2a2050", "#4a3a80", "#100a24"),
           "halo": TRIM, "wing": WING}

    def det(m, mat, tag, face, rect):
        fx, fy, fw, fh = rect
        if mat in ("glowp",): glow_all(m, rect)
        if mat == "halo":
            glow_all(m, rect)
            for j in range(2, fh - 2):
                for k in range(2, fw - 2): m.clear(fx + k, fy + j)
        if tag == "head" and face == "north":
            eyes(m, rect, (1, 4), 3, "#c090ff")
            m.put(fx + 3, fy + 1, hexc("#c090ff"), glow=True)
        if mat == "wing":
            translucent(m, rect, 210, glow=True)
            for k in range(0, fw, 3):
                for j in range(fh): m.put(fx + k, fy + j, hexc(WING[1]), a=230, glow=True)
        if mat == "robe" and face in ("north", "south"):
            for k in range(fw): m.put(fx + k, fy + fh - 1, hexc("#b08aff"), glow=True)
    m.paint(pal, det)
    m.save()


if __name__ == "__main__":
    musha("utsuro_musha")
    musha("utsuro_taisho", scale_cape=True, seed=411)
    lantern("uki_tourou")
    lantern("oo_tourou", big=True, seed=412)
    beetle("shishou_kui")
    beetle("shishou_joou", queen=True, seed=413)
    guardian()
