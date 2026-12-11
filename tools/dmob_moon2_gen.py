"""月の敵（5-B：洞窟・ジオード）と月うさぎ。 python3 tools/dmob_moon2_gen.py
  glow_bat 光蝙蝠（弱・飛ぶ）    moon_shade 月影（強）
  frost_child 霜の子（弱）       frost_spider 霜の蜘蛛（強）
  crystal_lizard 晶蜥蜴（弱）    crystal_guardian 水晶の番人（中ボス）
  moon_rabbit 月うさぎ（おとなしい）
"""
import math, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from geo_tools import Model, hexc
from dmob_fire_gen import B, L, glow_all
from dmob_moon_gen import eyes, speckle, GLOW_BLUE, STAR

CRYSTAL = ("#c89aff", "#f0e0ff", "#7a4ad0")
ICE = ("#bfe8ff", "#ffffff", "#6aaad8")


def translucent(m, rect, a=170, glow=False):
    fx, fy, fw, fh = rect
    for j in range(fh):
        for k in range(fw):
            c = m.tex[fy + j, fx + k]
            if c[3]: m.put(fx + k, fy + j, c[:3], a=a, glow=glow)


# ====================================================================== 光蝙蝠
def glow_bat():
    m = Model("glow_bat", 64, 64, seed=201)
    m.bone("root", [0, 0, 0])
    m.bone("body", [0, 8, 0], parent="root", cubes=[
        B([-2.5, 5, -2], [5, 6, 4], "fur", "body"), B([-2, 11, -2.5], [4, 4, 4], "fur", "head"),
        B([-2, 15, -1], [1, 2, 1], "fur", "ear"), B([1, 15, -1], [1, 2, 1], "fur", "ear_l"),
        B([-1.5, 5.5, -2.5], [3, 3, 1], "glow", "belly")])
    WING = [B([-10.5, 8, -0.5], [8, 6, 1], "wing", "wing"), B([-14, 9, -0.5], [4, 4, 1], "wing", "wingtip")]
    m.bone("right_wing", [-2.5, 11, 0], parent="body", cubes=WING)
    m.bone("left_wing", [2.5, 11, 0], parent="body", cubes=L(WING))
    pal = {"fur": ("#3a3a5a", "#5a5a80", "#1e1e34"), "wing": ("#2a2a46", "#4a4a70", "#14142a"), "glow": STAR}

    def det(m, mat, tag, face, rect):
        if mat == "glow": glow_all(m, rect)
        if mat == "wing" and face in ("north", "south"): speckle(m, rect, "#fff4a0", max(1, rect[2] * rect[3] // 10), glow=True)
        if tag == "head" and face == "north": eyes(m, rect, (0, 3), 1, "#fff0a0")
    m.paint(pal, det)
    m.save()


# ====================================================================== 月影
def moon_shade():
    m = Model("moon_shade", 128, 64, seed=202)
    m.bone("root", [0, 0, 0])
    m.bone("body", [0, 6, 0], parent="root", cubes=[
        B([-4, 12, -2.5], [8, 12, 5], "shade", "torso"), B([-3, 6, -2], [6, 6, 4], "shade", "skirt"),
        B([-2, 2, -1.5], [4, 4, 3], "shade", "tail")])
    m.bone("head", [0, 24, 0], parent="body", cubes=[
        B([-4, 24, -4], [8, 8, 8], "shade", "head"), B([-5, 29, -5], [10, 4, 10], "hood", "hood"),
        B([-4.5, 32, -4.5], [9, 1, 9], "hood", "hood_top")])
    ARM = [B([-8, 10, -2], [4, 13, 4], "shade", "arm"), B([-8.5, 7, -3], [5, 3, 5], "hood", "claw")]
    m.bone("right_arm", [-6, 22, 0], parent="body", cubes=ARM)
    m.bone("left_arm", [6, 22, 0], parent="body", cubes=L(ARM))
    pal = {"shade": ("#1a1830", "#3a3666", "#0a0814"), "hood": ("#2a2650", "#4a4686", "#120f24"), "glow": GLOW_BLUE}

    def det(m, mat, tag, face, rect):
        translucent(m, rect, 190)
        if tag == "head" and face == "north":
            eyes(m, rect, (1, 5), 4, "#bfe8ff", 2)
            fx, fy, fw, fh = rect
            for k in (3, 4): m.put(fx + k, fy + 1, hexc("#ffe27a"), glow=True)   # 額の三日月
        if mat == "shade" and face != "down": speckle(m, rect, "#8a9aff", rect[2] * rect[3] // 25, glow=True)
    m.paint(pal, det)
    m.save()


# ====================================================================== 霜の子
def frost_child():
    m = Model("frost_child", 64, 64, seed=203)
    m.bone("root", [0, 0, 0])
    LEG = [B([-2.5, 0, -1.5], [2, 5, 3], "snow", "leg")]
    m.bone("right_leg", [-1.5, 5, 0], parent="root", cubes=LEG)
    m.bone("left_leg", [1.5, 5, 0], parent="root", cubes=L(LEG))
    m.bone("body", [0, 5, 0], parent="root", cubes=[
        B([-3, 5, -2], [6, 6, 4], "coat", "body"), B([-3.5, 5, -2.5], [7, 2, 5], "snow", "hem")])
    m.bone("head", [0, 11, 0], parent="body", cubes=[
        B([-3.5, 11, -3.5], [7, 7, 7], "snow", "head"),
        B([-4, 15, -4], [8, 2, 8], "coat", "hat"), B([-1, 17, -1], [2, 3, 2], "ice", "hat_tip"),
        B([-2.5, 18, -0.5], [1, 3, 1], "ice", "horn", [0, 0, 20]), B([1.5, 18, -0.5], [1, 3, 1], "ice", "horn_l", [0, 0, -20])])
    ARM = [B([-5, 6, -1], [2, 5, 2], "coat", "arm")]
    m.bone("right_arm", [-3, 11, 0], parent="body", cubes=ARM)
    m.bone("left_arm", [3, 11, 0], parent="body", cubes=L(ARM))
    m.bone("snowball", [-4, 6, -1], parent="right_arm", cubes=[B([-5, 4, -2], [2, 2, 2], "ice", "ball")])
    pal = {"snow": ("#f0f8ff", "#ffffff", "#a8c8e0"), "coat": ("#5a8ad8", "#8ab4f4", "#2a4a90"), "ice": ICE}

    def det(m, mat, tag, face, rect):
        if mat == "ice": glow_all(m, rect)
        if tag == "head" and face == "north":
            eyes(m, rect, (1, 5), 3, "#3a7ad8")
            fx, fy, fw, fh = rect
            m.put(fx + 1, fy + 4, hexc("#ffb0c8")); m.put(fx + 5, fy + 4, hexc("#ffb0c8"))
    m.paint(pal, det)
    m.save()


# ====================================================================== 霜の蜘蛛
def frost_spider():
    m = Model("frost_spider", 128, 64, seed=204)
    m.bone("root", [0, 0, 0])
    m.bone("body", [0, 6, 0], parent="root", cubes=[
        B([-4, 4, -4], [8, 5, 7], "shell", "thorax"), B([-5, 4, 3], [10, 8, 11], "shell", "abdomen"),
        B([-1, 12, 5], [2, 3, 2], "ice", "spike1", [-15, 0, 0]), B([-3, 11, 9], [2, 3, 2], "ice", "spike2", [-10, 0, -15]),
        B([1, 11, 9], [2, 3, 2], "ice", "spike3", [-10, 0, 15])])
    m.bone("head", [0, 7, -4], parent="body", cubes=[B([-3, 4, -9], [6, 5, 5], "shell", "head"),
                                                    B([-2.5, 3, -10], [2, 2, 2], "ice", "fang"), B([0.5, 3, -10], [2, 2, 2], "ice", "fang_l")])
    for side, sx in (("right", -1), ("left", 1)):
        for i, z in enumerate((-3, -0.5, 2)):
            if sx < 0:
                cubes = [B([-10, 7, z - 0.5], [6, 1, 1], "leg", f"leg{i}"), B([-11, 0, z - 0.5], [1, 8, 1], "leg", f"foot{i}")]
            else:
                cubes = [B([4, 7, z - 0.5], [6, 1, 1], "leg", f"leg{i}"), B([10, 0, z - 0.5], [1, 8, 1], "leg", f"foot{i}")]
            m.bone(f"{side}_leg{i}", [sx * 4, 7, z], parent="root", cubes=cubes)
    pal = {"shell": ("#dceaf6", "#ffffff", "#7a9ab8"), "leg": ("#9ab8d4", "#cfe4f6", "#5a7a98"), "ice": ICE}

    def det(m, mat, tag, face, rect):
        if mat == "ice": glow_all(m, rect)
        if mat == "shell" and face == "up": speckle(m, rect, "#9ad8ff", rect[2] * rect[3] // 8, glow=True)
        if tag == "head" and face == "north":
            eyes(m, rect, (1, 4), 1, "#4ad0ff"); eyes(m, rect, (2, 3), 2, "#4ad0ff")
    m.paint(pal, det)
    m.save()


# ====================================================================== 晶蜥蜴
def crystal_lizard():
    m = Model("crystal_lizard", 64, 64, seed=205)
    m.bone("root", [0, 0, 0])
    m.bone("body", [0, 3, 0], parent="root", cubes=[
        B([-2.5, 2, -5], [5, 3, 10], "scale", "body"),
        B([-1, 5, -3], [2, 2, 2], "crystal", "c1", [10, 0, 10]), B([-1, 5, 0], [2, 3, 2], "crystal", "c2", [-5, 0, -10]),
        B([-1, 5, 3], [2, 2, 2], "crystal", "c3", [10, 0, 0])])
    m.bone("head", [0, 4, -5], parent="body", cubes=[B([-2, 2.5, -9], [4, 3, 4], "scale", "head")])
    m.bone("tail", [0, 3.5, 5], parent="body", cubes=[B([-1, 2.5, 5], [2, 2, 8], "scale", "tail"),
                                                     B([-0.5, 4.5, 9], [1, 2, 2], "crystal", "tail_c")])
    LEG = [B([-4.5, 0, -0.5], [2, 3, 2], "scale", "leg")]
    for nm, z in (("front", -3.5), ("back", 3)):
        m.bone(f"{nm}_right_leg", [-2.5, 3, z], parent="root", cubes=[B([-4.5, 0, z - 1], [2, 3, 2], "scale", "leg")])
        m.bone(f"{nm}_left_leg", [2.5, 3, z], parent="root", cubes=L([B([-4.5, 0, z - 1], [2, 3, 2], "scale", "leg")]))
    pal = {"scale": ("#4a3a6a", "#6a5a92", "#2a1e40"), "crystal": CRYSTAL}

    def det(m, mat, tag, face, rect):
        if mat == "crystal": glow_all(m, rect)
        if mat == "scale" and face != "down": speckle(m, rect, "#8a6ad0", rect[2] * rect[3] // 7)
        if tag == "head" and face == "north": eyes(m, rect, (0, 3), 0, "#e8c8ff")
    m.paint(pal, det)
    m.save()


# ====================================================================== 水晶の番人
def crystal_guardian():
    m = Model("crystal_guardian", 128, 128, seed=206)
    m.bone("root", [0, 0, 0])
    LEG = [B([-5, 0, -3], [5, 12, 6], "stone", "leg"), B([-5.5, 0, -3.5], [6, 3, 7], "crystal", "foot")]
    m.bone("right_leg", [-2.5, 12, 0], parent="root", cubes=LEG)
    m.bone("left_leg", [2.5, 12, 0], parent="root", cubes=L(LEG))
    m.bone("body", [0, 12, 0], parent="root", cubes=[
        B([-7, 12, -4], [14, 14, 8], "stone", "torso"), B([-2.5, 16, -5], [5, 6, 1], "core", "core"),
        B([-8, 24, -5], [16, 3, 10], "crystal", "collar"),
        B([-7, 27, -1], [3, 6, 3], "crystal", "spire1", [0, 0, 15]), B([4, 27, -1], [3, 7, 3], "crystal", "spire2", [0, 0, -15]),
        B([-1.5, 27, 1], [3, 5, 3], "crystal", "spire3", [-15, 0, 0])])
    m.bone("head", [0, 26, -1], parent="body", cubes=[B([-3.5, 26, -6], [7, 6, 6], "stone", "head"),
                                                    B([-1, 32, -4], [2, 3, 2], "crystal", "crown")])
    ARM = [B([-12, 11, -3], [5, 15, 6], "stone", "arm"), B([-13, 6, -4], [7, 6, 8], "crystal", "fist")]
    m.bone("right_arm", [-9, 25, 0], parent="body", cubes=ARM)
    m.bone("left_arm", [9, 25, 0], parent="body", cubes=L(ARM) + [B([9, 10, -9], [2, 16, 12], "crystal", "shield")])
    pal = {"stone": ("#d8d4e8", "#f4f0ff", "#8a84a8"), "crystal": CRYSTAL, "core": GLOW_BLUE}

    def det(m, mat, tag, face, rect):
        if mat in ("crystal", "core"): glow_all(m, rect)
        if mat == "stone" and face != "down": speckle(m, rect, "#b8a8e8", rect[2] * rect[3] // 20, glow=True)
        if tag == "head" and face == "north":
            fx, fy, fw, fh = rect
            for k in range(1, fw - 1): m.put(fx + k, fy + 2, hexc("#3a2a5a"))
            eyes(m, rect, (2, 4), 2, "#d8b8ff")
    m.paint(pal, det)
    m.save()


# ====================================================================== 月うさぎ
def moon_rabbit():
    m = Model("moon_rabbit", 64, 64, seed=207)
    m.bone("root", [0, 0, 0])
    m.bone("body", [0, 4, 0], parent="root", cubes=[
        B([-2.5, 1, -2], [5, 5, 6], "fur", "body"), B([-1, 2, 4], [2, 2, 2], "fur", "tail")])
    m.bone("head", [0, 6, -2], parent="body", cubes=[
        B([-2, 4.5, -5], [4, 4, 4], "fur", "head"),
        B([-2, 8.5, -3], [1, 5, 1], "fur", "ear"), B([1, 8.5, -3], [1, 5, 1], "fur", "ear_l")])
    LEG_F = [B([-2, 0, -2], [1, 2, 1], "fur", "leg")]
    LEG_B = [B([-2.5, 0, 1], [2, 2, 3], "fur", "leg")]
    m.bone("front_right_leg", [-1.5, 2, -1.5], parent="root", cubes=LEG_F)
    m.bone("front_left_leg", [1.5, 2, -1.5], parent="root", cubes=L(LEG_F))
    m.bone("back_right_leg", [-1.5, 2, 2.5], parent="root", cubes=LEG_B)
    m.bone("back_left_leg", [1.5, 2, 2.5], parent="root", cubes=L(LEG_B))
    m.bone("mallet", [-2.5, 5, -1], parent="body", rotation=[-30, 0, 0], cubes=[
        B([-3, 3, -1.5], [1, 6, 1], "wood", "handle"), B([-4, 9, -3], [3, 2, 4], "wood", "head")])
    pal = {"fur": ("#f8f6ff", "#ffffff", "#c8c4dc"), "wood": ("#b08a5a", "#d0aa7a", "#7a5a3a")}

    def det(m, mat, tag, face, rect):
        fx, fy, fw, fh = rect
        if tag == "head" and face == "north":
            m.put(fx + 0, fy + 1, hexc("#e04a6a"), glow=True); m.put(fx + 3, fy + 1, hexc("#e04a6a"), glow=True)
            m.put(fx + 1, fy + 2, hexc("#ffb0c8")); m.put(fx + 2, fy + 2, hexc("#ffb0c8"))
        if tag in ("ear", "ear_l") and face == "north":
            for j in range(1, fh - 1): m.put(fx, fy + j, hexc("#ffc8d8"))
    m.paint(pal, det)
    m.save()


if __name__ == "__main__":
    for f in (glow_bat, moon_shade, frost_child, frost_spider, crystal_lizard, crystal_guardian, moon_rabbit):
        f()
