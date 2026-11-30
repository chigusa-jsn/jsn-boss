"""夜翼の大怪鳥のアニメーション。 python3 tools/night_bird_anims.py
翼は根元 Z（右はマイナスが下へ）、先 Z で羽ばたく。初期値は根元 Y∓8 Z∓14、先 Y∓12 Z±22（ここに足す）。
"""
import json, math, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from wind_cat_anims import keys, merge

OUT = "src/main/resources/assets/jsnboss/animations/entity"
Z = [0, 0, 0]


def flap(length, amp=28, n=1, fold=0.0, tip=0.6):
    """羽ばたき：根元が上下し、先が少し遅れてついていく"""
    out = {}
    steps = 12 * n
    for sg, w, tp in ((-1, "right_wing", "right_wing_tip"), (1, "left_wing", "left_wing_tip")):
        kw, kt = [], []
        for s in range(steps + 1):
            ph = 2 * math.pi * n * s / steps
            a = amp * math.sin(ph)
            kw.append((length * s / steps, [0, sg * fold, round(sg * a, 2)]))
            kt.append((length * s / steps, [0, 0, round(sg * amp * tip * math.sin(ph - 0.9), 2)]))
        out[w] = {"rotation": keys(*kw)}
        out[tp] = {"rotation": keys(*kt)}
    bob = [(length * s / steps, [0, round(-1.2 * math.sin(2 * math.pi * n * s / steps), 2), 0]) for s in range(steps + 1)]
    out["body"] = {"position": keys(*bob)}
    out["tail"] = {"rotation": keys((0, [4, 0, 0]), (length / 2, [-4, 0, 0]), (length, [4, 0, 0]))}
    return out


def fold(t0, t1, t2, length):
    """翼をたたんで突っ込む（t0〜t1 でたたみ、t2 で開き直す）"""
    out = {}
    for sg, w, tp in ((-1, "right_wing", "right_wing_tip"), (1, "left_wing", "left_wing_tip")):
        out[w] = {"rotation": keys((0, Z), (t0, [0, sg * -10, sg * -20]), (t1, [0, sg * -50, sg * 25]), (t2, [0, sg * -50, sg * 25]), (length, Z))}
        out[tp] = {"rotation": keys((0, Z), (t1, [0, sg * -40, sg * -30]), (t2, [0, sg * -40, sg * -30]), (length, Z))}
    return out


A = {}
A["fly"] = dict(loop=True, length=1.6, bones=merge(flap(1.6, 26, 1), {
    "head": {"rotation": keys((0, Z), (0.8, [0, 8, 0]), (1.6, Z))}}))

A["dive"] = dict(loop=False, length=2.8, bones=merge(flap(1.0, 34, 1), fold(1.0, 1.1, 2.1, 2.8), {
    "body": {"rotation": keys((0, Z), (0.9, [-20, 0, 0]), (1.05, [35, 0, 0]), (2.1, [35, 0, 0]), (2.5, [-15, 0, 0]), (2.8, Z))},
    "head": {"rotation": keys((0, Z), (0.3, [-30, 0, 0]), (0.6, Z), (1.05, [-20, 0, 0]), (2.1, [-20, 0, 0]), (2.8, Z))},
    "right_leg": {"rotation": keys((0, Z), (1.6, [-50, 0, 0]), (2.1, [-50, 0, 0]), (2.6, Z))},
    "left_leg": {"rotation": keys((0, Z), (1.6, [-50, 0, 0]), (2.1, [-50, 0, 0]), (2.6, Z))}}))

A["grab"] = dict(loop=False, length=4.2, bones=merge(flap(4.2, 30, 5), {
    "body": {"rotation": keys((0, Z), (0.7, [30, 0, 0]), (1.7, [25, 0, 0]), (1.9, [-20, 0, 0]), (3.6, [-20, 0, 0]), (4.2, Z))},
    "right_leg": {"rotation": keys((0, Z), (1.2, [-80, 0, 0]), (1.7, [-80, 0, 0]), (1.8, [-40, 0, 0]), (3.6, [-40, 0, 0]), (3.7, [-90, 0, 0]), (4.2, Z))},
    "left_leg": {"rotation": keys((0, Z), (1.2, [-80, 0, 0]), (1.7, [-80, 0, 0]), (1.8, [-40, 0, 0]), (3.6, [-40, 0, 0]), (3.7, [-90, 0, 0]), (4.2, Z))}}))

A["bomb_run"] = dict(loop=False, length=3.5, bones=merge(flap(3.5, 22, 5), {
    "body": {"rotation": keys((0, Z), (0.8, [8, 0, 0]), (3.1, [8, 0, 0]), (3.5, Z))},
    "right_leg": {"rotation": keys((0, Z), (0.8, [-30, 0, 0]), (3.1, [-30, 0, 0]), (3.5, Z))},
    "left_leg": {"rotation": keys((0, Z), (0.8, [-30, 0, 0]), (3.1, [-30, 0, 0]), (3.5, Z))},
    "head": {"rotation": keys((0, Z), (0.8, [25, 0, 0]), (3.1, [25, 0, 0]), (3.5, Z))}}))

A["swarm"] = dict(loop=False, length=2.0, bones=merge(flap(2.0, 20, 2), {
    "neck": {"rotation": keys((0, Z), (0.4, [-30, 0, 0]), (1.2, [-30, 0, 0]), (2.0, Z))},
    "head": {"rotation": keys((0, Z), (0.4, [-25, 0, 0]), (0.6, [-20, 10, 0]), (0.8, [-20, -10, 0]), (1.2, [-25, 0, 0]), (2.0, Z))}}))

A["feather_rain"] = dict(loop=False, length=2.5, bones=merge(flap(2.5, 40, 5), {
    "body": {"rotation": keys((0, Z), (0.5, [-20, 0, 0]), (2.2, [-20, 0, 0]), (2.5, Z))}}))

A["stunned"] = dict(loop=False, length=2.5, bones=merge(flap(2.5, 45, 6, tip=1.0), {
    "body": {"rotation": keys((0, Z), (0.3, [20, 0, 30]), (0.8, [10, 0, -25]), (1.3, [15, 0, 20]), (1.8, [5, 0, -10]), (2.5, Z))},
    "head": {"rotation": keys((0, Z), (0.5, [20, 20, 0]), (1.2, [20, -20, 0]), (2.0, [10, 0, 0]), (2.5, Z))}}))

A["phase_change"] = dict(loop=False, length=3.0, bones=merge(flap(3.0, 50, 4), {
    "body": {"rotation": keys((0, Z), (0.8, [-45, 0, 0]), (2.2, [-50, 0, 0]), (3.0, Z))},
    "neck": {"rotation": keys((0, Z), (0.8, [-30, 0, 0]), (2.2, [-30, 0, 0]), (3.0, Z))},
    "head": {"rotation": keys((0, Z), (0.8, [-30, 0, 0]), (1.0, [-25, 0, 0]), (2.2, [-30, 0, 0]), (3.0, Z))}}))

A["death"] = dict(loop="hold_on_last_frame", length=3.0, bones={
    "body": {"rotation": keys((0, Z), (1.0, [20, 0, 40]), (2.2, [10, 0, 90]), (3.0, [10, 0, 95])),
             "position": keys((0, Z), (2.2, [0, -6, 0]), (3.0, [0, -7, 0]))},
    "right_wing": {"rotation": keys((0, Z), (1.0, [0, 0, 40]), (2.2, [0, 0, 10]), (3.0, [0, 0, 15]))},
    "left_wing": {"rotation": keys((0, Z), (1.0, [0, 0, -40]), (2.2, [0, 0, -60]), (3.0, [0, 0, -65]))},
    "neck": {"rotation": keys((0, Z), (2.2, [30, 0, 0]), (3.0, [35, 0, 0]))}})


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    data = {"format_version": "1.8.0", "animations": {
        f"animation.night_bird.{n}": {"loop": a["loop"], "animation_length": a["length"], "bones": a["bones"]} for n, a in A.items()}}
    with open(f"{OUT}/night_bird.animation.json", "w") as f:
        json.dump(data, f, indent=1)
    print(len(A), "animations")
