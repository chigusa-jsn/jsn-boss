"""月の敵（5-B）と月うさぎのアニメ。 python3 tools/dmob_moon2_anims.py"""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from dmob_fire_anims import keys, merge, walk, collapse, shrink, Z, OUT
from dmob_ice_anims import quad_walk

ALL = {}


def anim(model, name, length, bones, loop=False):
    ALL.setdefault(model, {})[f"animation.{model}.{name}"] = {
        "loop": "hold_on_last_frame" if name == "death" else loop, "animation_length": length, "bones": bones}


# ------------------------------------------------------------------ 光蝙蝠
M = "glow_bat"
FLAP = {"right_wing": {"rotation": keys((0, [0, 30, 0]), (0.12, [0, -35, 0]), (0.24, [0, 30, 0]))},
        "left_wing": {"rotation": keys((0, [0, -30, 0]), (0.12, [0, 35, 0]), (0.24, [0, -30, 0]))}}
anim(M, "idle", 0.48, merge(FLAP, {"body": {"position": keys((0, Z), (0.24, [0, 0.6, 0]), (0.48, Z))}}), loop=True)
anim(M, "attack_bite", 0.8, merge(FLAP, {"body": {"rotation": keys((0, Z), (0.3, [-30, 0, 0]), (0.4, [35, 0, 0]), (0.8, Z))}}))
anim(M, "attack_flash", 1.0, merge(FLAP, {"body": {"scale": keys((0, [1, 1, 1]), (0.45, [1.5, 1.5, 1.5]), (0.55, [0.9, 0.9, 0.9]), (1.0, [1, 1, 1]))}}))
anim(M, "death", 1.0, merge(shrink("root", 1.0), {"root": {"position": keys((0, Z), (1.0, [0, -6, 0]))}}))

# ------------------------------------------------------------------ 月影
M = "moon_shade"
FLOAT = {"body": {"position": keys((0, [0, 1, 0]), (1.0, [0, 2, 0]), (2.0, [0, 1, 0]))},
         "right_arm": {"rotation": keys((0, [-10, 0, -8]), (1, [-14, 0, -12]), (2, [-10, 0, -8]))},
         "left_arm": {"rotation": keys((0, [-10, 0, 8]), (1, [-14, 0, 12]), (2, [-10, 0, 8]))}}
anim(M, "idle", 2.0, FLOAT, loop=True)
anim(M, "walk", 2.0, merge(FLOAT, {"body": {"rotation": keys((0, [12, 0, 0]), (2, [12, 0, 0]))}}), loop=True)
anim(M, "attack_claw", 1.0, {
    "right_arm": {"rotation": keys((0, Z), (0.35, [-150, 20, -20]), (0.5, [-30, -20, 10]), (1.0, Z))},
    "left_arm": {"rotation": keys((0, Z), (0.5, [-150, -20, 20]), (0.65, [-30, 20, -10]), (1.0, Z))}})
anim(M, "attack_blink", 1.0, {"root": {"scale": keys((0, [1, 1, 1]), (0.4, [0.05, 1.4, 0.05]), (0.55, [0.05, 1.4, 0.05]), (1.0, [1, 1, 1]))}})
anim(M, "attack_orb", 1.2, merge(FLOAT, {
    "right_arm": {"rotation": keys((0, Z), (0.5, [-100, 0, 0]), (0.8, [-100, 0, 0]), (1.2, Z))},
    "left_arm": {"rotation": keys((0, Z), (0.5, [-100, 0, 0]), (0.8, [-100, 0, 0]), (1.2, Z))}}))
anim(M, "death", 1.5, merge(shrink("root", 1.5), {"body": {"position": keys((0, Z), (1.5, [0, 6, 0]))}}))

# ------------------------------------------------------------------ 霜の子
M = "frost_child"
anim(M, "idle", 1.6, {"head": {"rotation": keys((0, [0, 0, -4]), (0.8, [0, 0, 4]), (1.6, [0, 0, -4]))},
                      "snowball": {"scale": keys((0, [0.01] * 3), (1.6, [0.01] * 3))}}, loop=True)
anim(M, "walk", 0.6, merge(walk(0.6, leg=30, arm=25, bob=0.8), {"snowball": {"scale": keys((0, [0.01] * 3), (0.6, [0.01] * 3))}}), loop=True)
anim(M, "attack_throw", 0.9, {
    "right_arm": {"rotation": keys((0, Z), (0.35, [-160, 0, 0]), (0.45, [-40, 0, 0]), (0.9, Z))},
    "snowball": {"scale": keys((0, [1, 1, 1]), (0.4, [1, 1, 1]), (0.45, [0.01] * 3), (0.9, [0.01] * 3))}})
anim(M, "attack_touch", 0.8, {
    "right_arm": {"rotation": keys((0, Z), (0.3, [-90, 0, 0]), (0.8, Z))},
    "left_arm": {"rotation": keys((0, Z), (0.3, [-90, 0, 0]), (0.8, Z))},
    "snowball": {"scale": keys((0, [0.01] * 3), (0.8, [0.01] * 3))}})
anim(M, "death", 1.0, merge(shrink("root", 1.0), {"snowball": {"scale": keys((0, [0.01] * 3), (1.0, [0.01] * 3))}}))

# ------------------------------------------------------------------ 霜の蜘蛛
M = "frost_spider"
def legs(length, amp=14):
    out, h = {}, length / 2
    for i in range(3):
        for side, s in (("right", 1), ("left", -1)):
            ph = 1 if (i % 2 == 0) == (side == "right") else -1
            out[f"{side}_leg{i}"] = {"rotation": keys((0, [0, ph * amp, 0]), (h, [0, -ph * amp, 0]), (length, [0, ph * amp, 0]))}
    return out
anim(M, "idle", 2.0, {"body": {"scale": keys((0, [1, 1, 1]), (1, [1, 1.03, 1]), (2, [1, 1, 1]))}}, loop=True)
anim(M, "walk", 0.5, merge(legs(0.5), {"body": {"position": keys((0, Z), (0.25, [0, 0.5, 0]), (0.5, Z))}}), loop=True)
anim(M, "attack_bite", 0.8, {"head": {"rotation": keys((0, Z), (0.3, [-25, 0, 0]), (0.4, [20, 0, 0]), (0.8, Z))},
                             "body": {"position": keys((0, Z), (0.3, [0, 0, 1.5]), (0.4, [0, 0, -2.5]), (0.8, Z))}})
anim(M, "attack_web", 1.2, {"body": {"rotation": keys((0, Z), (0.5, [20, 0, 0]), (0.6, [-10, 0, 0]), (1.2, Z))}})
anim(M, "attack_leap", 1.2, merge(legs(1.2, 25), {"body": {"rotation": keys((0, Z), (0.3, [10, 0, 0]), (0.5, [-15, 0, 0]), (1.2, Z))}}))
anim(M, "death", 1.2, {"root": {"rotation": keys((0, Z), (0.6, [0, 0, 180])), "position": keys((0, Z), (0.6, [0, 8, 0]))}})

# ------------------------------------------------------------------ 晶蜥蜴
M = "crystal_lizard"
LIZ = {"front_right_leg": {"rotation": keys((0, [-30, 0, 0]), (0.2, [30, 0, 0]), (0.4, [-30, 0, 0]))},
       "back_left_leg": {"rotation": keys((0, [-30, 0, 0]), (0.2, [30, 0, 0]), (0.4, [-30, 0, 0]))},
       "front_left_leg": {"rotation": keys((0, [30, 0, 0]), (0.2, [-30, 0, 0]), (0.4, [30, 0, 0]))},
       "back_right_leg": {"rotation": keys((0, [30, 0, 0]), (0.2, [-30, 0, 0]), (0.4, [30, 0, 0]))},
       "body": {"rotation": keys((0, [0, 8, 0]), (0.2, [0, -8, 0]), (0.4, [0, 8, 0]))},
       "tail": {"rotation": keys((0, [0, -15, 0]), (0.2, [0, 15, 0]), (0.4, [0, -15, 0]))}}
anim(M, "idle", 2.0, {"tail": {"rotation": keys((0, [0, -8, 0]), (1, [0, 8, 0]), (2, [0, -8, 0]))},
                      "head": {"rotation": keys((0, Z), (1, [-8, 0, 0]), (2, Z))}}, loop=True)
anim(M, "walk", 0.4, LIZ, loop=True)
anim(M, "attack_bite", 0.6, {"head": {"rotation": keys((0, Z), (0.2, [-25, 0, 0]), (0.3, [15, 0, 0]), (0.6, Z))}})
anim(M, "attack_spit", 1.0, {"head": {"rotation": keys((0, Z), (0.4, [-35, 0, 0]), (0.5, [10, 0, 0]), (1.0, Z))},
                             "body": {"position": keys((0, Z), (0.4, [0, 0, 1]), (0.5, [0, 0, -1]), (1.0, Z))}})
anim(M, "death", 1.0, {"root": {"rotation": keys((0, Z), (0.6, [0, 0, 180])), "position": keys((0, Z), (0.6, [0, 4, 0]))}})

# ------------------------------------------------------------------ 水晶の番人
M = "crystal_guardian"
anim(M, "idle", 3.0, {"body": {"rotation": keys((0, Z), (1.5, [2, 0, 0]), (3, Z))},
                      "head": {"rotation": keys((0, Z), (1.5, [0, 6, 0]), (3, Z))}}, loop=True)
anim(M, "walk", 1.6, walk(1.6, leg=18, arm=8, bob=1.0), loop=True)
anim(M, "attack_punch", 1.2, {
    "right_arm": {"rotation": keys((0, Z), (0.45, [-100, 20, 0]), (0.6, [-80, -10, 0]), (1.2, Z))},
    "body": {"rotation": keys((0, Z), (0.45, [0, 25, 0]), (0.6, [5, -20, 0]), (1.2, Z))}})
anim(M, "attack_spikes", 1.6, {
    "right_arm": {"rotation": keys((0, Z), (0.6, [-170, 0, 0]), (0.75, [-20, 0, 0]), (1.6, Z))},
    "body": {"rotation": keys((0, Z), (0.6, [-10, 0, 0]), (0.75, [18, 0, 0]), (1.6, Z))}})
anim(M, "attack_guard", 3.0, {
    "left_arm": {"rotation": keys((0, Z), (0.3, [-80, -30, 0]), (2.7, [-80, -30, 0]), (3.0, Z))},
    "body": {"rotation": keys((0, Z), (0.3, [8, -15, 0]), (2.7, [8, -15, 0]), (3.0, Z))}})
anim(M, "attack_burst", 1.8, {
    "right_arm": {"rotation": keys((0, Z), (0.7, [-20, 0, -80]), (1.4, [-20, 0, -80]), (1.8, Z))},
    "left_arm": {"rotation": keys((0, Z), (0.7, [-20, 0, 80]), (1.4, [-20, 0, 80]), (1.8, Z))},
    "body": {"scale": keys((0, [1, 1, 1]), (0.7, [1.06, 1.06, 1.06]), (0.8, [0.97, 0.97, 0.97]), (1.8, [1, 1, 1]))}})
anim(M, "death", 2.2, merge(collapse(1.6, -10, 80), shrink("root", 2.2)))

# ------------------------------------------------------------------ 月うさぎ
M = "moon_rabbit"
anim(M, "idle", 2.0, {"head": {"rotation": keys((0, Z), (0.6, [-6, 0, 0]), (0.8, [0, 0, 0]), (2, Z))},
                      "body": {"scale": keys((0, [1, 1, 1]), (1, [1, 1.03, 1]), (2, [1, 1, 1]))}}, loop=True)
anim(M, "walk", 0.5, {"root": {"position": keys((0, Z), (0.15, [0, 2, 0]), (0.3, Z), (0.5, Z))},
                      "back_right_leg": {"rotation": keys((0, Z), (0.1, [40, 0, 0]), (0.3, Z))},
                      "back_left_leg": {"rotation": keys((0, Z), (0.1, [40, 0, 0]), (0.3, Z))},
                      "front_right_leg": {"rotation": keys((0, Z), (0.15, [-40, 0, 0]), (0.3, Z))},
                      "front_left_leg": {"rotation": keys((0, Z), (0.15, [-40, 0, 0]), (0.3, Z))}}, loop=True)
anim(M, "pound", 2.0, {
    "mallet": {"rotation": keys((0, [-30, 0, 0]), (0.25, [-150, 0, 0]), (0.4, [-20, 0, 0]), (0.75, [-150, 0, 0]), (0.9, [-20, 0, 0]),
                                (1.25, [-150, 0, 0]), (1.4, [-20, 0, 0]), (2.0, [-30, 0, 0]))},
    "body": {"rotation": keys((0, Z), (0.25, [-10, 0, 0]), (0.4, [10, 0, 0]), (0.75, [-10, 0, 0]), (0.9, [10, 0, 0]),
                              (1.25, [-10, 0, 0]), (1.4, [10, 0, 0]), (2.0, Z))}})
anim(M, "death", 1.0, {"root": {"rotation": keys((0, Z), (0.5, [0, 0, 90]))}})

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for model, anims in ALL.items():
        with open(f"{OUT}/{model}.animation.json", "w") as f:
            json.dump({"format_version": "1.8.0", "animations": anims}, f, indent=1)
        print(model, len(anims))
