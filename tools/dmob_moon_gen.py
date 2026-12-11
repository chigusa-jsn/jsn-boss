"""月の敵（5-A：地上・クレーター・流星群の8体）。 python3 tools/dmob_moon_gen.py
  regolith_worm レゴリスワーム（弱）   moon_wolf 月狼（強）
  star_jelly    星海月（弱・飛ぶ）     shadow_ray 影鱏（強・飛ぶ）
  meteor_beetle 隕石虫（弱）           meteor_golem 隕石ゴーレム（中ボス）
  stardust      星くず（弱・飛ぶ）     comet_knight 彗星の騎士（強）
"""
import math, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from geo_tools import Model, hexc
from dmob_fire_gen import B, L, glow_all

GLOW_BLUE = ("#9ad8ff", "#e8f8ff", "#5aa0e0")
STAR = ("#ffe27a", "#fff8d0", "#d0a030")
EMBER = ("#ff9a3a", "#ffe08a", "#c0501a")


def eyes(m, rect, xs, y, color, w=1):
    fx, fy, fw, fh = rect
    for x in xs:
        for d in range(w):
            if 0 <= x + d < fw and 0 <= y < fh:
                m.put(fx + x + d, fy + y, hexc(color), glow=True)


def speckle(m, rect, color, n, glow=False):
    fx, fy, fw, fh = rect
    for _ in range(n):
        m.put(fx + m.rng.randrange(fw), fy + m.rng.randrange(fh), hexc(color), glow=glow)


def cracks(m, rect, color, n=3):
    """光るひび（溶けた芯が見える）"""
    fx, fy, fw, fh = rect
    for _ in range(n):
        x, y = m.rng.randrange(fw), m.rng.randrange(fh)
        for _ in range(m.rng.randint(2, 5)):
            if 0 <= x < fw and 0 <= y < fh: m.put(fx + x, fy + y, hexc(color), glow=True)
            x += m.rng.choice((-1, 0, 1)); y += m.rng.choice((0, 1))


# ====================================================================== レゴリスワーム
def regolith_worm():
    m = Model("regolith_worm", 64, 64, seed=101)
    m.bone("root", [0, 0, 0])
    m.bone("body", [0, 3, 4], parent="root", cubes=[
        B([-2, 0, 8], [4, 4, 5], "shell", "seg4"), B([-2.5, 0, 4], [5, 5, 5], "shell", "seg3"),
        B([-2.5, 4, 5], [5, 1, 3], "ring", "ring3")])
    m.bone("neck", [0, 4, 3], parent="body", cubes=[
        B([-3, 0, -1], [6, 6, 5], "shell", "seg2"), B([-3, 5, 0], [6, 1, 3], "ring", "ring2")])
    m.bone("head", [0, 5, -1], parent="neck", cubes=[
        B([-3.5, 1, -7], [7, 7, 6], "shell", "head"),
        B([-3, 0, -9], [2, 2, 3], "fang", "mandible", [0, 20, 0]), B([1, 0, -9], [2, 2, 3], "fang", "mandible_l", [0, -20, 0]),
        B([-2, 3, -8], [4, 3, 1], "mouth", "mouth")])
    pal = {"shell": ("#a8a8a2", "#d0d0ca", "#6a6a66"), "ring": ("#7a7a74", "#9a9a94", "#4a4a46"),
           "fang": ("#e8e4d8", "#ffffff", "#a8a49a"), "mouth": ("#2a1a24", "#4a2a3a", "#140a10")}

    def det(m, mat, tag, face, rect):
        if mat == "shell" and face != "down": speckle(m, rect, "#8a8a84", rect[2] * rect[3] // 5)
        if tag == "head" and face == "north":
            eyes(m, rect, (1, 5), 1, "#7ac8ff")
    m.paint(pal, det)
    m.save()


# ====================================================================== 月狼
def moon_wolf():
    m = Model("moon_wolf", 128, 64, seed=102)
    m.bone("root", [0, 0, 0])
    m.bone("body", [0, 13, 0], parent="root", cubes=[
        B([-4, 9, -7], [8, 8, 16], "fur", "torso"),
        B([-5, 10, -10], [10, 9, 5], "fur_light", "mane"),
        B([-1, 16, -6], [2, 1, 13], "fur_dark", "stripe")])
    m.bone("head", [0, 15, -10], parent="body", cubes=[
        B([-3.5, 12, -16], [7, 7, 6], "fur", "head"),
        B([-1.5, 12, -19], [3, 3, 3], "fur_light", "snout"),
        B([-0.5, 14, -20], [1, 1, 1], "nose", "nose"),
        B([-3.5, 19, -13], [2, 3, 1], "fur", "ear"), B([1.5, 19, -13], [2, 3, 1], "fur", "ear_l")])
    LEG_F = [B([-4.5, 0, -6], [3, 10, 3], "fur", "leg")]
    LEG_B = [B([-4.5, 0, 5], [3, 10, 3], "fur", "leg")]
    m.bone("front_right_leg", [-3, 10, -4.5], parent="root", cubes=LEG_F)
    m.bone("front_left_leg", [3, 10, -4.5], parent="root", cubes=L(LEG_F))
    m.bone("back_right_leg", [-3, 10, 6.5], parent="root", cubes=LEG_B)
    m.bone("back_left_leg", [3, 10, 6.5], parent="root", cubes=L(LEG_B))
    m.bone("tail", [0, 16, 8], parent="body", rotation=[-40, 0, 0], cubes=[B([-1.5, 14, 8], [3, 3, 9], "fur_light", "tail")])
    pal = {"fur": ("#b8c2ce", "#e0e8f2", "#6a7480"), "fur_light": ("#e4ecf4", "#ffffff", "#9aa6b4"),
           "fur_dark": ("#6a7484", "#8a94a4", "#3a4250"), "nose": ("#1a1a24", "#2a2a34", "#0a0a10"), "moon": STAR}

    def det(m, mat, tag, face, rect):
        if mat == "moon": glow_all(m, rect)
        if mat in ("fur", "fur_light") and face != "down": speckle(m, rect, "#9aa4b0", rect[2] * rect[3] // 6)
        if tag == "head" and face == "north":
            eyes(m, rect, (1, 5), 2, "#7ad8ff")
            fx, fy, fw, fh = rect
            for k in (2, 3, 4): m.put(fx + k, fy + 0, hexc("#ffe27a"), glow=True)   # 額の三日月
            m.put(fx + 2, fy + 1, hexc("#ffe27a"), glow=True)
        if tag == "snout" and face == "north":
            fx, fy, fw, fh = rect
            m.put(fx, fy + fh - 1, hexc("#ffffff")); m.put(fx + fw - 1, fy + fh - 1, hexc("#ffffff"))
    m.paint(pal, det)
    m.save()


# ====================================================================== 星海月
def star_jelly():
    m = Model("star_jelly", 64, 64, seed=103)
    m.bone("root", [0, 0, 0])
    m.bone("bell", [0, 10, 0], parent="root", cubes=[
        B([-5, 9, -5], [10, 5, 10], "bell", "bell"), B([-4, 14, -4], [8, 2, 8], "bell", "top"),
        B([-2, 11, -2], [4, 4, 4], "core", "core")])
    tents = []
    for i, (x, z) in enumerate(((-3, -3), (2, -3), (-3, 2), (2, 2), (-0.5, -0.5))):
        tents.append((f"tentacle{i}", [x + 0.5, 9, z + 0.5], [B([x, 1 + (i % 2) * 2, z], [1, 8 - (i % 2) * 2, 1], "tent", f"t{i}")]))
    for name, piv, cubes in tents: m.bone(name, piv, parent="bell", cubes=cubes)
    pal = {"bell": ("#6a8cff", "#b8ccff", "#3a50c0"), "core": STAR, "tent": ("#8aa8ff", "#c8d8ff", "#4a62d0")}

    def det(m, mat, tag, face, rect):
        fx, fy, fw, fh = rect
        if mat == "core": glow_all(m, rect)
        if mat in ("bell", "tent"):
            for j in range(fh):
                for k in range(fw):
                    c = m.tex[fy + j, fx + k]
                    m.put(fx + k, fy + j, c[:3], a=170, glow=True)
            if mat == "bell": speckle(m, rect, "#ffffff", max(1, fw * fh // 10), glow=True)
    m.paint(pal, det)
    m.save()


# ====================================================================== 影鱏
def shadow_ray():
    m = Model("shadow_ray", 128, 64, seed=104)
    m.bone("root", [0, 0, 0])
    m.bone("body", [0, 3, 0], parent="root", cubes=[
        B([-5, 2, -9], [10, 3, 15], "skin", "body"),
        B([-4, 2, -12], [2, 2, 3], "skin_dark", "fin", [0, 15, 0]), B([2, 2, -12], [2, 2, 3], "skin_dark", "fin_l", [0, -15, 0])])
    WING = [B([-15, 3, -7], [10, 1, 11], "skin", "wing"), B([-21, 3, -5], [6, 1, 6], "skin", "wingtip")]
    m.bone("right_wing", [-5, 3.5, -1], parent="body", cubes=WING)
    m.bone("left_wing", [5, 3.5, -1], parent="body", cubes=L(WING))
    m.bone("tail", [0, 3.5, 6], parent="body", cubes=[B([-0.5, 3, 6], [1, 1, 16], "skin_dark", "tail"),
                                                     B([-1, 2.5, 20], [2, 2, 2], "glow", "tail_tip")])
    pal = {"skin": ("#1e2238", "#3a4266", "#0c0e1a"), "skin_dark": ("#141628", "#262a44", "#08080e"), "glow": GLOW_BLUE}

    def det(m, mat, tag, face, rect):
        if mat == "glow": glow_all(m, rect)
        if mat == "skin" and face == "up": speckle(m, rect, "#cfe4ff", max(2, rect[2] * rect[3] // 9), glow=True)
        if tag == "body" and face == "north": eyes(m, rect, (1, 7), 1, "#7ad8ff")
    m.paint(pal, det)
    m.save()


# ====================================================================== 隕石虫
def meteor_beetle():
    m = Model("meteor_beetle", 64, 64, seed=105)
    m.bone("root", [0, 0, 0])
    m.bone("body", [0, 4, 0], parent="root", cubes=[
        B([-5, 2, -5], [10, 7, 11], "rock", "shell"), B([-4, 8, -4], [8, 2, 8], "rock", "shell_top"),
        B([-3, 2, -8], [6, 4, 3], "rock_dark", "head"), B([-0.5, 5, -10], [1, 3, 2], "ember", "horn", [-30, 0, 0])])
    LEG = [B([-7, 0, -4], [2, 3, 1], "rock_dark", "leg1"), B([-7, 0, 0], [2, 3, 1], "rock_dark", "leg2"),
           B([-7, 0, 4], [2, 3, 1], "rock_dark", "leg3")]
    m.bone("right_legs", [-5, 2, 0], parent="root", cubes=LEG)
    m.bone("left_legs", [5, 2, 0], parent="root", cubes=L(LEG))
    pal = {"rock": ("#4a4044", "#6a5e62", "#2a2226"), "rock_dark": ("#2e2628", "#463c3e", "#181214"), "ember": EMBER}

    def det(m, mat, tag, face, rect):
        if mat == "ember": glow_all(m, rect)
        if mat == "rock" and face != "down":
            cracks(m, rect, "#ff8a2a", 2 if rect[2] * rect[3] > 30 else 1)
            speckle(m, rect, "#c8c8d0", 2)
        if tag == "head" and face == "north": eyes(m, rect, (1, 4), 1, "#ffb040")
    m.paint(pal, det)
    m.save()


# ====================================================================== 隕石ゴーレム
def meteor_golem():
    m = Model("meteor_golem", 128, 128, seed=106)
    m.bone("root", [0, 0, 0])
    LEG = [B([-6, 0, -3], [6, 13, 6], "rock", "leg"), B([-6.5, 0, -4], [7, 3, 7], "rock_dark", "foot")]
    m.bone("right_leg", [-3, 13, 0], parent="root", cubes=LEG)
    m.bone("left_leg", [3, 13, 0], parent="root", cubes=L(LEG))
    m.bone("body", [0, 13, 0], parent="root", cubes=[
        B([-9, 13, -5], [18, 16, 10], "rock", "torso"),
        B([-3, 18, -6], [6, 6, 1], "core", "core"),
        B([-10, 26, -6], [20, 4, 12], "rock_dark", "shoulders"),
        B([-8, 29, -3], [4, 4, 4], "iron", "shard1", [10, 20, 15]), B([4, 30, -1], [3, 5, 3], "iron", "shard2", [-10, -15, -20]),
        B([-1, 30, 1], [3, 4, 3], "core", "shard3", [15, 10, 0])])
    m.bone("head", [0, 29, -2], parent="body", cubes=[B([-4, 29, -7], [8, 7, 7], "rock", "head")])
    ARM = [B([-15, 10, -3], [6, 18, 7], "rock", "arm"), B([-16, 6, -4], [8, 7, 9], "rock_dark", "fist")]
    m.bone("right_arm", [-11, 27, 0], parent="body", cubes=ARM)
    m.bone("left_arm", [11, 27, 0], parent="body", cubes=L(ARM))
    pal = {"rock": ("#3e3436", "#5a4e50", "#221a1c"), "rock_dark": ("#2a2224", "#40363a", "#140e10"),
           "core": EMBER, "iron": ("#9aa0aa", "#d0d6e0", "#5a606a")}

    def det(m, mat, tag, face, rect):
        if mat == "core": glow_all(m, rect)
        if mat in ("rock", "rock_dark") and face != "down":
            cracks(m, rect, "#ff7a1a", max(1, rect[2] * rect[3] // 40))
            speckle(m, rect, "#b8bcc8", rect[2] * rect[3] // 30)
        if tag == "head" and face == "north":
            fx, fy, fw, fh = rect
            for k in range(1, fw - 1): m.put(fx + k, fy + 3, hexc("#140e10"))
            eyes(m, rect, (2, 5), 3, "#ffb040")
    m.paint(pal, det)
    m.save()


# ====================================================================== 星くず
def stardust():
    m = Model("stardust", 64, 64, seed=107)
    m.bone("root", [0, 0, 0])
    pts = []
    for i in range(5):
        a = 90 + i * 72
        x, y = 3.2 * math.cos(math.radians(a)), 3.2 * math.sin(math.radians(a))
        pts.append(B([x - 1, 8 + y - 1, -1], [2, 2, 2], "star", f"point{i}", [0, 0, a - 90], [x, 8 + y, 0]))
    m.bone("body", [0, 8, 0], parent="root", cubes=[B([-2, 6, -2], [4, 4, 4], "core", "core")] + pts)
    m.bone("trail", [0, 8, 2], parent="body", cubes=[B([-1, 7, 2], [2, 2, 5], "trail", "trail1"), B([-0.5, 7.5, 7], [1, 1, 4], "trail", "trail2")])
    pal = {"core": ("#fff4c0", "#ffffff", "#ffd060"), "star": STAR, "trail": ("#c8a8ff", "#f0e0ff", "#8a60e0")}

    def det(m, mat, tag, face, rect):
        glow_all(m, rect)
        if tag == "core" and face == "north": eyes(m, rect, (0, 3), 1, "#6a4ac0")
    m.paint(pal, det)
    m.save()


# ====================================================================== 彗星の騎士
def comet_knight():
    m = Model("comet_knight", 128, 128, seed=108)
    m.bone("root", [0, 0, 0])
    LEG = [B([-4, 0, -2], [4, 12, 4], "armor", "leg"), B([-4, 0, -3], [4, 3, 5], "gold", "boot")]
    m.bone("right_leg", [-2, 12, 0], parent="root", cubes=LEG)
    m.bone("left_leg", [2, 12, 0], parent="root", cubes=L(LEG))
    m.bone("body", [0, 12, 0], parent="root", cubes=[
        B([-4.5, 12, -2.5], [9, 12, 5], "armor", "torso"),
        B([-2, 17, -3], [4, 4, 1], "gem", "chest_star"),
        B([-5, 12, -3], [10, 2, 6], "gold", "belt")])
    m.bone("cape", [0, 23, 2.5], parent="body", rotation=[10, 0, 0], cubes=[B([-4.5, 6, 2.5], [9, 17, 1], "cape", "cape")])
    m.bone("head", [0, 24, 0], parent="body", cubes=[
        B([-4, 24, -4], [8, 8, 8], "armor", "helm"), B([-0.5, 32, -3], [1, 4, 8], "gold", "crest"),
        B([-4.5, 27, -4.5], [9, 1, 9], "gold", "helm_rim")])
    ARM = [B([-8, 12, -2], [4, 12, 4], "armor", "arm"), B([-8.5, 21, -2.5], [5, 4, 5], "gold", "pauldron")]
    m.bone("right_arm", [-6, 23, 0], parent="body", cubes=ARM)
    m.bone("sword", [-6, 12, 0], parent="right_arm", cubes=[
        B([-7, 11, -2], [2, 2, 4], "gold", "grip"), B([-8, 10, -4], [4, 4, 1], "gold", "guard"),
        B([-6.5, 11, -21], [1, 3, 17], "blade", "blade")])
    m.bone("left_arm", [6, 23, 0], parent="body", cubes=L(ARM))
    pal = {"armor": ("#e8ecf4", "#ffffff", "#9aa2b4"), "gold": ("#e0b84a", "#fff0a0", "#9a7420"),
           "gem": GLOW_BLUE, "cape": ("#3a4ab8", "#6a7ae0", "#1e2870"), "blade": ("#bfe4ff", "#ffffff", "#6aa8e8")}

    def det(m, mat, tag, face, rect):
        fx, fy, fw, fh = rect
        if mat in ("gem", "blade"): glow_all(m, rect)
        if mat == "cape" and face in ("north", "south"):
            speckle(m, rect, "#fff4c0", fw * fh // 8, glow=True)    # 星のもよう
        if tag == "helm" and face == "north":
            for k in range(1, fw - 1): m.put(fx + k, fy + 3, hexc("#1a2a5a"))
            eyes(m, rect, (2, 5), 3, "#9ae8ff")
    m.paint(pal, det)
    m.save()


if __name__ == "__main__":
    for f in (regolith_worm, moon_wolf, star_jelly, shadow_ray, meteor_beetle, meteor_golem, stardust, comet_knight):
        f()
