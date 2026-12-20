"""エンドの外側の島の敵のアニメ。 python3 tools/dmob_endisle_anims.py"""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from dmob_fire_anims import keys, merge, walk, collapse, shrink, Z, OUT

ALL = {}


def anim(model, name, length, bones, loop=False):
    ALL.setdefault(model, {})[f"animation.{model}.{name}"] = {
        "loop": "hold_on_last_frame" if name == "death" else loop, "animation_length": length, "bones": bones}


# ---------------------------------------------------------------- 虚ろ武者・虚ろの大将
GUARD = {"right_arm": {"rotation": keys((0, [-30, 0, 10]), (1, [-34, 0, 12]), (2, [-30, 0, 10]))},
         "head": {"rotation": keys((0, Z), (1, [3, 0, 0]), (2, Z))}}
for M in ("utsuro_musha", "utsuro_taisho"):
    anim(M, "idle", 2.0, GUARD, loop=True)
    anim(M, "walk", 0.8, merge(walk(0.8, leg=28, arm=0, bob=0.8), {"right_arm": {"rotation": keys((0, [-30, 0, 10]), (0.8, [-30, 0, 10]))}}), loop=True)
    anim(M, "attack_slash", 0.9, {
        "right_arm": {"rotation": keys((0, [-30, 0, 10]), (0.35, [-170, 0, 20]), (0.5, [-20, 0, -20]), (0.9, [-30, 0, 10]))},
        "body": {"rotation": keys((0, Z), (0.35, [-8, 15, 0]), (0.5, [12, -20, 0]), (0.9, Z))}})
    anim(M, "attack_warp", 1.0, {
        "root": {"scale": keys((0, [1, 1, 1]), (0.3, [0.6, 1.3, 0.6]), (0.5, [0.6, 1.3, 0.6]), (0.7, [1, 1, 1]))},
        "right_arm": {"rotation": keys((0, [-30, 0, 10]), (0.5, [-90, 40, 0]), (0.65, [-60, -60, 0]), (1.0, [-30, 0, 10]))}})
    anim(M, "attack_dash", 1.0, {
        "body": {"rotation": keys((0, Z), (0.3, [25, 0, 0]), (0.7, [25, 0, 0]), (1.0, Z))},
        "right_arm": {"rotation": keys((0, [-30, 0, 10]), (0.3, [-80, 60, 0]), (0.6, [-80, -70, 0]), (1.0, [-30, 0, 10]))}})
    anim(M, "death", 1.6, merge(collapse(1.2, -8, 70), shrink("head", 1.6)))
M = "utsuro_taisho"
anim(M, "attack_sweep", 1.4, {
    "right_arm": {"rotation": keys((0, [-30, 0, 10]), (0.5, [-90, 90, 0]), (0.8, [-90, -120, 0]), (1.4, [-30, 0, 10]))},
    "body": {"rotation": keys((0, Z), (0.5, [0, 40, 0]), (0.8, [0, -60, 0]), (1.4, Z))}})
anim(M, "attack_call", 1.6, {
    "left_arm": {"rotation": keys((0, Z), (0.4, [-160, 0, 0]), (1.2, [-160, 0, 0]), (1.6, Z))},
    "head": {"rotation": keys((0, Z), (0.4, [-25, 0, 0]), (1.2, [-25, 0, 0]), (1.6, Z))}})
anim(M, "attack_slam", 1.6, {
    "right_arm": {"rotation": keys((0, [-30, 0, 10]), (0.6, [-190, 0, 0]), (0.8, [-40, 0, 0]), (1.6, [-30, 0, 10]))},
    "left_arm": {"rotation": keys((0, Z), (0.6, [-190, 0, 0]), (0.8, [-40, 0, 0]), (1.6, Z))},
    "body": {"rotation": keys((0, Z), (0.6, [-15, 0, 0]), (0.8, [25, 0, 0]), (1.6, Z))}})

# ---------------------------------------------------------------- 浮き灯籠
M = "uki_tourou"
BOB = {"body": {"position": keys((0, Z), (1, [0, 1.5, 0]), (2, Z)), "rotation": keys((0, [0, 0, -4]), (1, [0, 0, 4]), (2, [0, 0, -4]))},
       "tassel": {"rotation": keys((0, [8, 0, 0]), (1, [-8, 0, 0]), (2, [8, 0, 0]))},
       "tongue": {"rotation": keys((0, Z), (0.5, [15, 0, 0]), (1, Z), (1.5, [15, 0, 0]), (2, Z))}}
anim(M, "idle", 2.0, BOB, loop=True)
anim(M, "attack_bolt", 0.8, {"body": {"scale": keys((0, [1, 1, 1]), (0.3, [1.2, 0.85, 1.2]), (0.4, [0.9, 1.15, 0.9]), (0.8, [1, 1, 1]))}})
anim(M, "attack_flare", 1.2, {"body": {"scale": keys((0, [1, 1, 1]), (0.6, [1.4, 1.4, 1.4]), (0.7, [0.8, 0.8, 0.8]), (1.2, [1, 1, 1])),
                                       "rotation": keys((0, Z), (0.6, [0, 180, 0]), (1.2, [0, 360, 0]))}})
anim(M, "death", 1.2, merge(shrink("root", 1.2), {"body": {"rotation": keys((0, Z), (1.2, [0, 720, 0]))}}))

# ---------------------------------------------------------------- 大灯籠
M = "oo_tourou"
ORB = {"orb0": {"position": keys((0, Z), (1, [6, 3, 8]), (2, [20, 0, 0]), (3, [6, -3, -8]), (4, Z))},
       "orb1": {"position": keys((0, Z), (1, [-6, -3, -8]), (2, [-20, 0, 0]), (3, [-6, 3, 8]), (4, Z))},
       "body": {"position": keys((0, Z), (2, [0, 1.5, 0]), (4, Z))}}
anim(M, "idle", 4.0, ORB, loop=True)
anim(M, "attack_volley", 1.4, merge(ORB, {"body": {"rotation": keys((0, Z), (0.4, [-10, 0, 0]), (1.0, [-10, 0, 0]), (1.4, Z))}}))
anim(M, "attack_vanish", 1.4, {"root": {"scale": keys((0, [1, 1, 1]), (0.5, [0.1, 1.6, 0.1]), (0.9, [0.1, 1.6, 0.1]), (1.4, [1, 1, 1]))}})
anim(M, "attack_ring", 1.6, merge(ORB, {"body": {"rotation": keys((0, Z), (1.6, [0, 360, 0]))}}))
anim(M, "attack_call", 1.4, {"body": {"scale": keys((0, [1, 1, 1]), (0.5, [1.15, 1.15, 1.15]), (1.4, [1, 1, 1]))}})
anim(M, "death", 1.8, merge(collapse(1.6, -4, 60), shrink("orb0", 1.0), shrink("orb1", 1.0)))

# ---------------------------------------------------------------- 紫晶喰い・紫晶の女王
LEGS = [f"leg_{s}{i}" for s in "rl" for i in range(3)]


def scuttle(length):
    out = {}
    for n, b in enumerate(LEGS):
        a = 18 if (n % 2 == 0) else -18
        out[b] = {"rotation": keys((0, [0, a, 0]), (length / 2, [0, -a, 0]), (length, [0, a, 0]))}
    out["body"] = {"position": keys((0, Z), (length / 2, [0, 0.4, 0]), (length, Z))}
    return out


for M in ("shishou_kui", "shishou_joou"):
    anim(M, "idle", 2.0, {"head": {"rotation": keys((0, Z), (1, [6, 4, 0]), (2, Z))}}, loop=True)
    anim(M, "walk", 0.8, scuttle(0.8), loop=True)
    anim(M, "attack_bite", 0.8, {"head": {"rotation": keys((0, Z), (0.3, [-20, 0, 0]), (0.45, [20, 0, 0]), (0.8, Z)),
                                          "position": keys((0, Z), (0.45, [0, 0, -3]), (0.8, Z))}})
    anim(M, "attack_spit", 1.0, {"head": {"rotation": keys((0, Z), (0.4, [-30, 0, 0]), (0.55, [10, 0, 0]), (1.0, Z))},
                                 "body": {"rotation": keys((0, Z), (0.4, [8, 0, 0]), (1.0, Z))}})
    anim(M, "attack_curl", 2.0, {"body": {"position": keys((0, Z), (0.3, [0, -2, 0]), (1.7, [0, -2, 0]), (2.0, Z))},
                                 **{b: {"rotation": keys((0, Z), (0.3, [0, 0, 50 if "_r" in b else -50]), (1.7, [0, 0, 50 if "_r" in b else -50]), (2.0, Z))} for b in LEGS}})
    anim(M, "death", 1.2, merge({"root": {"rotation": keys((0, Z), (1.0, [0, 0, 180])), "position": keys((0, Z), (1.0, [0, 4, 0]))}}))
M = "shishou_joou"
anim(M, "attack_spikes", 1.4, {"body": {"rotation": keys((0, Z), (0.5, [-15, 0, 0]), (0.7, [10, 0, 0]), (1.4, Z))},
                               "head": {"rotation": keys((0, Z), (0.5, [-30, 0, 0]), (1.4, Z))}})
anim(M, "attack_burst", 1.6, {"body": {"scale": keys((0, [1, 1, 1]), (0.6, [1.1, 0.85, 1.1]), (0.75, [0.95, 1.1, 0.95]), (1.6, [1, 1, 1]))}})
anim(M, "attack_call", 1.6, {"head": {"rotation": keys((0, Z), (0.4, [-40, 0, 0]), (1.2, [-40, 0, 0]), (1.6, Z))}})

# ---------------------------------------------------------------- 常世の守り人
M = "tokoyo_mamoribito"
FLAP = {"right_wing": {"rotation": keys((0, [0, 20, 0]), (1, [0, -10, 0]), (2, [0, 20, 0]))},
        "left_wing": {"rotation": keys((0, [0, -20, 0]), (1, [0, 10, 0]), (2, [0, -20, 0]))},
        "body": {"position": keys((0, Z), (1, [0, 1.5, 0]), (2, Z))},
        "right_arm": {"rotation": keys((0, [-15, 0, 0]), (2, [-15, 0, 0]))}}
anim(M, "idle", 2.0, FLAP, loop=True)
anim(M, "attack_feathers", 1.4, merge(FLAP, {
    "right_wing": {"rotation": keys((0, Z), (0.4, [0, 60, 0]), (0.6, [0, -40, 0]), (1.4, Z))},
    "left_wing": {"rotation": keys((0, Z), (0.4, [0, -60, 0]), (0.6, [0, 40, 0]), (1.4, Z))}}))
anim(M, "attack_pillars", 1.8, merge(FLAP, {
    "right_arm": {"rotation": keys((0, [-15, 0, 0]), (0.5, [-170, 0, 0]), (1.4, [-170, 0, 0]), (1.8, [-15, 0, 0]))},
    "head": {"rotation": keys((0, Z), (0.5, [-25, 0, 0]), (1.4, [-25, 0, 0]), (1.8, Z))}}))
anim(M, "attack_gust", 1.4, {
    "right_wing": {"rotation": keys((0, Z), (0.5, [0, 80, 0]), (0.7, [0, -50, 0]), (1.4, Z))},
    "left_wing": {"rotation": keys((0, Z), (0.5, [0, -80, 0]), (0.7, [0, 50, 0]), (1.4, Z))},
    "body": {"rotation": keys((0, Z), (0.5, [-15, 0, 0]), (0.7, [15, 0, 0]), (1.4, Z))}})
anim(M, "attack_swords", 1.6, merge(FLAP, {
    "left_arm": {"rotation": keys((0, Z), (0.5, [-120, 0, -40]), (1.2, [-120, 0, -40]), (1.6, Z))},
    "right_arm": {"rotation": keys((0, [-15, 0, 0]), (0.5, [-120, 0, 40]), (1.2, [-120, 0, 40]), (1.6, [-15, 0, 0]))}}))
anim(M, "attack_dive", 1.6, {"root": {"position": keys((0, Z), (0.5, [0, 10, 0]), (0.9, [0, -2, 0]), (1.6, Z))},
                             "body": {"rotation": keys((0, Z), (0.5, [-20, 0, 0]), (0.9, [40, 0, 0]), (1.6, Z))}})
anim(M, "death", 2.4, merge(shrink("root", 2.4), {"body": {"position": keys((0, Z), (2.4, [0, 12, 0]))}}))

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for model, anims in ALL.items():
        with open(f"{OUT}/{model}.animation.json", "w") as f:
            json.dump({"format_version": "1.8.0", "animations": anims}, f, indent=1)
        print(model, len(anims))
