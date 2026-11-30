"""三面六臂のミノタウロスと分身のアニメーション。 python3 tools/minotaur_anims.py
腕は下に垂れていて X マイナスで前へ上がる（初期の Z の開きに足す）。斧の柄は X -70 で前を向いている。
"""
import json, math, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from wind_cat_anims import keys, merge

OUT = "src/main/resources/assets/jsnboss/animations/entity"
Z = [0, 0, 0]


def walk(length=1.2, swing=25, arms=(("right_arm", "left_arm"),)):
    h = length / 2
    out = {
        "right_leg": {"rotation": keys((0, [swing, 0, 0]), (h, [-swing, 0, 0]), (length, [swing, 0, 0]))},
        "left_leg": {"rotation": keys((0, [-swing, 0, 0]), (h, [swing, 0, 0]), (length, [-swing, 0, 0]))},
        "body": {"position": keys((0, Z), (h / 2, [0, -0.8, 0]), (h, Z), (h * 1.5, [0, -0.8, 0]), (length, Z)),
                 "rotation": keys((0, [0, 4, 0]), (h, [0, -4, 0]), (length, [0, 4, 0]))},
        "tail": {"rotation": keys((0, [0, 10, 0]), (h, [0, -10, 0]), (length, [0, 10, 0]))},
    }
    for r, l in arms:
        out[r] = {"rotation": keys((0, [-15, 0, 0]), (h, [15, 0, 0]), (length, [-15, 0, 0]))}
        out[l] = {"rotation": keys((0, [15, 0, 0]), (h, [-15, 0, 0]), (length, [15, 0, 0]))}
    return out


def idle(length=2.4, heads=("head",)):
    out = {"body": {"position": keys((0, Z), (length / 2, [0, -0.6, 0]), (length, Z))},
           "tail": {"rotation": keys((0, [0, 8, 0]), (length / 2, [0, -8, 0]), (length, [0, 8, 0]))}}
    for i, h in enumerate(heads):
        out[h] = {"rotation": keys((0, Z), (length * (0.3 + i * 0.15), [6, (-1) ** i * 10, 0]), (length, Z))}
    return out


def death():
    return {
        "body": {"rotation": keys((0, Z), (0.8, [-15, 0, 0]), (1.8, [70, 0, 10]), (3.0, [80, 0, 12])),
                 "position": keys((0, Z), (0.8, [0, 1, 0]), (1.8, [0, -12, -2]), (3.0, [0, -14, -2]))},
        "right_leg": {"rotation": keys((0, Z), (1.8, [-70, 0, 0]), (3.0, [-80, 0, 0]))},
        "left_leg": {"rotation": keys((0, Z), (1.8, [-60, 0, 0]), (3.0, [-75, 0, 0]))},
        "right_arm": {"rotation": keys((0, Z), (1.8, [-60, 0, -40]), (3.0, [-70, 0, -45]))},
        "left_arm": {"rotation": keys((0, Z), (1.8, [-50, 0, 40]), (3.0, [-60, 0, 45]))},
    }


def axe_slam():
    return {"body": {"rotation": keys((0, Z), (0.6, [-20, 0, 0]), (0.8, [25, 0, 0]), (1.2, [20, 0, 0]), (1.8, Z)),
                     "position": keys((0, Z), (0.6, [0, 2, 0]), (0.8, [0, -3, 0]), (1.8, Z))},
            "right_arm": {"rotation": keys((0, Z), (0.6, [-190, 0, 10]), (0.8, [-40, 0, 0]), (1.2, [-40, 0, 0]), (1.8, Z))},
            "left_arm": {"rotation": keys((0, Z), (0.6, [-190, 0, -10]), (0.8, [-40, 0, 0]), (1.2, [-40, 0, 0]), (1.8, Z))}}


def spin():
    return {"root": {"rotation": keys((0, Z), (0.6, Z), (0.85, [0, 180, 0]), (1.1, [0, 360, 0]), (1.11, Z), (1.35, [0, 180, 0]),
                                      (1.6, [0, 360, 0]), (1.61, Z), (2.0, Z))},
            "right_arm": {"rotation": keys((0, Z), (0.5, [-90, 0, -60]), (1.6, [-90, 0, -60]), (2.0, Z))},
            "left_arm": {"rotation": keys((0, Z), (0.5, [-90, 0, 60]), (1.6, [-90, 0, 60]), (2.0, Z))}}


def charge():
    return {"body": {"rotation": keys((0, Z), (0.5, [35, 0, 0]), (2.0, [35, 0, 0]), (2.3, Z)),
                     "position": keys((0, Z), (0.5, [0, -3, 0]), (2.0, [0, -3, 0]), (2.3, Z))},
            "neck": {"rotation": keys((0, Z), (0.5, [25, 0, 0]), (2.0, [25, 0, 0]), (2.3, Z))},
            "right_leg": {"rotation": keys((0, Z), (0.6, [-40, 0, 0]), (0.75, [30, 0, 0]), (0.9, [-40, 0, 0]), (1.05, [30, 0, 0]),
                                           (1.2, [-40, 0, 0]), (1.35, [30, 0, 0]), (1.5, [-40, 0, 0]), (1.65, [30, 0, 0]), (2.0, Z))},
            "left_leg": {"rotation": keys((0, Z), (0.6, [30, 0, 0]), (0.75, [-40, 0, 0]), (0.9, [30, 0, 0]), (1.05, [-40, 0, 0]),
                                          (1.2, [30, 0, 0]), (1.35, [-40, 0, 0]), (1.5, [30, 0, 0]), (1.65, [-40, 0, 0]), (2.0, Z))}}


def stunned():
    return {"body": {"rotation": keys((0, [10, 0, 0]), (0.6, [10, 0, 8]), (1.2, [10, 0, -8]), (1.8, [10, 0, 8]), (2.5, Z))},
            "neck": {"rotation": keys((0, [20, 0, 0]), (1.25, [25, 15, 0]), (2.5, Z))}}


def shoot_pose(arm_bow, arm_draw, t_draw, shots, t_end, body_turn=-25):
    rk = [(0, Z), (t_draw, [-90, -40, 0])]
    for s in shots:
        rk += [(s - 0.06, [-90, -60, 0]), (s, [-90, -15, 0]), (s + 0.1, [-90, -40, 0])]
    rk += [(t_end - 0.3, [-90, -40, 0]), (t_end, Z)]
    return {arm_bow: {"rotation": keys((0, Z), (t_draw, [-90, 0, 0]), (t_end - 0.3, [-90, 0, 0]), (t_end, Z))},
            arm_draw: {"rotation": keys(*rk)},
            "body": {"rotation": keys((0, Z), (t_draw, [0, body_turn, 0]), (t_end - 0.3, [0, body_turn, 0]), (t_end, Z))}}


def cast(r, l, t_hit, t_end):
    return {r: {"rotation": keys((0, Z), (t_hit - 0.2, [-150, 0, -20]), (t_hit, [-60, 0, -10]), (t_end, Z))},
            l: {"rotation": keys((0, Z), (t_hit - 0.2, [-150, 0, 20]), (t_hit, [-60, 0, 10]), (t_end, Z))},
            "body": {"rotation": keys((0, Z), (t_hit - 0.2, [-10, 0, 0]), (t_hit, [10, 0, 0]), (t_end, Z))}}


def write(name, A):
    data = {"format_version": "1.8.0", "animations": {
        f"animation.{name}.{n}": {"loop": a["loop"], "animation_length": a["length"], "bones": a["bones"]} for n, a in A.items()}}
    with open(f"{OUT}/{name}.animation.json", "w") as f:
        json.dump(data, f, indent=1)
    print(name, len(A))


def once(length, bones):
    return dict(loop=False, length=length, bones=bones)


def arms_wave(length, amp=12, n=1):
    """6本の腕が順番にゆらゆら動く（上・真ん中・下で少しずつずらす）"""
    out = {}
    for i, (r, l) in enumerate((("right_arm", "left_arm"), ("right_arm2", "left_arm2"), ("right_arm3", "left_arm3"))):
        for bone, sg in ((r, 1), (l, -1)):
            ks = []
            steps = 8 * n
            for st in range(steps + 1):
                ph = 2 * math.pi * (n * st / steps) + i * 1.2 + (0 if sg > 0 else math.pi)
                ks.append((length * st / steps, [round(-amp * 0.6 + amp * math.sin(ph), 2), 0, round(sg * -amp * 0.5 * (1 + math.cos(ph)), 2)]))
            out[bone] = {"rotation": keys(*ks)}
    return out


def with_arms(length, bones, amp=14):
    """技のアニメ：技で使わない腕もゆらゆら動かす"""
    return merge(arms_wave(length, amp, max(1, round(length))), bones)


# ============================================================ 本体
M = {}
ARMS6 = (("right_arm", "left_arm"), ("right_arm2", "left_arm2"), ("right_arm3", "left_arm3"))
M["idle"] = dict(loop=True, length=2.4, bones=merge(idle(2.4, ("head", "head_right", "head_left")), arms_wave(2.4, 12, 1)))
M["walk"] = dict(loop=True, length=1.3, bones=merge(walk(1.3, 25, ()), arms_wave(1.3, 25, 1)))
M["axe_slam"] = once(1.8, with_arms(1.8, axe_slam()))
M["spin"] = once(2.0, with_arms(2.0, spin()))
M["charge"] = once(2.3, with_arms(2.3, charge()))
M["stunned"] = once(2.5, with_arms(2.5, stunned()))
M["triple_arrow"] = once(1.5, with_arms(1.5, shoot_pose("left_arm2", "right_arm2", 0.4, (0.8,), 1.5)))
M["magic_circle"] = once(1.8, with_arms(1.8, cast("right_arm3", "left_arm3", 0.5, 1.8)))
M["roar"] = once(3.2, with_arms(3.2, {
    "body": {"rotation": keys((0, Z), (0.7, [-15, 0, 0]), (0.9, [10, 0, 0]), (2.4, [10, 0, 0]), (3.2, Z))},
    "head": {"rotation": keys((0, Z), (0.7, [-30, 0, 0]), (1.0, [15, 0, 0]), (2.4, [15, 0, 0]), (3.2, Z))},
    "head_right": {"rotation": keys((0, Z), (0.7, [-30, 0, 0]), (1.0, [15, -10, 0]), (2.4, [15, -10, 0]), (3.2, Z))},
    "head_left": {"rotation": keys((0, Z), (0.7, [-30, 0, 0]), (1.0, [15, 10, 0]), (2.4, [15, 10, 0]), (3.2, Z))},
    "right_arm": {"rotation": keys((0, Z), (0.7, [-30, 0, -40]), (2.4, [-30, 0, -40]), (3.2, Z))},
    "left_arm": {"rotation": keys((0, Z), (0.7, [-30, 0, 40]), (2.4, [-30, 0, 40]), (3.2, Z))}}))
M["split"] = once(3.0, {
    "body": {"rotation": keys((0, Z), (0.8, [-20, 0, 0]), (2.2, [-25, 0, 0]), (3.0, [-25, 0, 0])),
             "position": keys((0, Z), (0.8, [0, 2, 0]), (2.2, [0, 4, 0]), (3.0, [0, 4, 0]))},
    "right_arm": {"rotation": keys((0, Z), (0.8, [-30, 0, -80]), (3.0, [-30, 0, -90]))},
    "left_arm": {"rotation": keys((0, Z), (0.8, [-30, 0, 80]), (3.0, [-30, 0, 90]))},
    "right_arm2": {"rotation": keys((0, Z), (0.8, [0, 0, -70]), (3.0, [0, 0, -80]))},
    "left_arm2": {"rotation": keys((0, Z), (0.8, [0, 0, 70]), (3.0, [0, 0, 80]))},
    "right_arm3": {"rotation": keys((0, Z), (0.8, [20, 0, -50]), (3.0, [20, 0, -60]))},
    "left_arm3": {"rotation": keys((0, Z), (0.8, [20, 0, 50]), (3.0, [20, 0, 60]))}})
M["death"] = dict(loop="hold_on_last_frame", length=3.0, bones=death())

# ============================================================ 分身
AX = {"idle": dict(loop=True, length=2.0, bones=idle(2.0)), "walk": dict(loop=True, length=1.0, bones=walk(1.0, 28)),
      "axe_slam": once(1.8, axe_slam()), "spin": once(2.0, spin()), "charge": once(2.3, charge()), "stunned": once(2.5, stunned()),
      "death": dict(loop="hold_on_last_frame", length=3.0, bones=death())}
BW = {"idle": dict(loop=True, length=2.0, bones=idle(2.0)), "walk": dict(loop=True, length=0.9, bones=walk(0.9, 28)),
      "triple_arrow": once(1.5, shoot_pose("left_arm", "right_arm", 0.4, (0.8,), 1.5)),
      "power_shot": once(1.7, shoot_pose("left_arm", "right_arm", 0.3, (1.1,), 1.7, -35)),
      "death": dict(loop="hold_on_last_frame", length=3.0, bones=death())}
MG = {"idle": dict(loop=True, length=2.0, bones=merge(idle(2.0), {
          "right_leg": {"rotation": keys((0, [10, 0, 5]), (1.0, [15, 0, 5]), (2.0, [10, 0, 5]))},
          "left_leg": {"rotation": keys((0, [10, 0, -5]), (1.0, [5, 0, -5]), (2.0, [10, 0, -5]))},
          "right_arm": {"rotation": keys((0, [-30, 0, -15]), (1.0, [-35, 0, -20]), (2.0, [-30, 0, -15]))},
          "left_arm": {"rotation": keys((0, [-30, 0, 15]), (1.0, [-35, 0, 20]), (2.0, [-30, 0, 15]))}})),
      "walk": dict(loop=True, length=2.0, bones={"body": {"rotation": keys((0, [10, 0, 0]), (2.0, [10, 0, 0]))},
                                                 "right_leg": {"rotation": keys((0, [25, 0, 5]), (2.0, [25, 0, 5]))},
                                                 "left_leg": {"rotation": keys((0, [20, 0, -5]), (2.0, [20, 0, -5]))}}),
      "magic_circle": once(1.8, cast("right_arm", "left_arm", 0.5, 1.8)),
      "magic_burst": once(1.3, cast("right_arm", "left_arm", 0.6, 1.3)),
      "heal": once(2.0, {"right_arm": {"rotation": keys((0, Z), (0.4, [-120, 0, -40]), (1.6, [-120, 0, -40]), (2.0, Z))},
                         "left_arm": {"rotation": keys((0, Z), (0.4, [-120, 0, 40]), (1.6, [-120, 0, 40]), (2.0, Z))},
                         "head": {"rotation": keys((0, Z), (0.4, [-25, 0, 0]), (1.6, [-25, 0, 0]), (2.0, Z))}}),
      "death": dict(loop="hold_on_last_frame", length=3.0, bones=death())}

if __name__ == "__main__":
    write("minotaur", M)
    write("minotaur_axe", AX)
    write("minotaur_bow", BW)
    write("minotaur_magic", MG)
