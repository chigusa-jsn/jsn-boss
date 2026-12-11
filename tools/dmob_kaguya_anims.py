"""かぐや姫まわりのアニメ。 python3 tools/dmob_kaguya_anims.py"""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from dmob_fire_anims import keys, merge, shrink, Z, OUT

ALL = {}


def anim(model, name, length, bones, loop=False):
    ALL.setdefault(model, {})[f"animation.{model}.{name}"] = {
        "loop": "hold_on_last_frame" if name == "death" else loop, "animation_length": length, "bones": bones}


M = "kaguya"
FLOAT = {"body": {"position": keys((0, [0, 1, 0]), (2, [0, 2.5, 0]), (4, [0, 1, 0]))},
         "hagoromo": {"rotation": keys((0, [0, -6, 0]), (2, [0, 6, 0]), (4, [0, -6, 0])),
                      "position": keys((0, Z), (1, [0, 0.8, 0]), (3, [0, -0.8, 0]), (4, Z))},
         "right_arm": {"rotation": keys((0, [-20, 0, -8]), (2, [-26, 0, -12]), (4, [-20, 0, -8]))},
         "left_arm": {"rotation": keys((0, [-10, 0, 8]), (2, [-14, 0, 12]), (4, [-10, 0, 8]))}}
anim(M, "idle", 4.0, FLOAT, loop=True)
anim(M, "attack_bamboo", 1.6, merge(FLOAT, {
    "right_arm": {"rotation": keys((0, Z), (0.5, [-170, 0, -20]), (0.8, [-170, 0, -20]), (1.0, [-40, 0, 0]), (1.6, Z))},
    "left_arm": {"rotation": keys((0, Z), (0.5, [-170, 0, 20]), (0.8, [-170, 0, 20]), (1.0, [-40, 0, 0]), (1.6, Z))}}))
anim(M, "attack_beam", 2.2, merge(FLOAT, {
    "right_arm": {"rotation": keys((0, Z), (0.8, [-90, 0, 0]), (2.0, [-90, 0, 0]), (2.2, Z))},
    "left_arm": {"rotation": keys((0, Z), (0.8, [-90, 0, 0]), (2.0, [-90, 0, 0]), (2.2, Z))},
    "hagoromo": {"scale": keys((0, [1, 1, 1]), (0.8, [1.3, 1.3, 1.3]), (2.0, [1.3, 1.3, 1.3]), (2.2, [1, 1, 1]))}}))
anim(M, "attack_dance", 3.0, {
    "body": {"rotation": keys((0, Z), (0.75, [0, 180, 0]), (1.5, [0, 360, 0]), (2.25, [0, 540, 0]), (3.0, [0, 720, 0]))},
    "right_arm": {"rotation": keys((0, [-20, 0, -80]), (3.0, [-20, 0, -80]))},
    "left_arm": {"rotation": keys((0, [-20, 0, 80]), (3.0, [-20, 0, 80]))},
    "hagoromo": {"scale": keys((0, [1.4, 1, 1.4]), (3.0, [1.4, 1, 1.4]))}})
anim(M, "attack_fan", 1.0, merge(FLOAT, {
    "right_arm": {"rotation": keys((0, Z), (0.35, [-60, 70, -20]), (0.5, [-60, -70, 10]), (1.0, Z))},
    "body": {"rotation": keys((0, Z), (0.35, [0, 30, 0]), (0.5, [0, -30, 0]), (1.0, Z))}}))
anim(M, "attack_stun", 5.0, {
    "body": {"rotation": keys((0, Z), (0.4, [25, 0, 0]), (4.6, [25, 0, 0]), (5.0, Z)),
             "position": keys((0, Z), (0.4, [0, -3, 0]), (4.6, [0, -3, 0]), (5.0, Z))},
    "head": {"rotation": keys((0, Z), (0.5, [20, 10, 0]), (2.5, [20, -10, 0]), (4.5, [20, 10, 0]), (5.0, Z))},
    "right_arm": {"rotation": keys((0, Z), (0.4, [10, 0, -20]), (5.0, Z))},
    "left_arm": {"rotation": keys((0, Z), (0.4, [10, 0, 20]), (5.0, Z))}})
anim(M, "attack_pray", 3.0, merge(FLOAT, {
    "right_arm": {"rotation": keys((0, Z), (0.5, [-60, 30, 0]), (2.5, [-60, 30, 0]), (3.0, Z))},
    "left_arm": {"rotation": keys((0, Z), (0.5, [-60, -30, 0]), (2.5, [-60, -30, 0]), (3.0, Z))},
    "head": {"rotation": keys((0, Z), (0.5, [-25, 0, 0]), (2.5, [-25, 0, 0]), (3.0, Z))}}))
anim(M, "death", 3.0, merge(shrink("root", 3.0), {"root": {"position": keys((0, Z), (3.0, [0, 20, 0]))}}))

M = "kaguya_bamboo"
anim(M, "idle", 3.0, {"stalk": {"rotation": keys((0, [0, 0, -2]), (1.5, [0, 0, 2]), (3, [0, 0, -2]))}}, loop=True)
anim(M, "death", 0.5, {"stalk": {"rotation": keys((0, Z), (0.5, [0, 0, 90]))}})

M = "moon_envoy"
anim(M, "idle", 3.0, {"body": {"position": keys((0, Z), (1.5, [0, 0.6, 0]), (3, Z))},
                      "right_arm": {"rotation": keys((0, [-30, 0, 0]), (3, [-30, 0, 0]))},
                      "left_arm": {"rotation": keys((0, [-30, 0, 0]), (3, [-30, 0, 0]))}}, loop=True)
anim(M, "attack_light", 1.0, {"right_arm": {"rotation": keys((0, [-30, 0, 0]), (0.4, [-150, 0, 0]), (0.6, [-80, 0, 0]), (1.0, [-30, 0, 0]))}})
anim(M, "death", 1.0, shrink("root", 1.0))

for t in ("treasure_bowl", "treasure_branch", "treasure_robe", "treasure_jewel", "treasure_shell"):
    anim(t, "idle", 4.0, {"item": {"rotation": keys((0, Z), (2, [0, 180, 0]), (4, [0, 360, 0])),
                                   "position": keys((0, Z), (2, [0, 1, 0]), (4, Z))}}, loop=True)
    anim(t, "death", 0.6, shrink("root", 0.6))

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for model, anims in ALL.items():
        with open(f"{OUT}/{model}.animation.json", "w") as f:
            json.dump({"format_version": "1.8.0", "animations": anims}, f, indent=1)
        print(model, len(anims))
