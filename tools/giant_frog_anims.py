"""毒沼の大ガエルのアニメーション。 python3 tools/giant_frog_anims.py
骨の初期回転はすべて 0。舌（tongue）は scale の Z で前へ伸ばす（pivot は口の奥）。
"""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from wind_cat_anims import keys, merge

OUT = "src/main/resources/assets/jsnboss/animations/entity"
Z = [0, 0, 0]
ONE = [1, 1, 1]


def breathe(length, amp=0.25):
    """のどの鳴き袋がふくらんだりしぼんだり"""
    return {"throat": {"scale": keys((0, ONE), (length / 2, [1 + amp, 1 + amp * 2, 1 + amp]), (length, ONE))}}


A = {}
A["idle"] = dict(loop=True, length=2.4, bones=merge(breathe(2.4, 0.15), {
    "body": {"position": keys((0, Z), (1.2, [0, 0.4, 0]), (2.4, Z))},
    "right_eye": {"rotation": keys((0, Z), (1.9, Z), (2.0, [0, 0, 0]), (2.05, [0, 0, 0]), (2.4, Z)),
                  "scale": keys((0, ONE), (1.9, ONE), (1.97, [1, 0.2, 1]), (2.05, ONE), (2.4, ONE))},
    "left_eye": {"scale": keys((0, ONE), (1.9, ONE), (1.97, [1, 0.2, 1]), (2.05, ONE), (2.4, ONE))}}))

# 歩き：のそのそ這う（前足・後ろ足が交互）
A["walk"] = dict(loop=True, length=1.2, bones=merge(breathe(1.2, 0.08), {
    "body": {"position": keys((0, Z), (0.3, [0, 0.6, 0]), (0.6, Z), (0.9, [0, 0.6, 0]), (1.2, Z)),
             "rotation": keys((0, [0, 0, 2]), (0.6, [0, 0, -2]), (1.2, [0, 0, 2]))},
    "front_right": {"rotation": keys((0, [-20, 0, 0]), (0.6, [20, 0, 0]), (1.2, [-20, 0, 0]))},
    "front_left": {"rotation": keys((0, [20, 0, 0]), (0.6, [-20, 0, 0]), (1.2, [20, 0, 0]))},
    "hind_right": {"rotation": keys((0, [10, 0, 0]), (0.6, [-15, 0, 0]), (1.2, [10, 0, 0]))},
    "hind_left": {"rotation": keys((0, [-15, 0, 0]), (0.6, [10, 0, 0]), (1.2, [-15, 0, 0]))}}))


def jump(t0, t1, t2, length, height=6):
    """ため(t0) → 跳ぶ(t0〜t1、足を伸ばす) → 着地(t2)"""
    legs = {}
    for side in ("right", "left"):
        legs[f"hind_{side}"] = {"rotation": keys((0, Z), (t0, [15, 0, 0]), (t0 + 0.15, [-60, 0, 0]), (t1, [-40, 0, 0]), (t2, [10, 0, 0]), (length, Z))}
        legs[f"hind_{side}_shin"] = {"rotation": keys((0, Z), (t0, [-10, 0, 0]), (t0 + 0.15, [70, 0, 0]), (t1, [50, 0, 0]), (t2, Z), (length, Z))}
        legs[f"front_{side}"] = {"rotation": keys((0, Z), (t0, [20, 0, 0]), (t0 + 0.2, [-50, 0, 0]), (t1, [-60, 0, 0]), (t2, [20, 0, 0]), (length, Z))}
    return merge(legs, {
        "body": {"position": keys((0, Z), (t0, [0, -1.5, 0]), ((t0 + t1) / 2, [0, height, 0]), (t1, [0, height * 0.6, 0]), (t2, [0, -1.5, 0]), (length, Z)),
                 "rotation": keys((0, Z), (t0, [8, 0, 0]), (t0 + 0.15, [-25, 0, 0]), (t1, [15, 0, 0]), (t2, [5, 0, 0]), (length, Z))}})


# 舌：口を開けて舌をビュッと伸ばし、戻す
A["tongue"] = dict(loop=False, length=1.6, bones={
    "jaw": {"rotation": keys((0, Z), (0.35, [25, 0, 0]), (1.2, [25, 0, 0]), (1.5, Z))},
    "head": {"rotation": keys((0, Z), (0.3, [-12, 0, 0]), (1.2, [-12, 0, 0]), (1.5, Z))},
    "tongue": {"scale": keys((0, ONE), (0.35, ONE), (0.5, [1, 1, 22]), (0.8, [1, 1, 22]), (1.1, [1, 1, 3]), (1.3, ONE), (1.6, ONE)),
               "position": keys((0, Z), (0.35, [0, -1, 0]), (1.1, [0, -1, 0]), (1.3, Z))}})

# 毒吐き：頭を引いて、あごを開けて吐き出す
A["spit"] = dict(loop=False, length=1.5, bones=merge(breathe(0.6, 0.4), {
    "head": {"rotation": keys((0, Z), (0.5, [-25, 0, 0]), (0.65, [10, 0, 0]), (1.1, [5, 0, 0]), (1.5, Z))},
    "jaw": {"rotation": keys((0, Z), (0.5, [5, 0, 0]), (0.65, [35, 0, 0]), (1.1, [30, 0, 0]), (1.5, Z))},
    "body": {"rotation": keys((0, Z), (0.5, [-6, 0, 0]), (0.65, [6, 0, 0]), (1.5, Z))}}))

# 跳びつぶし：高く跳んで、腹から落ちてくる（実際の移動はサーバー側）
A["leap"] = dict(loop=False, length=2.2, bones=jump(0.5, 1.4, 1.6, 2.2, height=4))
# 三連跳び（第2形態）
def chain(n, one):
    """同じ動きを n 回つなげる（キーの時刻をずらす）"""
    L = one["length"]
    out = {}
    for b, chs in one["bones"].items():
        for ch, ks in chs.items():
            d = out.setdefault(b, {}).setdefault(ch, {})
            for i in range(n):
                for t, v in ks.items():
                    d[f"{round(float(t) + i * L, 3)}"] = v
    return dict(loop=False, length=L * n, bones=out)


A["triple_leap"] = chain(3, dict(length=1.4, bones=jump(0.3, 0.9, 1.0, 1.4, 3)))

# 鳴き声：鳴き袋を大きくふくらませて、衝撃波
A["croak"] = dict(loop=False, length=1.8, bones={
    "throat": {"scale": keys((0, ONE), (0.7, [1.8, 3.2, 1.6]), (0.9, [2.0, 3.6, 1.8]), (1.05, [1.2, 1.4, 1.1]), (1.3, [1.9, 3.4, 1.7]), (1.45, ONE), (1.8, ONE))},
    "head": {"rotation": keys((0, Z), (0.7, [-20, 0, 0]), (1.45, [-20, 0, 0]), (1.8, Z))},
    "body": {"position": keys((0, Z), (0.9, [0, 1, 0]), (1.05, [0, -0.5, 0]), (1.8, Z))}})

# 毒の雨（第2形態）：空を仰いで鳴き袋を2回ふくらませる
A["toxic_rain"] = dict(loop=False, length=2.6, bones={
    "throat": {"scale": keys((0, ONE), (0.6, [1.9, 3.2, 1.6]), (0.8, [1.1, 1.2, 1.1]), (1.3, [2.1, 3.6, 1.8]), (1.5, [1.1, 1.2, 1.1]), (2.0, ONE), (2.6, ONE))},
    "head": {"rotation": keys((0, Z), (0.5, [-35, 0, 0]), (2.0, [-35, 0, 0]), (2.6, Z))},
    "jaw": {"rotation": keys((0, Z), (0.8, [20, 0, 0]), (1.5, [25, 0, 0]), (2.0, Z))},
    "body": {"rotation": keys((0, Z), (0.5, [-12, 0, 0]), (2.0, [-12, 0, 0]), (2.6, Z))}})

A["phase_change"] = dict(loop=False, length=3.0, bones={
    "throat": {"scale": keys((0, ONE), (1.0, [2.2, 3.8, 1.9]), (1.4, [2.2, 3.8, 1.9]), (1.6, ONE), (3.0, ONE))},
    "head": {"rotation": keys((0, Z), (1.0, [-40, 0, 0]), (1.6, [-40, 0, 0]), (2.4, Z))},
    "jaw": {"rotation": keys((0, Z), (1.4, [5, 0, 0]), (1.6, [35, 0, 0]), (2.2, [35, 0, 0]), (2.6, Z))},
    "body": {"rotation": keys((0, Z), (1.0, [-15, 0, 0]), (1.6, [-15, 0, 0]), (2.4, Z)),
             "position": keys((0, Z), (1.6, [0, 1.5, 0]), (2.0, Z))}})

A["death"] = dict(loop="hold_on_last_frame", length=2.5, bones={
    "body": {"rotation": keys((0, Z), (0.8, [0, 0, 30]), (1.6, [0, 0, 170]), (2.5, [0, 0, 180])),
             "position": keys((0, Z), (0.8, [0, 4, 0]), (1.6, [0, 8, 0]), (2.5, [0, 9, 0]))},
    "front_right": {"rotation": keys((0, Z), (1.6, [-30, 0, 20]), (2.5, [-40, 0, 25]))},
    "front_left": {"rotation": keys((0, Z), (1.6, [-30, 0, -20]), (2.5, [-40, 0, -25]))},
    "hind_right": {"rotation": keys((0, Z), (1.6, [-50, 0, 0]), (2.5, [-55, 0, 0]))},
    "hind_left": {"rotation": keys((0, Z), (1.6, [-50, 0, 0]), (2.5, [-55, 0, 0]))},
    "jaw": {"rotation": keys((0, Z), (1.6, [20, 0, 0]), (2.5, [25, 0, 0]))}})


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    data = {"format_version": "1.8.0", "animations": {
        f"animation.giant_frog.{n}": {"loop": a["loop"], "animation_length": a["length"], "bones": a["bones"]} for n, a in A.items()}}
    with open(f"{OUT}/giant_frog.animation.json", "w") as f:
        json.dump(data, f, indent=1)
    print(len(A), "animations")
