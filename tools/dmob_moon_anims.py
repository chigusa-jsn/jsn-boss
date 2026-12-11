"""月の敵（5-A）のアニメ。 python3 tools/dmob_moon_anims.py"""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from dmob_fire_anims import keys, merge, walk, collapse, shrink, Z, OUT
from dmob_ice_anims import quad_walk

ALL = {}


def anim(model, name, length, bones, loop=False):
    ALL.setdefault(model, {})[f"animation.{model}.{name}"] = {
        "loop": "hold_on_last_frame" if name == "death" else loop, "animation_length": length, "bones": bones}


# ------------------------------------------------------------------ レゴリスワーム
M = "regolith_worm"
anim(M, "idle", 2.0, {"neck": {"rotation": keys((0, Z), (1, [-8, 6, 0]), (2, Z))},
                      "head": {"rotation": keys((0, Z), (1, [-6, -8, 0]), (2, Z))}}, loop=True)
anim(M, "walk", 0.8, {"body": {"rotation": keys((0, [0, 8, 0]), (0.4, [0, -8, 0]), (0.8, [0, 8, 0]))},
                      "neck": {"rotation": keys((0, [0, -10, 0]), (0.4, [0, 10, 0]), (0.8, [0, -10, 0]))},
                      "head": {"rotation": keys((0, [0, 6, 0]), (0.4, [0, -6, 0]), (0.8, [0, 6, 0]))}}, loop=True)
anim(M, "attack_bite", 0.8, {"neck": {"rotation": keys((0, Z), (0.3, [-35, 0, 0]), (0.4, [20, 0, 0]), (0.8, Z))},
                             "head": {"position": keys((0, Z), (0.3, [0, 1, 2]), (0.4, [0, -1, -4]), (0.8, Z))}})
anim(M, "attack_burrow", 2.0, {"root": {"position": keys((0, Z), (0.5, [0, -12, 0]), (1.4, [0, -12, 0]), (1.7, [0, 3, 0]), (2.0, Z))},
                               "neck": {"rotation": keys((0, Z), (0.5, [40, 0, 0]), (1.4, [-50, 0, 0]), (2.0, Z))}})
anim(M, "death", 1.2, {"root": {"rotation": keys((0, Z), (0.6, [0, 0, 90])), "position": keys((0, Z), (1.2, [0, -3, 0]))}})

# ------------------------------------------------------------------ 月狼
M = "moon_wolf"
TAIL = {"tail": {"rotation": keys((0, [-40, -10, 0]), (0.5, [-40, 10, 0]), (1.0, [-40, -10, 0]))}}
anim(M, "idle", 2.0, merge(TAIL, {"head": {"rotation": keys((0, Z), (1, [5, 0, 0]), (2, Z))}}), loop=True)
anim(M, "walk", 0.6, merge(quad_walk(0.6, 34), TAIL), loop=True)
anim(M, "attack_bite", 0.7, {"head": {"rotation": keys((0, Z), (0.25, [-25, 0, 0]), (0.35, [25, 0, 0]), (0.7, Z))},
                             "body": {"position": keys((0, Z), (0.25, [0, 0, 2]), (0.35, [0, 0, -3]), (0.7, Z))}})
anim(M, "attack_pounce", 1.4, {
    "body": {"rotation": keys((0, Z), (0.4, [10, 0, 0]), (0.5, [-20, 0, 0]), (0.9, [10, 0, 0]), (1.4, Z))},
    "front_right_leg": {"rotation": keys((0, Z), (0.5, [-70, 0, 0]), (1.0, [-70, 0, 0]), (1.4, Z))},
    "front_left_leg": {"rotation": keys((0, Z), (0.5, [-70, 0, 0]), (1.0, [-70, 0, 0]), (1.4, Z))},
    "back_right_leg": {"rotation": keys((0, Z), (0.5, [50, 0, 0]), (1.0, [50, 0, 0]), (1.4, Z))},
    "back_left_leg": {"rotation": keys((0, Z), (0.5, [50, 0, 0]), (1.0, [50, 0, 0]), (1.4, Z))}})
anim(M, "attack_howl", 1.6, {"head": {"rotation": keys((0, Z), (0.4, [-55, 0, 0]), (1.3, [-55, 0, 0]), (1.6, Z))},
                             "body": {"rotation": keys((0, Z), (0.4, [-15, 0, 0]), (1.3, [-15, 0, 0]), (1.6, Z))}})
anim(M, "death", 1.4, {"root": {"rotation": keys((0, Z), (0.7, [0, 0, 90])), "position": keys((0, Z), (0.7, [0, -2, 0]))}})

# ------------------------------------------------------------------ 星海月
M = "star_jelly"
TENT = {}
for i in range(5):
    o = i * 0.25
    TENT[f"tentacle{i}"] = {"rotation": keys((0, [8, 0, 0]), (0.75 + o * 0.2, [-8, 0, 6]), (1.5, [8, 0, 0]))}
PULSE = {"bell": {"scale": keys((0, [1, 1, 1]), (0.4, [1.12, 0.86, 1.12]), (0.8, [0.94, 1.08, 0.94]), (1.5, [1, 1, 1])),
                  "position": keys((0, Z), (0.4, [0, -0.5, 0]), (0.8, [0, 1, 0]), (1.5, Z))}}
anim(M, "idle", 1.5, merge(PULSE, TENT), loop=True)
anim(M, "attack_zap", 1.2, merge(TENT, {"bell": {"scale": keys((0, [1, 1, 1]), (0.5, [1.35, 0.7, 1.35]), (0.6, [0.85, 1.2, 0.85]), (1.2, [1, 1, 1]))}}))
anim(M, "death", 1.0, merge(shrink("root", 1.0), {"root": {"position": keys((0, Z), (1.0, [0, -4, 0]))}}))

# ------------------------------------------------------------------ 影鱏
M = "shadow_ray"
FLAP = {"right_wing": {"rotation": keys((0, [0, 0, 18]), (0.75, [0, 0, -18]), (1.5, [0, 0, 18]))},
        "left_wing": {"rotation": keys((0, [0, 0, -18]), (0.75, [0, 0, 18]), (1.5, [0, 0, -18]))},
        "tail": {"rotation": keys((0, [0, 10, 0]), (0.75, [0, -10, 0]), (1.5, [0, 10, 0]))}}
anim(M, "idle", 1.5, FLAP, loop=True)
anim(M, "attack_dive", 1.6, merge(FLAP, {"body": {"rotation": keys((0, Z), (0.4, [-25, 0, 0]), (0.7, [30, 0, 0]), (1.2, [30, 0, 0]), (1.6, Z))}}))
anim(M, "attack_sting", 1.0, {"tail": {"rotation": keys((0, Z), (0.4, [-70, 0, 0]), (0.5, [20, 0, 0]), (1.0, Z))},
                              "body": {"rotation": keys((0, Z), (0.4, [10, 0, 0]), (0.5, [-10, 0, 0]), (1.0, Z))}})
anim(M, "attack_shadow", 1.5, merge(FLAP, {"root": {"scale": keys((0, [1, 1, 1]), (0.5, [1.2, 0.6, 1.2]), (1.0, [1.2, 0.6, 1.2]), (1.5, [1, 1, 1]))}}))
anim(M, "death", 1.2, {"root": {"rotation": keys((0, Z), (1.0, [0, 0, 180])), "position": keys((0, Z), (1.2, [0, -4, 0]))}})

# ------------------------------------------------------------------ 隕石虫
M = "meteor_beetle"
LEGS = {"right_legs": {"rotation": keys((0, [0, 15, 0]), (0.2, [0, -15, 0]), (0.4, [0, 15, 0]))},
        "left_legs": {"rotation": keys((0, [0, -15, 0]), (0.2, [0, 15, 0]), (0.4, [0, -15, 0]))}}
anim(M, "idle", 2.0, {"body": {"scale": keys((0, [1, 1, 1]), (1, [1, 1.04, 1]), (2, [1, 1, 1]))}}, loop=True)
anim(M, "walk", 0.4, merge(LEGS, {"body": {"rotation": keys((0, [0, 3, 0]), (0.2, [0, -3, 0]), (0.4, [0, 3, 0]))}}), loop=True)
anim(M, "attack_ram", 1.0, {"body": {"rotation": keys((0, Z), (0.4, [15, 0, 0]), (0.5, [-10, 0, 0]), (1.0, Z)),
                                     "position": keys((0, Z), (0.4, [0, 0, 2]), (0.5, [0, 0, -3]), (1.0, Z))}})
anim(M, "attack_burst", 1.4, {"body": {"scale": keys((0, [1, 1, 1]), (0.9, [1.25, 1.25, 1.25]), (1.0, [0.9, 0.9, 0.9]), (1.4, [1, 1, 1]))}})
anim(M, "death", 1.0, {"root": {"rotation": keys((0, Z), (0.6, [0, 0, 180])), "position": keys((0, Z), (0.6, [0, 6, 0]))}})

# ------------------------------------------------------------------ 隕石ゴーレム
M = "meteor_golem"
anim(M, "idle", 3.0, {"body": {"rotation": keys((0, Z), (1.5, [2, 0, 0]), (3, Z))},
                      "right_arm": {"rotation": keys((0, Z), (1.5, [0, 0, 3]), (3, Z))},
                      "left_arm": {"rotation": keys((0, Z), (1.5, [0, 0, -3]), (3, Z))}}, loop=True)
anim(M, "walk", 1.6, walk(1.6, leg=18, arm=10, bob=1.0), loop=True)
anim(M, "attack_smash", 1.6, {
    "right_arm": {"rotation": keys((0, Z), (0.7, [-160, 0, 10]), (0.85, [-20, 0, 0]), (1.6, Z))},
    "left_arm": {"rotation": keys((0, Z), (0.7, [-160, 0, -10]), (0.85, [-20, 0, 0]), (1.6, Z))},
    "body": {"rotation": keys((0, Z), (0.7, [-12, 0, 0]), (0.85, [20, 0, 0]), (1.6, Z))}})
anim(M, "attack_swipe", 1.2, {
    "right_arm": {"rotation": keys((0, Z), (0.45, [-80, 60, 0]), (0.6, [-80, -60, 0]), (1.2, Z))},
    "body": {"rotation": keys((0, Z), (0.45, [0, 30, 0]), (0.6, [0, -35, 0]), (1.2, Z))}})
anim(M, "attack_meteor", 2.0, {
    "right_arm": {"rotation": keys((0, Z), (0.6, [-170, 0, -20]), (1.4, [-170, 0, -20]), (2.0, Z))},
    "left_arm": {"rotation": keys((0, Z), (0.6, [-170, 0, 20]), (1.4, [-170, 0, 20]), (2.0, Z))},
    "head": {"rotation": keys((0, Z), (0.6, [-30, 0, 0]), (1.4, [-30, 0, 0]), (2.0, Z))}})
anim(M, "attack_throw", 1.5, {
    "right_arm": {"rotation": keys((0, Z), (0.6, [-200, 0, 0]), (0.8, [-60, 0, 0]), (1.5, Z))},
    "body": {"rotation": keys((0, Z), (0.6, [-15, 20, 0]), (0.8, [15, -15, 0]), (1.5, Z))}})
anim(M, "death", 2.2, merge(collapse(1.6, -10, 85), shrink("root", 2.2)))

# ------------------------------------------------------------------ 星くず
M = "stardust"
SPIN = {"body": {"rotation": keys((0, Z), (0.5, [0, 0, 90]), (1, [0, 0, 180]), (1.5, [0, 0, 270]), (2, [0, 0, 360]))}}
anim(M, "idle", 2.0, merge(SPIN, {"root": {"position": keys((0, Z), (1, [0, 1, 0]), (2, Z))}}), loop=True)
anim(M, "attack_shoot", 0.8, merge(SPIN, {"body": {"scale": keys((0, [1, 1, 1]), (0.3, [1.4, 1.4, 1.4]), (0.4, [0.8, 0.8, 0.8]), (0.8, [1, 1, 1]))}}))
anim(M, "death", 0.8, shrink("root", 0.8))

# ------------------------------------------------------------------ 彗星の騎士
M = "comet_knight"
CAPE = {"cape": {"rotation": keys((0, [10, 0, 0]), (1, [16, 0, 0]), (2, [10, 0, 0]))}}
anim(M, "idle", 2.0, merge(CAPE, {"body": {"rotation": keys((0, Z), (1, [1.5, 0, 0]), (2, Z))},
                                  "right_arm": {"rotation": keys((0, [-20, 0, 0]), (1, [-24, 0, 0]), (2, [-20, 0, 0]))}}), loop=True)
anim(M, "walk", 1.0, merge(walk(1.0, arm=10), {"cape": {"rotation": keys((0, [18, 0, 0]), (0.5, [26, 0, 0]), (1, [18, 0, 0]))}}), loop=True)
anim(M, "attack_slash", 1.0, {
    "right_arm": {"rotation": keys((0, Z), (0.4, [-140, 30, -20]), (0.55, [-30, -40, 10]), (1.0, Z))},
    "body": {"rotation": keys((0, Z), (0.4, [0, 25, 0]), (0.55, [10, -25, 0]), (1.0, Z))}})
anim(M, "attack_dash", 1.4, {
    "right_arm": {"rotation": keys((0, Z), (0.4, [-90, 0, 0]), (1.0, [-90, 0, 0]), (1.4, Z))},
    "body": {"rotation": keys((0, Z), (0.4, [20, 0, 0]), (1.0, [20, 0, 0]), (1.4, Z))},
    "cape": {"rotation": keys((0, [10, 0, 0]), (0.5, [70, 0, 0]), (1.0, [70, 0, 0]), (1.4, [10, 0, 0]))}})
anim(M, "attack_comet", 1.8, merge(CAPE, {
    "right_arm": {"rotation": keys((0, Z), (0.7, [-175, 0, 0]), (1.0, [-175, 0, 0]), (1.2, [-40, 0, 0]), (1.8, Z))},
    "left_arm": {"rotation": keys((0, Z), (0.7, [-150, 0, 20]), (1.2, [-20, 0, 0]), (1.8, Z))}}))
anim(M, "death", 1.6, merge(collapse(1.2, -6, 70), {"sword": {"position": keys((0, Z), (1.0, [0, -10, 0]))}}))

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for model, anims in ALL.items():
        with open(f"{OUT}/{model}.animation.json", "w") as f:
            json.dump({"format_version": "1.8.0", "animations": anims}, f, indent=1)
        print(model, len(anims))
