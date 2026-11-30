"""泡沢のケルピーのアニメーション。 python3 tools/kelpie_anims.py
首 X -30、頭 X +65、尻尾 X +10/-25/-25、たてがみの3節目 X +20 が初期値（ここに足す角度で書く）。
"""
import json, math, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from wind_cat_anims import keys, merge, wave, gait

OUT = "src/main/resources/assets/jsnboss/animations/entity"
Z = [0, 0, 0]


def flow(length, amp=10, n=2):
    """水のたてがみと尻尾がゆらゆら流れる（ループの長さに n 回）"""
    out = {}
    for bone, ax, a, ph in (("mane1", 0, amp * 0.6, 0.0), ("mane2", 0, amp, 0.7), ("mane3", 0, amp * 0.5, 1.4),
                            ("tail1", 1, amp, 0.0), ("tail2", 1, amp * 1.4, 0.8), ("tail3", 1, amp * 1.8, 1.6)):
        ks = []
        steps = 8 * n
        for s in range(steps + 1):
            v = [0, 0, 0]
            v[ax] = round(a * math.sin(2 * math.pi * n * s / steps + ph), 2)
            ks.append((length * s / steps, v))
        out[bone] = {"rotation": keys(*ks)}
    return out


def bob(length, amp=0.8, n=1):
    """ふわふわ浮いているように上下する"""
    ks = [(length * s / (8 * n), [0, round(amp * math.sin(2 * math.pi * n * s / (8 * n)), 2), 0]) for s in range(8 * n + 1)]
    return {"root": {"position": keys(*ks)}}


A = {}

A["idle"] = dict(loop=True, length=2.0, bones=merge(flow(2.0, 8, 1), bob(2.0, 0.8), {
    "neck": {"rotation": keys((0, Z), (1.0, [4, 0, 0]), (2.0, Z))},
    "head": {"rotation": keys((0, Z), (0.8, [0, 8, 0]), (1.6, [0, -5, 0]), (2.0, Z))},
    "right_ear": {"rotation": keys((0, Z), (1.6, Z), (1.7, [0, 0, 15]), (1.8, Z), (2.0, Z))},
    "front_right": {"rotation": keys((0, [-4, 0, 0]), (1.0, [4, 0, 0]), (2.0, [-4, 0, 0]))},
    "front_left": {"rotation": keys((0, [4, 0, 0]), (1.0, [-4, 0, 0]), (2.0, [4, 0, 0]))},
}))

A["walk"] = dict(loop=True, length=1.2, bones=merge(flow(1.2, 12, 2), bob(1.2, 0.6, 2), gait(1.2, 22, 22, pair=0.5, hind_phase=0.25), {
    "neck": {"rotation": keys((0, Z), (0.3, [5, 0, 0]), (0.6, Z), (0.9, [5, 0, 0]), (1.2, Z))},
}))

A["run"] = dict(loop=True, length=0.6, bones=merge(flow(0.6, 18, 1), gait(0.6, 45, 45, pair=0.1, hind_phase=0.5), {
    "body": {"rotation": keys((0, [-5, 0, 0]), (0.3, [5, 0, 0]), (0.6, [-5, 0, 0])),
             "position": keys((0, [0, 1.5, 0]), (0.3, [0, -1, 0]), (0.6, [0, 1.5, 0]))},
    "neck": {"rotation": keys((0, [10, 0, 0]), (0.3, [18, 0, 0]), (0.6, [10, 0, 0]))},
    "tail1": {"rotation": keys((0, [-20, 0, 0]), (0.6, [-20, 0, 0]))},
}))

# 泡の牢：首を引いて 0.6 秒に口から泡を吐く
A["bubble"] = dict(loop=False, length=1.5, bones=merge(flow(1.5, 12, 2), {
    "neck": {"rotation": keys((0, Z), (0.45, [-25, 0, 0]), (0.6, [20, 0, 0]), (0.9, [15, 0, 0]), (1.5, Z))},
    "head": {"rotation": keys((0, Z), (0.45, [-15, 0, 0]), (0.6, [-25, 0, 0]), (0.9, [-20, 0, 0]), (1.5, Z))},
    "body": {"position": keys((0, Z), (0.45, [0, 1, 2]), (0.6, [0, 0, -1]), (1.5, Z))},
}))

# 波の突進：低くかまえて 0.5 秒から駆け抜ける
A["wave_charge"] = dict(loop=False, length=1.7, bones=merge(flow(1.7, 25, 3), {
    "body": {"rotation": keys((0, Z), (0.45, [8, 0, 0]), (0.55, [-4, 0, 0]), (1.3, [-4, 0, 0]), (1.7, Z)),
             "position": keys((0, Z), (0.45, [0, -3, 0]), (0.55, Z), (1.7, Z))},
    "neck": {"rotation": keys((0, Z), (0.45, [25, 0, 0]), (0.55, [30, 0, 0]), (1.3, [30, 0, 0]), (1.7, Z))},
    "front_right": {"rotation": keys((0, Z), (0.55, [-70, 0, 0]), (1.3, [-70, 0, 0]), (1.7, Z))},
    "front_left": {"rotation": keys((0, Z), (0.55, [-60, 0, 0]), (1.3, [-60, 0, 0]), (1.7, Z))},
    "hind_right": {"rotation": keys((0, Z), (0.55, [60, 0, 0]), (1.3, [60, 0, 0]), (1.7, Z))},
    "hind_left": {"rotation": keys((0, Z), (0.55, [50, 0, 0]), (1.3, [50, 0, 0]), (1.7, Z))},
    "tail1": {"rotation": keys((0, Z), (0.55, [-30, 0, 0]), (1.3, [-30, 0, 0]), (1.7, Z))},
}))

# 水柱：前足を高く上げて 0.8 秒に地面をたたく
A["pillar"] = dict(loop=False, length=1.8, bones=merge(flow(1.8, 12, 2), {
    "body": {"rotation": keys((0, Z), (0.6, [-18, 0, 0]), (0.8, [4, 0, 0]), (1.1, Z), (1.8, Z)),
             "position": keys((0, Z), (0.6, [0, 2, 0]), (0.8, [0, -1, 0]), (1.1, Z), (1.8, Z))},
    "front_right": {"rotation": keys((0, Z), (0.6, [-95, 0, 0]), (0.8, [-10, 0, 0]), (1.1, Z), (1.8, Z))},
    "front_left": {"rotation": keys((0, Z), (0.6, [-80, 0, 0]), (0.8, [-5, 0, 0]), (1.1, Z), (1.8, Z))},
    "neck": {"rotation": keys((0, Z), (0.6, [-15, 0, 0]), (0.8, [15, 0, 0]), (1.8, Z))},
}))

# 渦潮：ぐるぐる回って周りを引き寄せる、最後に 2.6 秒ではじく
A["whirlpool"] = dict(loop=False, length=3.2, bones=merge(flow(3.2, 25, 6), {
    "root": {"rotation": keys((0, Z), (0.5, Z), (1.3, [0, 360, 0]), (1.31, Z), (2.1, [0, 360, 0]), (2.11, Z), (2.6, [0, 200, 0]), (2.61, Z), (3.2, Z))},
    "body": {"rotation": keys((0, Z), (0.5, [0, 0, -10]), (2.5, [0, 0, -10]), (2.6, [-15, 0, 0]), (3.2, Z))},
    "neck": {"rotation": keys((0, Z), (0.5, [-10, 0, 0]), (2.5, [-10, 0, 0]), (2.6, [10, 0, 0]), (3.2, Z))},
}))

# いななき：後ろ足で立ち上がり 0.8 秒に前足で踏みつける
A["rear"] = dict(loop=False, length=1.5, bones=merge(flow(1.5, 15, 2), {
    "body": {"rotation": keys((0, Z), (0.5, [-40, 0, 0]), (0.75, [-35, 0, 0]), (0.85, [5, 0, 0]), (1.1, Z), (1.5, Z)),
             "position": keys((0, Z), (0.5, [0, 3, 3]), (0.75, [0, 3, 3]), (0.85, [0, -1, 0]), (1.1, Z), (1.5, Z))},
    "neck": {"rotation": keys((0, Z), (0.5, [-20, 0, 0]), (0.85, [15, 0, 0]), (1.5, Z))},
    "head": {"rotation": keys((0, Z), (0.5, [-25, 0, 0]), (0.85, [5, 0, 0]), (1.5, Z))},
    "front_right": {"rotation": keys((0, Z), (0.3, [-70, 0, 0]), (0.5, [-110, 0, 0]), (0.75, [-80, 0, 0]), (0.85, [-10, 0, 0]), (1.1, Z))},
    "front_left": {"rotation": keys((0, Z), (0.35, [-90, 0, 0]), (0.55, [-70, 0, 0]), (0.75, [-100, 0, 0]), (0.85, [-10, 0, 0]), (1.1, Z))},
    "hind_right": {"rotation": keys((0, Z), (0.5, [35, 0, 0]), (0.85, Z))},
    "hind_left": {"rotation": keys((0, Z), (0.5, [35, 0, 0]), (0.85, Z))},
}))

# 大波：高く立ち上がって力をため、1.5 秒に前足で地面をたたいて波を起こす
A["big_wave"] = dict(loop=False, length=3.8, bones=merge(flow(3.8, 30, 6), {
    "body": {"rotation": keys((0, Z), (0.8, [-50, 0, 0]), (1.4, [-50, 0, 0]), (1.55, [8, 0, 0]), (2.0, Z), (3.8, Z)),
             "position": keys((0, Z), (0.8, [0, 5, 4]), (1.4, [0, 6, 4]), (1.55, [0, -2, 0]), (2.0, Z), (3.8, Z))},
    "neck": {"rotation": keys((0, Z), (0.8, [-30, 0, 0]), (1.4, [-35, 0, 0]), (1.55, [20, 0, 0]), (2.2, Z))},
    "head": {"rotation": keys((0, Z), (0.8, [-30, 0, 0]), (1.4, [-30, 0, 0]), (1.55, [5, 0, 0]), (2.2, Z))},
    "front_right": {"rotation": keys((0, Z), (0.8, [-120, 0, 10]), (1.4, [-125, 0, 10]), (1.55, [-10, 0, 0]), (2.0, Z))},
    "front_left": {"rotation": keys((0, Z), (0.8, [-120, 0, -10]), (1.4, [-125, 0, -10]), (1.55, [-10, 0, 0]), (2.0, Z))},
    "hind_right": {"rotation": keys((0, Z), (0.8, [45, 0, 0]), (1.4, [45, 0, 0]), (1.55, Z))},
    "hind_left": {"rotation": keys((0, Z), (0.8, [45, 0, 0]), (1.4, [45, 0, 0]), (1.55, Z))},
}))

A["phase_change"] = dict(loop=False, length=3.0, bones=merge(flow(3.0, 35, 6), {
    "body": {"rotation": keys((0, Z), (0.8, [-45, 0, 0]), (1.4, [-50, 0, 0]), (2.2, [-50, 0, 0]), (2.6, Z), (3.0, Z)),
             "position": keys((0, Z), (0.8, [0, 5, 4]), (2.2, [0, 6, 4]), (2.6, Z), (3.0, Z))},
    "neck": {"rotation": keys((0, Z), (0.8, [-35, 0, 0]), (2.2, [-35, 0, 0]), (3.0, Z))},
    "head": {"rotation": keys((0, Z), (0.8, [-35, 0, 0]), (2.2, [-35, 0, 0]), (3.0, Z))},
    "front_right": {"rotation": keys((0, Z), (0.8, [-110, 0, 0]), (1.1, [-80, 0, 0]), (1.4, [-115, 0, 0]), (2.2, [-110, 0, 0]), (2.6, Z))},
    "front_left": {"rotation": keys((0, Z), (0.9, [-100, 0, 0]), (1.2, [-120, 0, 0]), (1.5, [-90, 0, 0]), (2.2, [-110, 0, 0]), (2.6, Z))},
    "hind_right": {"rotation": keys((0, Z), (0.8, [40, 0, 0]), (2.2, [40, 0, 0]), (2.6, Z))},
    "hind_left": {"rotation": keys((0, Z), (0.8, [40, 0, 0]), (2.2, [40, 0, 0]), (2.6, Z))},
}))

A["death"] = dict(loop="hold_on_last_frame", length=3.0, bones={
    "body": {"rotation": keys((0, Z), (0.6, [-25, 0, 0]), (1.6, [5, 0, 25]), (3.0, [5, 0, 30])),
             "position": keys((0, Z), (0.6, [0, 3, 0]), (1.6, [0, -9, 0]), (3.0, [0, -11, 0]))},
    "neck": {"rotation": keys((0, Z), (0.6, [-25, 0, 0]), (1.6, [35, 0, 10]), (3.0, [45, 0, 15]))},
    "front_right": {"rotation": keys((0, Z), (0.6, [-80, 0, 0]), (1.6, [-30, 0, 30]), (3.0, [-35, 0, 35]))},
    "front_left": {"rotation": keys((0, Z), (0.6, [-70, 0, 0]), (1.6, [-20, 0, 10]), (3.0, [-25, 0, 10]))},
    "hind_right": {"rotation": keys((0, Z), (1.6, [30, 0, 25]), (3.0, [35, 0, 25]))},
    "tail1": {"rotation": keys((0, Z), (1.6, [-30, 20, 0]), (3.0, [-35, 25, 0]))},
    "mane1": {"rotation": keys((0, Z), (1.6, [20, 0, 10]), (3.0, [25, 0, 15]))},
})


def to_json():
    return {"format_version": "1.8.0", "animations": {
        f"animation.kelpie.{n}": {"loop": a["loop"], "animation_length": a["length"], "bones": a["bones"]}
        for n, a in A.items()}}


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    with open(f"{OUT}/kelpie.animation.json", "w") as f:
        json.dump(to_json(), f, indent=1)
    print(len(A), "animations")
