"""玉兎のアニメ。 python3 tools/dmob_moon_boss_anims.py"""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from dmob_fire_anims import keys, merge, walk, collapse, shrink, Z, OUT

ALL = {}


def anim(model, name, length, bones, loop=False):
    ALL.setdefault(model, {})[f"animation.{model}.{name}"] = {
        "loop": "hold_on_last_frame" if name == "death" else loop, "animation_length": length, "bones": bones}


M = "gyokuto"
HOLD = {"right_arm": {"rotation": keys((0, [-35, 20, 0]), (2, [-35, 20, 0]))},
        "left_arm": {"rotation": keys((0, [-35, -35, 0]), (2, [-35, -35, 0]))}}
anim(M, "idle", 2.0, merge(HOLD, {"body": {"scale": keys((0, [1, 1, 1]), (1, [1, 1.02, 1]), (2, [1, 1, 1]))},
                                 "head": {"rotation": keys((0, Z), (1, [-4, 0, 0]), (2, Z))}}), loop=True)
anim(M, "walk", 0.8, merge(HOLD, {
    "root": {"position": keys((0, Z), (0.2, [0, 3, 0]), (0.4, Z), (0.6, [0, 3, 0]), (0.8, Z))},
    "right_leg": {"rotation": keys((0, Z), (0.1, [30, 0, 0]), (0.4, Z), (0.5, [30, 0, 0]), (0.8, Z))},
    "left_leg": {"rotation": keys((0, Z), (0.1, [30, 0, 0]), (0.4, Z), (0.5, [30, 0, 0]), (0.8, Z))}}), loop=True)
UP, DOWN = [-170, 10, 0], [-60, 0, 0]
anim(M, "attack_pound", 1.4, {
    "right_arm": {"rotation": keys((0, [-35, 20, 0]), (0.55, UP), (0.7, DOWN), (1.1, DOWN), (1.4, [-35, 20, 0]))},
    "left_arm": {"rotation": keys((0, [-35, -35, 0]), (0.55, [-170, -10, 0]), (0.7, [-60, -20, 0]), (1.1, [-60, -20, 0]), (1.4, [-35, -35, 0]))},
    "body": {"rotation": keys((0, Z), (0.55, [-12, 0, 0]), (0.7, [22, 0, 0]), (1.1, [22, 0, 0]), (1.4, Z))}})
anim(M, "attack_stomp", 2.0, merge(HOLD, {
    "root": {"rotation": keys((0, Z), (0.3, [10, 0, 0]), (0.5, [-15, 0, 0]), (1.2, [15, 0, 0]), (1.4, Z))},
    "right_leg": {"rotation": keys((0, Z), (0.3, [40, 0, 0]), (0.6, [-30, 0, 0]), (1.3, Z))},
    "left_leg": {"rotation": keys((0, Z), (0.3, [40, 0, 0]), (0.6, [-30, 0, 0]), (1.3, Z))},
    "head": {"rotation": keys((0, Z), (0.5, [-20, 0, 0]), (1.3, [10, 0, 0]), (2.0, Z))}}))
anim(M, "attack_mochi", 1.4, {
    "left_arm": {"rotation": keys((0, [-35, -35, 0]), (0.4, [-160, 0, 20]), (0.55, [-50, 0, 0]), (0.8, [-160, 0, 20]), (0.95, [-50, 0, 0]), (1.4, [-35, -35, 0]))},
    "right_arm": {"rotation": keys((0, [-35, 20, 0]), (1.4, [-35, 20, 0]))}})
anim(M, "attack_call", 2.0, merge(HOLD, {
    "head": {"rotation": keys((0, Z), (0.4, [-35, 0, 0]), (1.4, [-35, 0, 0]), (2.0, Z))},
    "right_arm": {"rotation": keys((0, [-35, 20, 0]), (0.4, [-175, 0, -10]), (1.4, [-175, 0, -10]), (2.0, [-35, 20, 0]))}}))
anim(M, "attack_spin", 1.6, {
    "body": {"rotation": keys((0, Z), (0.3, [0, 60, 0]), (0.6, [0, -120, 0]), (0.9, [0, -300, 0]), (1.2, [0, -420, 0]), (1.6, [0, -360, 0]))},
    "right_arm": {"rotation": keys((0, [-35, 20, 0]), (0.3, [-90, 0, -70]), (1.2, [-90, 0, -70]), (1.6, [-35, 20, 0]))}})
anim(M, "death", 2.5, merge(collapse(1.8, -10, 80), {"kine": {"position": keys((0, Z), (1.0, [0, -12, 0]))}}))

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for model, anims in ALL.items():
        with open(f"{OUT}/{model}.animation.json", "w") as f:
            json.dump({"format_version": "1.8.0", "animations": anims}, f, indent=1)
        print(model, len(anims))
