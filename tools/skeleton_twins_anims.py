"""骸骨の双子（剣士・弓使い）と双魂の骸骨騎士のアニメーション。 python3 tools/skeleton_twins_anims.py
腕と脚は下に垂れていて、X をマイナスにすると前へ上がる。マントは X +6 が初期値。
"""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from wind_cat_anims import keys, merge

OUT = "src/main/resources/assets/jsnboss/animations/entity"
Z = [0, 0, 0]


def walk_cycle(length, swing=30, arms=("right_arm", "left_arm"), arm_amp=20):
    h = length / 2
    out = {
        "right_leg": {"rotation": keys((0, [swing, 0, 0]), (h, [-swing, 0, 0]), (length, [swing, 0, 0]))},
        "left_leg": {"rotation": keys((0, [-swing, 0, 0]), (h, [swing, 0, 0]), (length, [-swing, 0, 0]))},
        "body": {"position": keys((0, Z), (h / 2, [0, -0.6, 0]), (h, Z), (h * 1.5, [0, -0.6, 0]), (length, Z))},
        "cape": {"rotation": keys((0, [12, 0, 0]), (h, [18, 0, 0]), (length, [12, 0, 0]))},
    }
    if arms:
        out[arms[0]] = {"rotation": keys((0, [-arm_amp, 0, 0]), (h, [arm_amp, 0, 0]), (length, [-arm_amp, 0, 0]))}
        out[arms[1]] = {"rotation": keys((0, [arm_amp, 0, 0]), (h, [-arm_amp, 0, 0]), (length, [arm_amp, 0, 0]))}
    return out


def idle(length=2.4, extra=None):
    return merge({
        "body": {"position": keys((0, Z), (length / 2, [0, -0.4, 0]), (length, Z))},
        "head": {"rotation": keys((0, Z), (length * 0.4, [4, 10, 0]), (length * 0.8, [0, -8, 0]), (length, Z))},
        "cape": {"rotation": keys((0, Z), (length / 2, [5, 0, 0]), (length, Z))},
        "right_arm": {"rotation": keys((0, [0, 0, 4]), (length / 2, [0, 0, 7]), (length, [0, 0, 4]))},
        "left_arm": {"rotation": keys((0, [0, 0, -4]), (length / 2, [0, 0, -7]), (length, [0, 0, -4]))},
    }, extra or {})


def death(length=3.0):
    return {
        "body": {"rotation": keys((0, Z), (0.8, [20, 0, 10]), (1.6, [80, 0, 15]), (length, [85, 0, 15])),
                 "position": keys((0, Z), (0.8, [0, -4, 0]), (1.6, [0, -11, 3]), (length, [0, -12, 3]))},
        "head": {"rotation": keys((0, Z), (0.8, [25, 0, 0]), (1.6, [10, 30, 20]), (length, [10, 35, 25]))},
        "right_arm": {"rotation": keys((0, Z), (1.6, [-40, 0, 40]), (length, [-45, 0, 45]))},
        "left_arm": {"rotation": keys((0, Z), (1.6, [-30, 0, -30]), (length, [-35, 0, -35]))},
        "right_leg": {"rotation": keys((0, Z), (0.8, [-60, 0, 0]), (1.6, [-80, 0, 10]), (length, [-85, 0, 10]))},
        "left_leg": {"rotation": keys((0, Z), (0.8, [-50, 0, 0]), (1.6, [-75, 0, -10]), (length, [-80, 0, -10]))},
    }


def merge_anim():
    """魂を吸い込む：腕を広げて天を仰ぎ、宙に浮く"""
    return {
        "body": {"rotation": keys((0, Z), (0.6, [-15, 0, 0]), (2.4, [-20, 0, 0]), (3.0, Z)),
                 "position": keys((0, Z), (0.6, [0, 2, 0]), (2.4, [0, 6, 0]), (3.0, [0, 6, 0]))},
        "head": {"rotation": keys((0, Z), (0.6, [-30, 0, 0]), (2.4, [-35, 0, 0]), (3.0, Z))},
        "right_arm": {"rotation": keys((0, Z), (0.6, [-20, 0, 70]), (2.4, [-30, 0, 85]), (3.0, Z))},
        "left_arm": {"rotation": keys((0, Z), (0.6, [-20, 0, -70]), (2.4, [-30, 0, -85]), (3.0, Z))},
        "cape": {"rotation": keys((0, Z), (0.6, [40, 0, 0]), (2.4, [55, 0, 0]), (3.0, Z))},
    }


def write(name, A):
    data = {"format_version": "1.8.0", "animations": {
        f"animation.{name}.{n}": {"loop": a["loop"], "animation_length": a["length"], "bones": a["bones"]} for n, a in A.items()}}
    with open(f"{OUT}/{name}.animation.json", "w") as f:
        json.dump(data, f, indent=1)
    print(name, len(A), "animations")


# ============================================================ 剣士
S = {}
S["idle"] = dict(loop=True, length=2.4, bones=idle(2.4, {"right_arm": {"rotation": keys((0, [-20, 0, 8]), (1.2, [-24, 0, 10]), (2.4, [-20, 0, 8]))},
                                                         "left_arm": {"rotation": keys((0, [-35, 25, -5]), (2.4, [-35, 25, -5]))}}))
S["walk"] = dict(loop=True, length=0.8, bones=merge(walk_cycle(0.8, 30, arms=None), {
    "right_arm": {"rotation": keys((0, [-30, 0, 8]), (0.4, [-15, 0, 8]), (0.8, [-30, 0, 8]))},
    "left_arm": {"rotation": keys((0, [-40, 25, -5]), (0.8, [-40, 25, -5]))}}))
S["guard"] = dict(loop=True, length=1.0, bones={})
S["slash3"] = dict(loop=False, length=1.7, bones={
    "body": {"rotation": keys((0, Z), (0.3, [0, 35, 0]), (0.4, [0, -35, 0]), (0.7, [0, -40, 0]), (0.8, [0, 35, 0]), (1.15, [0, 30, 0]),
                              (1.3, [15, 0, 0]), (1.7, Z))},
    "right_arm": {"rotation": keys((0, Z), (0.3, [-90, 60, 0]), (0.4, [-90, -60, 0]), (0.7, [-80, -70, 0]), (0.8, [-90, 60, 0]),
                                   (1.15, [-170, 0, 0]), (1.3, [-30, 0, 0]), (1.7, Z))},
    "left_arm": {"rotation": keys((0, [-35, 25, -5]), (1.7, [-35, 25, -5]))},
    "right_leg": {"rotation": keys((0, Z), (0.4, [-20, 0, 0]), (1.3, [-30, 0, 0]), (1.7, Z))},
})
S["thrust"] = dict(loop=False, length=1.3, bones={
    "body": {"rotation": keys((0, Z), (0.45, [0, 30, 0]), (0.55, [15, -10, 0]), (0.9, [15, -10, 0]), (1.3, Z))},
    "right_arm": {"rotation": keys((0, Z), (0.45, [-70, 0, 0]), (0.5, [-40, 0, 0]), (0.55, [-90, 0, 0]), (0.9, [-90, 0, 0]), (1.3, Z))},
    "right_arm_item": {"rotation": keys((0, Z), (1.3, Z))},
    "right_leg": {"rotation": keys((0, Z), (0.55, [-45, 0, 0]), (0.9, [-45, 0, 0]), (1.3, Z))},
    "left_leg": {"rotation": keys((0, Z), (0.55, [30, 0, 0]), (0.9, [30, 0, 0]), (1.3, Z))},
})
S["guard"] = dict(loop=False, length=2.0, bones={
    "left_arm": {"rotation": keys((0, Z), (0.2, [-80, 40, 0]), (1.8, [-80, 40, 0]), (2.0, Z))},
    "right_arm": {"rotation": keys((0, Z), (0.2, [-30, 0, 20]), (1.8, [-30, 0, 20]), (2.0, Z))},
    "body": {"rotation": keys((0, Z), (0.2, [10, 0, 0]), (1.8, [10, 0, 0]), (2.0, Z)),
             "position": keys((0, Z), (0.2, [0, -1.5, 0]), (1.8, [0, -1.5, 0]), (2.0, Z))},
})
S["launch"] = dict(loop=False, length=1.5, bones={
    "body": {"rotation": keys((0, Z), (0.5, [20, 0, 0]), (0.6, [-20, 0, 0]), (1.0, [-15, 0, 0]), (1.5, Z)),
             "position": keys((0, Z), (0.5, [0, -3, 0]), (0.6, [0, 1, 0]), (1.5, Z))},
    "right_arm": {"rotation": keys((0, Z), (0.5, [30, 0, 10]), (0.6, [-170, 0, 0]), (1.0, [-160, 0, 0]), (1.5, Z))},
})
S["warp_slam"] = dict(loop=False, length=2.2, bones={
    "body": {"rotation": keys((0, Z), (1.4, [-15, 0, 0]), (1.7, [25, 0, 0]), (2.2, Z))},
    "right_arm": {"rotation": keys((0, Z), (0.4, [-170, 0, 0]), (1.4, [-175, 0, 0]), (1.7, [-30, 0, 0]), (2.2, Z))},
})
S["merge"] = dict(loop=False, length=3.0, bones=merge_anim())
S["death"] = dict(loop="hold_on_last_frame", length=3.0, bones=death())

# ============================================================ 弓使い
DRAW = {"left_arm": [-90, 0, 0], "right_arm": [-90, -40, 0]}   # 弓を構える


def draw(t0, t1, t_end, shots=()):
    """t0 で構えて t1 まで引き、shots の時刻に放つ"""
    rk = [(0, Z), (t0, DRAW["right_arm"])]
    for s in shots:
        rk += [(s - 0.05, [-90, -55, 0]), (s, [-90, -20, 0]), (s + 0.1, DRAW["right_arm"])]
    rk += [(t1, DRAW["right_arm"]), (t_end, Z)]
    return {"left_arm": {"rotation": keys((0, Z), (t0, DRAW["left_arm"]), (t1, DRAW["left_arm"]), (t_end, Z))},
            "right_arm": {"rotation": keys(*rk)},
            "body": {"rotation": keys((0, Z), (t0, [0, -30, 0]), (t1, [0, -30, 0]), (t_end, Z))}}


B = {}
B["idle"] = dict(loop=True, length=2.4, bones=idle(2.4))
B["walk"] = dict(loop=True, length=0.8, bones=walk_cycle(0.8, 30))
B["guard"] = dict(loop=True, length=1.0, bones={})
B["shoot3"] = dict(loop=False, length=1.5, bones=draw(0.3, 1.1, 1.5, (0.5, 0.75, 1.0)))
B["rain"] = dict(loop=False, length=2.2, bones=merge(draw(0.2, 0.5, 1.0, (0.4,)), {
    "left_arm": {"rotation": keys((0, Z), (0.2, [-160, 0, 0]), (0.5, [-160, 0, 0]), (1.0, Z))},
    "right_arm": {"rotation": keys((0, Z), (0.2, [-160, -20, 0]), (0.35, [-150, -40, 0]), (0.4, [-160, 0, 0]), (0.5, [-160, -20, 0]), (1.0, Z))},
    "head": {"rotation": keys((0, Z), (0.2, [-40, 0, 0]), (1.0, [-30, 0, 0]), (1.4, Z))}}))
B["backstep"] = dict(loop=False, length=0.9, bones=merge(draw(0.3, 0.6, 0.9, (0.5,)), {
    "body": {"rotation": keys((0, Z), (0.1, [-15, 0, 0]), (0.4, [-10, -30, 0]), (0.9, Z))},
    "right_leg": {"rotation": keys((0, Z), (0.1, [30, 0, 0]), (0.5, [-20, 0, 0]), (0.9, Z))},
    "left_leg": {"rotation": keys((0, Z), (0.1, [20, 0, 0]), (0.5, [-30, 0, 0]), (0.9, Z))}}))
B["warp_arrow"] = dict(loop=False, length=1.5, bones=draw(0.2, 0.9, 1.5, (0.7,)))
B["air_shot"] = dict(loop=False, length=1.2, bones=merge(draw(0.15, 0.9, 1.2, (0.4, 0.6, 0.8)), {
    "left_arm": {"rotation": keys((0, Z), (0.15, [-130, 0, 0]), (0.9, [-130, 0, 0]), (1.2, Z))},
    "head": {"rotation": keys((0, Z), (0.15, [-30, 0, 0]), (0.9, [-30, 0, 0]), (1.2, Z))}}))
B["merge"] = dict(loop=False, length=3.0, bones=merge_anim())
B["death"] = dict(loop="hold_on_last_frame", length=3.0, bones=death())
for k in ("slash3", "thrust", "launch", "warp_slam"):
    B[k] = dict(loop=False, length=0.1, bones={})
for k in ("shoot3", "rain", "backstep", "warp_arrow", "air_shot"):
    S[k] = dict(loop=False, length=0.1, bones={})

# ============================================================ 双魂の骸骨騎士
KN = {}
KN["idle"] = dict(loop=True, length=2.4, bones=idle(2.4, {
    "right_arm": {"rotation": keys((0, [-25, 0, 10]), (1.2, [-30, 0, 12]), (2.4, [-25, 0, 10]))},
    "left_arm": {"rotation": keys((0, [-25, 0, -10]), (1.2, [-30, 0, -12]), (2.4, [-25, 0, -10]))},
    "left_arm2": {"rotation": keys((0, [-20, 0, 0]), (2.4, [-20, 0, 0]))}}))
KN["walk"] = dict(loop=True, length=1.0, bones=merge(walk_cycle(1.0, 28, arms=("right_arm2", "left_arm2"), arm_amp=12), {
    "right_arm": {"rotation": keys((0, [-35, 0, 10]), (0.5, [-25, 0, 10]), (1.0, [-35, 0, 10]))},
    "left_arm": {"rotation": keys((0, [-25, 0, -10]), (0.5, [-35, 0, -10]), (1.0, [-25, 0, -10]))}}))
KN["rise"] = dict(loop=False, length=2.0, bones={
    "body": {"rotation": keys((0, [30, 0, 0]), (1.0, [10, 0, 0]), (1.5, [-15, 0, 0]), (2.0, Z)),
             "position": keys((0, [0, -6, 0]), (1.0, [0, -2, 0]), (2.0, Z))},
    "head": {"rotation": keys((0, [30, 0, 0]), (1.5, [-30, 0, 0]), (2.0, Z))},
    "right_arm": {"rotation": keys((0, Z), (1.5, [-150, 0, 30]), (2.0, Z))},
    "left_arm": {"rotation": keys((0, Z), (1.5, [-150, 0, -30]), (2.0, Z))},
    "right_arm2": {"rotation": keys((0, Z), (1.5, [-60, 0, 50]), (2.0, Z))},
    "left_arm2": {"rotation": keys((0, Z), (1.5, [-60, 0, -50]), (2.0, Z))}})
KN["slash2"] = dict(loop=False, length=1.2, bones={
    "body": {"rotation": keys((0, Z), (0.3, [0, 30, 0]), (0.4, [0, -30, 0]), (0.7, [0, -30, 0]), (0.8, [0, 30, 0]), (1.2, Z))},
    "right_arm": {"rotation": keys((0, Z), (0.3, [-100, 60, 0]), (0.4, [-90, -60, 0]), (1.2, Z))},
    "left_arm": {"rotation": keys((0, Z), (0.7, [-100, -60, 0]), (0.8, [-90, 60, 0]), (1.2, Z))}})
KN["shoot"] = dict(loop=False, length=1.1, bones={
    "left_arm2": {"rotation": keys((0, Z), (0.3, [-90, 0, 0]), (0.8, [-90, 0, 0]), (1.1, Z))},
    "right_arm2": {"rotation": keys((0, Z), (0.3, [-90, -40, 0]), (0.55, [-90, -55, 0]), (0.6, [-90, -20, 0]), (0.8, [-90, -40, 0]), (1.1, Z))},
    "body": {"rotation": keys((0, Z), (0.3, [0, -25, 0]), (0.8, [0, -25, 0]), (1.1, Z))}})
KN["slash_shoot"] = dict(loop=False, length=1.8, bones={
    "body": {"rotation": keys((0, Z), (0.4, [15, 0, 0]), (0.5, [-20, 0, 0]), (0.8, [-15, -25, 0]), (1.4, [-15, -25, 0]), (1.8, Z))},
    "right_arm": {"rotation": keys((0, Z), (0.4, [30, 0, 10]), (0.5, [-170, 0, 0]), (0.8, [-150, 0, 0]), (1.8, Z))},
    "left_arm": {"rotation": keys((0, Z), (0.4, [30, 0, -10]), (0.5, [-170, 0, 0]), (0.8, [-150, 0, 0]), (1.8, Z))},
    "left_arm2": {"rotation": keys((0, Z), (0.8, [-120, 0, 0]), (1.4, [-120, 0, 0]), (1.8, Z))},
    "right_arm2": {"rotation": keys((0, Z), (0.8, [-120, -40, 0]), (0.9, [-120, -55, 0]), (0.92, [-120, -20, 0]),
                                    (1.1, [-120, -55, 0]), (1.12, [-120, -20, 0]), (1.3, [-120, -55, 0]), (1.32, [-120, -20, 0]), (1.8, Z))}})
KN["arrow_ring"] = dict(loop=False, length=2.7, bones={
    "body": {"position": keys((0, Z), (0.5, [0, -2, 0]), (1.7, [0, -2, 0]), (2.0, Z))},
    "right_arm2": {"rotation": keys((0, Z), (0.5, [-60, 0, 80]), (1.6, [-60, 0, 80]), (1.75, [-90, 0, 0]), (2.4, Z))},
    "left_arm2": {"rotation": keys((0, Z), (0.5, [-60, 0, -80]), (1.6, [-60, 0, -80]), (1.75, [-90, 0, 0]), (2.4, Z))},
    "head": {"rotation": keys((0, Z), (0.5, [-20, 0, 0]), (1.6, [-20, 0, 0]), (2.0, Z))}})
KN["phantom"] = dict(loop=False, length=2.0, bones={
    "body": {"rotation": keys((0, Z), (0.45, [20, 0, 0]), (0.55, Z), (0.9, [0, 40, 0]), (1.0, [0, -40, 0]), (1.4, Z))},
    "right_arm": {"rotation": keys((0, Z), (0.9, [-100, 60, 0]), (1.0, [-90, -60, 0]), (1.6, Z))},
    "left_arm": {"rotation": keys((0, Z), (0.9, [-100, -60, 0]), (1.0, [-90, 60, 0]), (1.6, Z))}})
KN["death"] = dict(loop="hold_on_last_frame", length=3.0, bones=merge(death(), {
    "right_arm2": {"rotation": keys((0, Z), (1.6, [-30, 0, 50]), (3.0, [-35, 0, 55]))},
    "left_arm2": {"rotation": keys((0, Z), (1.6, [-20, 0, -45]), (3.0, [-25, 0, -50]))}}))

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    write("skeleton_twin_sword", S)
    write("skeleton_twin_bow", B)
    write("skeleton_knight", KN)
