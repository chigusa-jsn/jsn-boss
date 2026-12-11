"""月の都の敵のアニメ。 python3 tools/dmob_moon3_anims.py"""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from dmob_fire_anims import keys, merge, walk, collapse, shrink, Z, OUT

ALL = {}


def anim(model, name, length, bones, loop=False):
    ALL.setdefault(model, {})[f"animation.{model}.{name}"] = {
        "loop": "hold_on_last_frame" if name == "death" else loop, "animation_length": length, "bones": bones}


M = "rabbit_soldier"
EARS = {"head": {"rotation": keys((0, Z), (1, [4, 0, 0]), (2, Z))}}
anim(M, "idle", 2.0, merge(EARS, {"right_arm": {"rotation": keys((0, [-20, 0, 0]), (1, [-24, 0, 0]), (2, [-20, 0, 0]))}}), loop=True)
anim(M, "walk", 0.6, merge(walk(0.6, leg=30, arm=0, bob=1.2), {"right_arm": {"rotation": keys((0, [-20, 0, 0]), (0.6, [-20, 0, 0]))}}), loop=True)
anim(M, "attack_thrust", 0.9, {
    "right_arm": {"rotation": keys((0, [-20, 0, 0]), (0.35, [-60, 20, 0]), (0.45, [-90, 0, 0]), (0.9, [-20, 0, 0])),
                  "position": keys((0, Z), (0.35, [0, 0, 2]), (0.45, [0, 0, -3]), (0.9, Z))},
    "body": {"rotation": keys((0, Z), (0.35, [0, 15, 0]), (0.45, [8, -10, 0]), (0.9, Z))}})
anim(M, "attack_hop", 1.4, {
    "root": {"position": keys((0, Z), (0.3, [0, -1, 0]), (0.7, [0, 10, 0]), (1.0, Z), (1.4, Z))},
    "right_arm": {"rotation": keys((0, Z), (0.7, [-160, 0, 0]), (1.0, [-40, 0, 0]), (1.4, Z))},
    "right_leg": {"rotation": keys((0, Z), (0.3, [30, 0, 0]), (0.7, [-20, 0, 0]), (1.0, Z))},
    "left_leg": {"rotation": keys((0, Z), (0.3, [30, 0, 0]), (0.7, [-20, 0, 0]), (1.0, Z))}})
anim(M, "attack_guard", 1.6, {
    "left_arm": {"rotation": keys((0, Z), (0.2, [-70, -30, 0]), (1.4, [-70, -30, 0]), (1.6, Z))},
    "body": {"rotation": keys((0, Z), (0.2, [6, -12, 0]), (1.4, [6, -12, 0]), (1.6, Z))}})
anim(M, "death", 1.4, collapse(1.2, -6, 80))

M = "moon_ghost"
FLOAT = {"body": {"position": keys((0, [0, 1, 0]), (1.5, [0, 2.5, 0]), (3, [0, 1, 0]))},
         "right_arm": {"rotation": keys((0, [-10, 0, -10]), (1.5, [-14, 0, -16]), (3, [-10, 0, -10]))},
         "left_arm": {"rotation": keys((0, [-10, 0, 10]), (1.5, [-14, 0, 16]), (3, [-10, 0, 10]))}}
anim(M, "idle", 3.0, FLOAT, loop=True)
anim(M, "attack_wail", 1.6, merge(FLOAT, {
    "head": {"rotation": keys((0, Z), (0.4, [-30, 0, 0]), (1.2, [-30, 0, 0]), (1.6, Z))},
    "right_arm": {"rotation": keys((0, Z), (0.4, [-30, 0, -70]), (1.2, [-30, 0, -70]), (1.6, Z))},
    "left_arm": {"rotation": keys((0, Z), (0.4, [-30, 0, 70]), (1.2, [-30, 0, 70]), (1.6, Z))}}))
anim(M, "attack_drain", 1.4, {
    "right_arm": {"rotation": keys((0, Z), (0.4, [-90, 0, 0]), (1.1, [-90, 0, 0]), (1.4, Z))},
    "left_arm": {"rotation": keys((0, Z), (0.4, [-90, 0, 0]), (1.1, [-90, 0, 0]), (1.4, Z))}})
anim(M, "attack_fan", 1.0, {
    "right_arm": {"rotation": keys((0, Z), (0.35, [-60, 60, -20]), (0.5, [-60, -60, 10]), (1.0, Z))},
    "body": {"rotation": keys((0, Z), (0.35, [0, 25, 0]), (0.5, [0, -25, 0]), (1.0, Z))}})
anim(M, "death", 1.6, merge(shrink("root", 1.6), {"body": {"position": keys((0, Z), (1.6, [0, 8, 0]))}}))

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for model, anims in ALL.items():
        with open(f"{OUT}/{model}.animation.json", "w") as f:
            json.dump({"format_version": "1.8.0", "animations": anims}, f, indent=1)
        print(model, len(anims))
